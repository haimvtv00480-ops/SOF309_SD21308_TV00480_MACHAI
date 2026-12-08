package com.poly.sof309.ui.utils;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/**
 * Quan ly vong doi ChromeDriver an toan luong (ThreadLocal), ho tro Headless tren CI
 * va chup anh man hinh luu vao thu muc screenshots/ khi test that bai.
 */
public final class DriverManager {

    private static final ThreadLocal<WebDriver> DRIVER_HOLDER = new ThreadLocal<>();

    private DriverManager() {
    }

    public static WebDriver initDriver() {
        ChromeOptions options = new ChromeOptions();
        boolean isCi = Boolean.parseBoolean(System.getenv("CI"))
                || Boolean.parseBoolean(System.getProperty("headless", "false"));
        if (isCi) {
            options.addArguments("--headless=new");
            options.addArguments("--no-sandbox");
            options.addArguments("--disable-dev-shm-usage");
            options.addArguments("--window-size=1440,900");
        }
        WebDriver driver = new ChromeDriver(options);
        if (!isCi) {
            driver.manage().window().maximize();
        }
        DRIVER_HOLDER.set(driver);
        return driver;
    }

    public static WebDriver getDriver() {
        return DRIVER_HOLDER.get();
    }

    public static void quitDriver() {
        WebDriver driver = DRIVER_HOLDER.get();
        if (driver != null) {
            try {
                driver.quit();
            } finally {
                DRIVER_HOLDER.remove();
            }
        }
    }

    public static String getBaseUrl() {
        String configured = System.getProperty("app.baseUrl");
        if (configured != null && !configured.trim().isEmpty()) {
            return configured.trim().replaceAll("/+$", "");
        }
        return "http://localhost:8080/QuanLyCafe";
    }

    public static Path captureScreenshot(String testName) {
        WebDriver driver = DRIVER_HOLDER.get();
        if (!(driver instanceof TakesScreenshot)) {
            return null;
        }
        try {
            Path dir = Paths.get("screenshots");
            Files.createDirectories(dir);
            String safeName = (testName == null ? "failure" : testName)
                    .replaceAll("[^A-Za-z0-9._-]", "_");
            Path destination = dir.resolve(safeName + "_" + System.currentTimeMillis() + ".png");
            File source = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            Files.copy(source.toPath(), destination, StandardCopyOption.REPLACE_EXISTING);
            return destination;
        } catch (IOException ex) {
            throw new IllegalStateException("Khong the luu anh chup man hinh loi: " + ex.getMessage(), ex);
        }
    }
}
