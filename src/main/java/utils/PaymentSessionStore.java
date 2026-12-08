package utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.PosixFilePermission;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public final class PaymentSessionStore {

    public static final long TIMEOUT_MILLIS = TimeUnit.MINUTES.toMillis(10);

    private static final long RETENTION_MILLIS = TimeUnit.MINUTES.toMillis(15);
    private static final String DELIVERY_METHOD_PICKUP = "TAI_QUAN";
    private static final String DELIVERY_METHOD_DELIVERY = "GIAO_HANG";
    private static final ConcurrentHashMap<String, PaymentSession> SESSIONS = new ConcurrentHashMap<>();
    private static final OrderPersistenceService ORDER_PERSISTENCE_SERVICE = new OrderPersistenceService();
    private static final Logger LOGGER = Logger.getLogger(PaymentSessionStore.class.getName());
    private static final byte[] FILE_MAGIC = new byte[]{'P', 'S', '1'};
    private static final int GCM_NONCE_LENGTH = 12;

    static {
        loadPersistedSessions();
    }

    private PaymentSessionStore() {
    }

    public static PaymentSession create(BigDecimal amount, String ownerKey, String note, String maKH, String cartJson) {
        return create(amount, BigDecimal.ZERO, null, null, null, BigDecimal.ZERO, BigDecimal.ZERO, ownerKey, note, null, maKH, cartJson,
                DELIVERY_METHOD_PICKUP, null);
    }

    public static PaymentSession create(BigDecimal originalAmount, BigDecimal discountAmount, String promotionCode,
                                        String promotionName, BigDecimal promotionPercent, String ownerKey,
                                        String note, String maNV, String maKH, String cartJson) {
        return create(originalAmount, discountAmount, promotionCode, promotionName, null, promotionPercent, BigDecimal.ZERO, ownerKey,
                note, maNV, maKH, cartJson, DELIVERY_METHOD_PICKUP, null);
    }

    public static PaymentSession create(BigDecimal originalAmount, BigDecimal discountAmount, String promotionCode,
                                        String promotionName, String promotionType, BigDecimal promotionPercent,
                                        BigDecimal promotionMaxAmount, String ownerKey,
                                        String note, String maNV, String maKH, String cartJson,
                                        String deliveryMethod, String deliveryAddress) {
        purgeStaleSessions();

        PaymentSession session;
        String sessionId;
        BigDecimal normalizedOriginal = normalizeAmount(originalAmount);
        BigDecimal normalizedDiscount = normalizeDiscount(discountAmount, normalizedOriginal);
        BigDecimal normalizedFinal = normalizedOriginal.subtract(normalizedDiscount);
        BigDecimal normalizedMaxAmount = normalizeAmount(promotionMaxAmount);
        BigDecimal normalizedPercent = normalizePercent(promotionPercent);
        String normalizedDeliveryMethod = normalizeDeliveryMethod(deliveryMethod);

        do {
            sessionId = generateSessionId();
            session = new PaymentSession(
                    sessionId,
                    normalizedFinal,
                    normalizedOriginal,
                    normalizedDiscount,
                    trimToNull(promotionCode),
                    trimToNull(promotionName),
                    normalizePromotionType(promotionType),
                    normalizedPercent,
                    normalizedMaxAmount,
                    trimToNull(ownerKey),
                    normalizeNote(note),
                    trimToNull(maNV),
                    trimToNull(maKH),
                    trimToNull(cartJson),
                    normalizedDeliveryMethod,
                    normalizedDeliveryMethod.equals(DELIVERY_METHOD_DELIVERY) ? trimToNull(deliveryAddress) : null
            );
        } while (SESSIONS.putIfAbsent(sessionId, session) != null);

        try {
            persistSession(session);
        } catch (RuntimeException ex) {
            SESSIONS.remove(sessionId, session);
            throw ex;
        }

        return session;
    }

    public static PaymentSession get(String sessionId) {
        String key = trimToNull(sessionId);
        if (key == null) {
            return null;
        }

        PaymentSession session = SESSIONS.get(key);
        if (session == null) {
            return null;
        }

        synchronized (session) {
            boolean wasPending = session.isPending();
            session.refreshIfExpired();
            if (wasPending && !session.isPending()) {
                persistSession(session);
            }
        }

        purgeStaleSessions();
        return session;
    }

    public static PaymentSession findLatestPendingByAmount(BigDecimal amount) {
        BigDecimal normalizedAmount = normalizeAmount(amount);
        purgeStaleSessions();

        PaymentSession latest = null;
        for (PaymentSession session : SESSIONS.values()) {
            if (session == null) {
                continue;
            }

            synchronized (session) {
                boolean wasPending = session.isPending();
                session.refreshIfExpired();
                if (wasPending && !session.isPending()) {
                    persistSession(session);
                }
                if (!session.isPending() || session.getAmount().compareTo(normalizedAmount) != 0) {
                    continue;
                }

                if (latest == null || session.getCreatedAt() > latest.getCreatedAt()) {
                    latest = session;
                }
            }
        }

        return latest;
    }

    public static PaymentSession complete(String sessionId, String source) {
        String key = trimToNull(sessionId);
        String normalizedSource = trimToNull(source);
        if (key == null || normalizedSource == null || !"sepay-ipn".equalsIgnoreCase(normalizedSource)) {
            return null;
        }

        PaymentSession session = SESSIONS.get(key);
        if (session == null) {
            return null;
        }

        synchronized (session) {
            boolean wasPending = session.isPending();
            session.refreshIfExpired();
            if (wasPending && !session.isPending()) {
                persistSession(session);
            }

            if (session.isCompleted() || session.isFailed()) {
                return session;
            }

            if (session.isExpired()) {
                session.markFailed("Thanh toán thất bại");
                persistSession(session);
                return session;
            }

            if (!persistPaidOrder(session, source)) {
                session.markFailed(session.getOrderPersistError() != null
                        ? session.getOrderPersistError()
                        : "Không lưu được đơn hàng vào CSDL.");
                persistSession(session);
                return session;
            }

            session.markCompleted(source);
            persistSession(session);
        }

        purgeStaleSessions();
        return session;
    }

    private static boolean persistPaidOrder(PaymentSession session, String source) {
        if (session.isOrderPersisted()) {
            return true;
        }

        try {
            OrderPersistenceService.PersistedOrder order =
                    ORDER_PERSISTENCE_SERVICE.persistPaidOrder(session, source);
            if (order == null || !order.isSaved()) {
                session.markOrderPersistError("Không lưu được đơn hàng vào CSDL.");
                return false;
            }
            session.markOrderPersisted(order);
            return true;
        } catch (Exception ex) {
            session.markOrderPersistError(ex.getMessage());
            return false;
        }
    }

    private static String generateSessionId() {
        return "PAY-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase(Locale.ROOT);
    }

    private static BigDecimal normalizeAmount(BigDecimal amount) {
        if (amount == null || amount.signum() < 0) {
            return BigDecimal.ZERO;
        }
        return amount.setScale(0, RoundingMode.HALF_UP);
    }

    private static BigDecimal normalizeDiscount(BigDecimal amount, BigDecimal maxAmount) {
        BigDecimal normalized = normalizeAmount(amount);
        BigDecimal ceiling = normalizeAmount(maxAmount);
        if (normalized.compareTo(ceiling) > 0) {
            return ceiling;
        }
        return normalized;
    }

    private static BigDecimal normalizePercent(BigDecimal percent) {
        if (percent == null || percent.signum() < 0) {
            return BigDecimal.ZERO;
        }
        if (percent.compareTo(BigDecimal.valueOf(100)) >= 0) {
            return BigDecimal.valueOf(99.99);
        }
        return percent;
    }

    private static String normalizeNote(String note) {
        String trimmed = trimToNull(note);
        return trimmed != null ? trimmed : "Thanh toán";
    }

    private static String normalizeDeliveryMethod(String deliveryMethod) {
        String trimmed = trimToNull(deliveryMethod);
        if (trimmed == null) {
            return DELIVERY_METHOD_PICKUP;
        }

        String normalized = trimmed.replace(" ", "").replace("-", "_").toUpperCase(Locale.ROOT);
        if (DELIVERY_METHOD_DELIVERY.equals(normalized) || "DELIVERY".equals(normalized)) {
            return DELIVERY_METHOD_DELIVERY;
        }

        return DELIVERY_METHOD_PICKUP;
    }

    private static String buildPaymentReference(String note, String sessionId) {
        String token = trimToNull(sessionId);
        if (token != null) {
            return token;
        }

        String base = trimToNull(note);
        return base != null ? base : "Thanh toán";
    }

    private static void purgeStaleSessions() {
        long now = System.currentTimeMillis();
        SESSIONS.entrySet().removeIf(entry -> {
            PaymentSession session = entry.getValue();
            boolean stale = session != null && now - session.getCreatedAt() > RETENTION_MILLIS;
            if (stale) {
                deletePersistedSession(entry.getKey());
            }
            return stale;
        });
    }

    private static void loadPersistedSessions() {
        try {
            Path directory = ensureStorageDirectory();
            try (DirectoryStream<Path> files = Files.newDirectoryStream(directory, "PAY-*.bin")) {
                for (Path file : files) {
                    String fileName = file.getFileName().toString();
                    String sessionId = fileName.substring(0, fileName.length() - 4);
                    if (!isSafeSessionId(sessionId)) {
                        continue;
                    }

                    try {
                        PaymentSession session = readPersistedSession(file, sessionId);
                        if (session == null) {
                            continue;
                        }

                        if (System.currentTimeMillis() - session.getCreatedAt() > RETENTION_MILLIS) {
                            deletePersistedSession(sessionId);
                            continue;
                        }

                        boolean wasPending = session.isPending();
                        session.refreshIfExpired();
                        SESSIONS.put(sessionId, session);
                        if (wasPending && !session.isPending()) {
                            persistSession(session);
                        }
                    } catch (IOException | GeneralSecurityException | RuntimeException ex) {
                        LOGGER.log(Level.WARNING, "Could not restore a saved payment session.", ex);
                    }
                }
            }
        } catch (IOException | RuntimeException ex) {
            LOGGER.log(Level.WARNING, "Saved payment sessions could not be loaded.", ex);
        }
    }

    private static void persistSession(PaymentSession session) {
        if (session == null || !isSafeSessionId(session.getSessionId())) {
            throw new IllegalArgumentException("Mã phiên thanh toán không hợp lệ.");
        }

        try {
            Path directory = ensureStorageDirectory();
            Properties properties = session.toProperties();
            ByteArrayOutputStream plainBytes = new ByteArrayOutputStream();
            properties.store(plainBytes, "Cafe payment session");

            byte[] nonce = new byte[GCM_NONCE_LENGTH];
            new SecureRandom().nextBytes(nonce);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(readOrCreateEncryptionKey(directory), "AES"),
                    new GCMParameterSpec(128, nonce));
            cipher.updateAAD(session.getSessionId().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            byte[] encrypted = cipher.doFinal(plainBytes.toByteArray());

            ByteArrayOutputStream fileBytes = new ByteArrayOutputStream(FILE_MAGIC.length + nonce.length + encrypted.length);
            fileBytes.write(FILE_MAGIC);
            fileBytes.write(nonce);
            fileBytes.write(encrypted);

            Path target = sessionFile(directory, session.getSessionId());
            Path temporary = directory.resolve(session.getSessionId() + ".tmp");
            Files.write(temporary, fileBytes.toByteArray(), StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE);
            restrictToOwner(temporary, false);
            try {
                Files.move(temporary, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (java.nio.file.AtomicMoveNotSupportedException ex) {
                Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
            }
            restrictToOwner(target, false);
        } catch (IOException | GeneralSecurityException ex) {
            throw new IllegalStateException("Không thể lưu an toàn phiên thanh toán.", ex);
        }
    }

    private static PaymentSession readPersistedSession(Path file, String expectedSessionId)
            throws IOException, GeneralSecurityException {
        byte[] fileBytes = Files.readAllBytes(file);
        int headerLength = FILE_MAGIC.length + GCM_NONCE_LENGTH;
        if (fileBytes.length <= headerLength) {
            return null;
        }
        for (int i = 0; i < FILE_MAGIC.length; i++) {
            if (fileBytes[i] != FILE_MAGIC[i]) {
                return null;
            }
        }

        byte[] nonce = java.util.Arrays.copyOfRange(fileBytes, FILE_MAGIC.length, headerLength);
        byte[] encrypted = java.util.Arrays.copyOfRange(fileBytes, headerLength, fileBytes.length);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE,
                new SecretKeySpec(readExistingEncryptionKey(ensureStorageDirectory()), "AES"),
                new GCMParameterSpec(128, nonce));
        cipher.updateAAD(expectedSessionId.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        byte[] plain = cipher.doFinal(encrypted);

        Properties properties = new Properties();
        properties.load(new ByteArrayInputStream(plain));
        PaymentSession session = PaymentSession.fromProperties(properties);
        return session != null && expectedSessionId.equals(session.getSessionId()) ? session : null;
    }

    private static byte[] readOrCreateEncryptionKey(Path directory) throws IOException {
        Path keyFile = directory.resolve(".payment-session-key");
        if (Files.exists(keyFile)) {
            byte[] existingKey = Files.readAllBytes(keyFile);
            if (existingKey.length != 32) {
                throw new IOException("Payment session encryption key has an invalid length.");
            }
            restrictToOwner(keyFile, false);
            return existingKey;
        }

        byte[] generatedKey = new byte[32];
        new SecureRandom().nextBytes(generatedKey);
        try {
            Files.write(keyFile, generatedKey, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
        } catch (java.nio.file.FileAlreadyExistsException ex) {
            byte[] existingKey = Files.readAllBytes(keyFile);
            if (existingKey.length != 32) {
                throw new IOException("Payment session encryption key has an invalid length.");
            }
            restrictToOwner(keyFile, false);
            return existingKey;
        }
        restrictToOwner(keyFile, false);
        return generatedKey;
    }

    private static byte[] readExistingEncryptionKey(Path directory) throws IOException {
        Path keyFile = directory.resolve(".payment-session-key");
        byte[] key = Files.readAllBytes(keyFile);
        if (key.length != 32) {
            throw new IOException("Payment session encryption key has an invalid length.");
        }
        restrictToOwner(keyFile, false);
        return key;
    }

    private static Path ensureStorageDirectory() throws IOException {
        String configuredDirectory = trimToNull(System.getProperty("cafe.payment.session.dir"));
        if (configuredDirectory == null) {
            configuredDirectory = trimToNull(System.getenv("CAFE_PAYMENT_SESSION_DIR"));
        }

        Path directory;
        if (configuredDirectory != null) {
            directory = Paths.get(configuredDirectory).toAbsolutePath().normalize();
        } else {
            String userHome = trimToNull(System.getProperty("user.home"));
            if (userHome == null) {
                throw new IOException("No private application data directory is configured.");
            }
            directory = Paths.get(userHome, ".quanlycafe", "payment-sessions").toAbsolutePath().normalize();
        }

        Files.createDirectories(directory);
        restrictToOwner(directory, true);
        return directory;
    }

    private static void restrictToOwner(Path path, boolean directory) {
        try {
            Set<PosixFilePermission> permissions = directory
                    ? Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE, PosixFilePermission.OWNER_EXECUTE)
                    : Set.of(PosixFilePermission.OWNER_READ, PosixFilePermission.OWNER_WRITE);
            Files.setPosixFilePermissions(path, permissions);
            return;
        } catch (IOException | UnsupportedOperationException ignored) {
            // Windows uses the current user's profile ACL for the default storage directory.
        }

        java.io.File file = path.toFile();
        file.setReadable(false, false);
        file.setWritable(false, false);
        if (directory) {
            file.setExecutable(false, false);
        }
        file.setReadable(true, true);
        file.setWritable(true, true);
        if (directory) {
            file.setExecutable(true, true);
        }
    }

    private static Path sessionFile(Path directory, String sessionId) {
        return directory.resolve(sessionId + ".bin");
    }

    private static void deletePersistedSession(String sessionId) {
        if (!isSafeSessionId(sessionId)) {
            return;
        }
        try {
            Files.deleteIfExists(sessionFile(ensureStorageDirectory(), sessionId));
        } catch (IOException | RuntimeException ex) {
            LOGGER.log(Level.FINE, "Could not remove an expired payment session file.", ex);
        }
    }

    private static boolean isSafeSessionId(String sessionId) {
        return sessionId != null && sessionId.matches("PAY-[A-F0-9]{12}");
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }

        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private static void setProperty(Properties properties, String key, String value) {
        if (value != null) {
            properties.setProperty(key, value);
        }
    }

    private static void setProperty(Properties properties, String key, BigDecimal value) {
        if (value != null) {
            properties.setProperty(key, value.toPlainString());
        }
    }

    public static final class PaymentSession {

        private final String sessionId;
        private final BigDecimal amount;
        private final BigDecimal originalAmount;
        private final BigDecimal discountAmount;
        private final String promotionCode;
        private final String promotionName;
        private final String promotionType;
        private final BigDecimal promotionPercent;
        private final BigDecimal promotionMaxAmount;
        private final String ownerKey;
        private final String note;
        private final String maNV;
        private final String maKH;
        private final String cartJson;
        private final String deliveryMethod;
        private final String deliveryAddress;
        private final long createdAt;
        private final long expiresAt;

        private volatile long updatedAt;
        private volatile long completedAt;
        private volatile String status;
        private volatile String statusText;
        private volatile String completedSource;
        private volatile boolean orderPersisted;
        private volatile String orderPersistError;
        private volatile String maGioHang;
        private volatile String maDatHang;
        private volatile String maHD;

        private PaymentSession(String sessionId, BigDecimal amount, BigDecimal originalAmount,
                                BigDecimal discountAmount, String promotionCode, String promotionName,
                                String promotionType, BigDecimal promotionPercent, BigDecimal promotionMaxAmount,
                                String ownerKey, String note,
                                String maNV, String maKH, String cartJson,
                                String deliveryMethod, String deliveryAddress) {
            this(sessionId, amount, originalAmount, discountAmount, promotionCode, promotionName,
                    promotionType, promotionPercent, promotionMaxAmount, ownerKey, note, maNV, maKH,
                    cartJson, deliveryMethod, deliveryAddress, System.currentTimeMillis(), 0L);
        }

        private PaymentSession(String sessionId, BigDecimal amount, BigDecimal originalAmount,
                                BigDecimal discountAmount, String promotionCode, String promotionName,
                                String promotionType, BigDecimal promotionPercent, BigDecimal promotionMaxAmount,
                                String ownerKey, String note,
                                String maNV, String maKH, String cartJson,
                                String deliveryMethod, String deliveryAddress,
                                long createdAt, long expiresAt) {
            this.sessionId = sessionId;
            this.amount = amount;
            this.originalAmount = originalAmount;
            this.discountAmount = discountAmount;
            this.promotionCode = promotionCode;
            this.promotionName = promotionName;
            this.promotionType = promotionType;
            this.promotionPercent = promotionPercent;
            this.promotionMaxAmount = promotionMaxAmount;
            this.ownerKey = ownerKey;
            this.note = note;
            this.maNV = maNV;
            this.maKH = maKH;
            this.cartJson = cartJson;
            this.deliveryMethod = deliveryMethod;
            this.deliveryAddress = deliveryAddress;
            this.createdAt = createdAt;
            this.expiresAt = expiresAt > 0L ? expiresAt : createdAt + TIMEOUT_MILLIS;
            this.updatedAt = this.createdAt;
            this.status = "PENDING";
            this.statusText = "Chờ thanh toán";
        }

        private Properties toProperties() {
            Properties properties = new Properties();
            properties.setProperty("sessionId", sessionId);
            setProperty(properties, "amount", amount);
            setProperty(properties, "originalAmount", originalAmount);
            setProperty(properties, "discountAmount", discountAmount);
            setProperty(properties, "promotionCode", promotionCode);
            setProperty(properties, "promotionName", promotionName);
            setProperty(properties, "promotionType", promotionType);
            setProperty(properties, "promotionPercent", promotionPercent);
            setProperty(properties, "promotionMaxAmount", promotionMaxAmount);
            setProperty(properties, "ownerKey", ownerKey);
            setProperty(properties, "note", note);
            setProperty(properties, "maNV", maNV);
            setProperty(properties, "maKH", maKH);
            setProperty(properties, "cartJson", cartJson);
            setProperty(properties, "deliveryMethod", deliveryMethod);
            setProperty(properties, "deliveryAddress", deliveryAddress);
            properties.setProperty("createdAt", Long.toString(createdAt));
            properties.setProperty("expiresAt", Long.toString(expiresAt));
            properties.setProperty("updatedAt", Long.toString(updatedAt));
            properties.setProperty("completedAt", Long.toString(completedAt));
            setProperty(properties, "status", status);
            setProperty(properties, "statusText", statusText);
            setProperty(properties, "completedSource", completedSource);
            properties.setProperty("orderPersisted", Boolean.toString(orderPersisted));
            setProperty(properties, "orderPersistError", orderPersistError);
            setProperty(properties, "maGioHang", maGioHang);
            setProperty(properties, "maDatHang", maDatHang);
            setProperty(properties, "maHD", maHD);
            return properties;
        }

        private static PaymentSession fromProperties(Properties properties) {
            try {
                String sessionId = trimToNull(properties.getProperty("sessionId"));
                String status = trimToNull(properties.getProperty("status"));
                if (!isSafeSessionId(sessionId)
                        || !("PENDING".equals(status) || "COMPLETED".equals(status) || "FAILED".equals(status))) {
                    return null;
                }

                PaymentSession session = new PaymentSession(
                        sessionId,
                        parseAmount(properties.getProperty("amount")),
                        parseAmount(properties.getProperty("originalAmount")),
                        parseAmount(properties.getProperty("discountAmount")),
                        trimToNull(properties.getProperty("promotionCode")),
                        trimToNull(properties.getProperty("promotionName")),
                        trimToNull(properties.getProperty("promotionType")),
                        parseAmount(properties.getProperty("promotionPercent")),
                        parseAmount(properties.getProperty("promotionMaxAmount")),
                        trimToNull(properties.getProperty("ownerKey")),
                        trimToNull(properties.getProperty("note")),
                        trimToNull(properties.getProperty("maNV")),
                        trimToNull(properties.getProperty("maKH")),
                        trimToNull(properties.getProperty("cartJson")),
                        normalizeDeliveryMethod(properties.getProperty("deliveryMethod")),
                        trimToNull(properties.getProperty("deliveryAddress")),
                        Long.parseLong(properties.getProperty("createdAt")),
                        Long.parseLong(properties.getProperty("expiresAt"))
                );
                session.status = status;
                session.statusText = trimToNull(properties.getProperty("statusText"));
                if (session.statusText == null) {
                    session.statusText = session.isCompleted() ? "Hoàn thành"
                            : session.isPending() ? "Chờ thanh toán" : "Thanh toán thất bại";
                }
                session.updatedAt = parseLong(properties.getProperty("updatedAt"), session.createdAt);
                session.completedAt = parseLong(properties.getProperty("completedAt"), 0L);
                session.completedSource = trimToNull(properties.getProperty("completedSource"));
                session.orderPersisted = Boolean.parseBoolean(properties.getProperty("orderPersisted", "false"));
                session.orderPersistError = trimToNull(properties.getProperty("orderPersistError"));
                session.maGioHang = trimToNull(properties.getProperty("maGioHang"));
                session.maDatHang = trimToNull(properties.getProperty("maDatHang"));
                session.maHD = trimToNull(properties.getProperty("maHD"));
                if (session.amount == null || session.originalAmount == null || session.discountAmount == null
                        || trimToNull(session.maKH) == null || trimToNull(session.cartJson) == null) {
                    return null;
                }
                return session;
            } catch (RuntimeException ex) {
                return null;
            }
        }

        void reservePersistedOrderIds(String maGioHang, String maDatHang, String maHD) {
            if (this.maGioHang != null || this.maDatHang != null || this.maHD != null) {
                if (this.maGioHang != null && this.maDatHang != null && this.maHD != null
                        && this.maGioHang.equals(maGioHang) && this.maDatHang.equals(maDatHang) && this.maHD.equals(maHD)) {
                    return;
                }
                throw new IllegalStateException("Mã đơn đã dự phòng cho phiên thanh toán này.");
            }

            this.maGioHang = maGioHang;
            this.maDatHang = maDatHang;
            this.maHD = maHD;
            persistSession(this);
        }

        private static BigDecimal parseAmount(String value) {
            String normalized = trimToNull(value);
            return normalized != null ? new BigDecimal(normalized) : null;
        }

        private static long parseLong(String value, long defaultValue) {
            try {
                return value != null ? Long.parseLong(value) : defaultValue;
            } catch (NumberFormatException ex) {
                return defaultValue;
            }
        }

        private void refreshIfExpired() {
            if (isPending() && isExpired()) {
                markFailed("Thanh toán thất bại");
            }
        }

        private void markCompleted(String source) {
            if (!isPending()) {
                return;
            }

            this.status = "COMPLETED";
            this.statusText = "Hoàn thành";
            this.completedAt = System.currentTimeMillis();
            this.updatedAt = this.completedAt;
            this.completedSource = trimToNull(source);
        }

        private void markFailed(String message) {
            if (isCompleted()) {
                return;
            }

            this.status = "FAILED";
            this.statusText = trimToNull(message) != null ? message.trim() : "Thanh toán thất bại";
            this.completedAt = System.currentTimeMillis();
            this.updatedAt = this.completedAt;
        }

        public String getSessionId() {
            return sessionId;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public BigDecimal getOriginalAmount() {
            return originalAmount;
        }

        public BigDecimal getDiscountAmount() {
            return discountAmount;
        }

        public String getPromotionCode() {
            return promotionCode;
        }

        public String getPromotionName() {
            return promotionName;
        }

        public String getPromotionType() {
            return promotionType;
        }

        public BigDecimal getPromotionPercent() {
            return promotionPercent;
        }

        public BigDecimal getPromotionMaxAmount() {
            return promotionMaxAmount;
        }

        public String getOwnerKey() {
            return ownerKey;
        }

        public String getNote() {
            return note;
        }

        public String getMaNV() {
            return maNV;
        }

        public String getMaKH() {
            return maKH;
        }

        public String getCartJson() {
            return cartJson;
        }

        public String getDeliveryMethod() {
            return deliveryMethod;
        }

        public String getDeliveryAddress() {
            return deliveryAddress;
        }

        public long getCreatedAt() {
            return createdAt;
        }

        public long getUpdatedAt() {
            return updatedAt;
        }

        public long getCompletedAt() {
            return completedAt;
        }

        public long getExpiresAt() {
            return expiresAt;
        }

        public long getRemainingMillis() {
            return Math.max(0L, expiresAt - System.currentTimeMillis());
        }

        public long getRemainingSeconds() {
            return Math.max(0L, (getRemainingMillis() + 999L) / 1000L);
        }

        public String getStatus() {
            return status;
        }

        public String getStatusText() {
            return statusText;
        }

        public String getCompletedSource() {
            return completedSource;
        }

        public boolean isOrderPersisted() {
            return orderPersisted;
        }

        public String getOrderPersistError() {
            return orderPersistError;
        }

        public String getMaGioHang() {
            return maGioHang;
        }

        public String getMaDatHang() {
            return maDatHang;
        }

        public String getMaHD() {
            return maHD;
        }

        private void markOrderPersisted(OrderPersistenceService.PersistedOrder order) {
            this.orderPersisted = order != null && order.isSaved();
            this.orderPersistError = null;
            this.maGioHang = order != null ? order.getMaGioHang() : null;
            this.maDatHang = order != null ? order.getMaDatHang() : null;
            this.maHD = order != null ? order.getMaHD() : null;
        }

        private void markOrderPersistError(String message) {
            this.orderPersisted = false;
            this.orderPersistError = trimToNull(message) != null
                    ? message.trim()
                    : "Không lưu được đơn hàng vào CSDL.";
        }

        public String getPaymentNote() {
            return buildPaymentReference(note, sessionId);
        }

        public boolean isPending() {
            return "PENDING".equals(status);
        }

        public boolean isCompleted() {
            return "COMPLETED".equals(status);
        }

        public boolean isFailed() {
            return "FAILED".equals(status);
        }

        public boolean isExpired() {
            return System.currentTimeMillis() >= expiresAt;
        }

        public boolean isTerminal() {
            return isCompleted() || isFailed();
        }
    }

    private static String normalizePromotionType(String promotionType) {
        String trimmed = trimToNull(promotionType);
        if (trimmed == null) {
            return null;
        }

        String normalized = trimmed.replace(" ", "").replace("-", "").replace("_", "").toUpperCase(Locale.ROOT);
        if ("AMOUNT".equals(normalized) || "SOTIEN".equals(normalized) || "MONEY".equals(normalized)) {
            return "AMOUNT";
        }

        if ("PERCENT".equals(normalized) || "PHANTRAM".equals(normalized)) {
            return "PERCENT";
        }

        return normalized;
    }
}
