package com.farm.irrigation.repository;

import com.farm.irrigation.exception.RepositoryException;
import java.io.FileInputStream;
import java.io.IOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public class DatabaseManager {
    private static final Properties PROPS = new Properties();

    static {
        try (FileInputStream fis = new FileInputStream("db.properties")) {
            PROPS.load(fis);
        } catch (IOException ignored) {
        }
    }

    private static String getConfig(String key, String defaultValue) {
        String sysVal = System.getProperty(key);
        if (sysVal != null && !sysVal.trim().isEmpty()) {
            return sysVal.trim();
        }
        String propVal = PROPS.getProperty(key);
        if (propVal != null && !propVal.trim().isEmpty()) {
            return propVal.trim();
        }
        return defaultValue;
    }

    public static Connection getConnection() {
        String url = getConfig("db.url",
                "jdbc:mysql://localhost:3306/farm_irrigation?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true");
        String user = getConfig("db.user", "root");
        String password = getConfig("db.password", "");
        try {
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new RepositoryException("Unable to connect to MySQL database: " + e.getMessage(), e);
        }
    }
}
