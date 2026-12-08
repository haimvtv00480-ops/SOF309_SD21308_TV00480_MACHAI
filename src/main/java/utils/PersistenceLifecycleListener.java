package utils;

import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Enumeration;

@WebListener
public class PersistenceLifecycleListener implements ServletContextListener {

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        try {
            JPAUtil.close();
        } finally {
            unregisterApplicationJdbcDrivers(event);
        }
    }

    private void unregisterApplicationJdbcDrivers(ServletContextEvent event) {
        Enumeration<Driver> drivers = DriverManager.getDrivers();
        ClassLoader applicationClassLoader = getClass().getClassLoader();
        while (drivers.hasMoreElements()) {
            Driver driver = drivers.nextElement();
            if (driver.getClass().getClassLoader() != applicationClassLoader) {
                continue;
            }
            try {
                DriverManager.deregisterDriver(driver);
            } catch (SQLException exception) {
                event.getServletContext().log(
                        "Không thể gỡ JDBC driver khi ứng dụng dừng.",
                        exception
                );
            }
        }
    }
}
