package com.poly.sof309.ui.listeners;

import com.poly.sof309.ui.utils.DriverManager;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.nio.file.Path;
import java.util.logging.Logger;

/**
 * [Y4 - Tuan 4] TestNG Listener tu dong chup anh man hinh vao thu muc screenshots/ khi test that bai.
 */
public class TestListener implements ITestListener {

    private static final Logger LOGGER = Logger.getLogger(TestListener.class.getName());

    @Override
    public void onTestFailure(ITestResult result) {
        String testName = result.getTestClass().getRealClass().getSimpleName() + "_" + result.getName();
        if (DriverManager.getDriver() != null) {
            Path saved = DriverManager.captureScreenshot(testName);
            if (saved != null) {
                LOGGER.warning("Saved failure screenshot: " + saved.toAbsolutePath());
            }
        } else {
            LOGGER.warning("Test failed without active WebDriver session: " + testName);
        }
    }
}
