package utils;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Stores products that are temporarily unavailable without changing the existing database schema.
 * The file location can be configured with -Dcafe.product.availability.file or
 * CAFE_PRODUCT_AVAILABILITY_FILE.
 */
public final class ProductAvailabilityStore {

    private static final Logger LOGGER = Logger.getLogger(ProductAvailabilityStore.class.getName());
    private static final String INACTIVE_PREFIX = "inactive.";
    private static final Path STORE_FILE = resolveStoreFile();
    private static final Set<String> INACTIVE_PRODUCT_CODES = new HashSet<>();

    static {
        load();
    }

    private ProductAvailabilityStore() {
    }

    public static synchronized boolean isActive(String maSP) {
        String productCode = normalizeCode(maSP);
        return productCode == null || !INACTIVE_PRODUCT_CODES.contains(productCode);
    }

    public static synchronized void setActive(String maSP, boolean active) {
        String productCode = normalizeCode(maSP);
        if (productCode == null) {
            throw new IllegalArgumentException("Mã sản phẩm không hợp lệ.");
        }

        Set<String> updatedCodes = new HashSet<>(INACTIVE_PRODUCT_CODES);
        if (active) {
            updatedCodes.remove(productCode);
        } else {
            updatedCodes.add(productCode);
        }

        save(updatedCodes);
        INACTIVE_PRODUCT_CODES.clear();
        INACTIVE_PRODUCT_CODES.addAll(updatedCodes);
    }

    private static void load() {
        if (!Files.exists(STORE_FILE)) {
            return;
        }

        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(STORE_FILE)) {
            properties.load(input);
            for (String key : properties.stringPropertyNames()) {
                if (key.startsWith(INACTIVE_PREFIX)
                        && Boolean.parseBoolean(properties.getProperty(key))) {
                    String productCode = normalizeCode(key.substring(INACTIVE_PREFIX.length()));
                    if (productCode != null) {
                        INACTIVE_PRODUCT_CODES.add(productCode);
                    }
                }
            }
        } catch (IOException ex) {
            LOGGER.log(Level.SEVERE, "Không đọc được trạng thái bán sản phẩm từ " + STORE_FILE, ex);
            throw new IllegalStateException("Không đọc được danh sách trạng thái bán sản phẩm.", ex);
        }
    }

    private static void save(Set<String> inactiveCodes) {
        Path parent = STORE_FILE.getParent();
        Path temporaryFile = null;
        try {
            if (parent != null) {
                Files.createDirectories(parent);
            }

            Properties properties = new Properties();
            for (String productCode : inactiveCodes) {
                properties.setProperty(INACTIVE_PREFIX + productCode, "true");
            }

            temporaryFile = Files.createTempFile(parent, "product-availability-", ".tmp");
            try (OutputStream output = Files.newOutputStream(temporaryFile)) {
                properties.store(output, "Product availability overrides");
            }

            try {
                Files.move(temporaryFile, STORE_FILE,
                        StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(temporaryFile, STORE_FILE, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException ex) {
            LOGGER.log(Level.SEVERE, "Không lưu được trạng thái bán sản phẩm vào " + STORE_FILE, ex);
            throw new IllegalStateException("Không lưu được trạng thái bán sản phẩm.", ex);
        } finally {
            if (temporaryFile != null) {
                try {
                    Files.deleteIfExists(temporaryFile);
                } catch (IOException ex) {
                    LOGGER.log(Level.FINE, "Không xóa được tệp trạng thái tạm " + temporaryFile, ex);
                }
            }
        }
    }

    private static Path resolveStoreFile() {
        String configuredPath = trimToNull(System.getProperty("cafe.product.availability.file"));
        if (configuredPath == null) {
            configuredPath = trimToNull(System.getenv("CAFE_PRODUCT_AVAILABILITY_FILE"));
        }
        if (configuredPath != null) {
            return Paths.get(configuredPath).toAbsolutePath().normalize();
        }

        String userHome = trimToNull(System.getProperty("user.home"));
        if (userHome == null) {
            throw new IllegalStateException("Không xác định được thư mục lưu trạng thái sản phẩm.");
        }
        return Paths.get(userHome, ".quanlycafe", "product-availability.properties")
                .toAbsolutePath().normalize();
    }

    private static String normalizeCode(String value) {
        String trimmed = trimToNull(value);
        return trimmed != null ? trimmed.toUpperCase(Locale.ROOT) : null;
    }

    private static String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
