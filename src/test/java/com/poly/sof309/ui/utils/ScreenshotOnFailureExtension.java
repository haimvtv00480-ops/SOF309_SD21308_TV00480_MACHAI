package com.poly.sof309.ui.utils;

import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

/**
 * Tu dong chup anh man hinh luu vao thu muc screenshots/ khi JUnit 5 UI test that bai.
 */
public class ScreenshotOnFailureExtension implements TestWatcher {

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        String testName = context.getDisplayName();
        if (context.getTestMethod().isPresent()) {
            testName = context.getRequiredTestClass().getSimpleName() + "_" + context.getTestMethod().get().getName();
        }
        DriverManager.captureScreenshot(testName);
    }
}
