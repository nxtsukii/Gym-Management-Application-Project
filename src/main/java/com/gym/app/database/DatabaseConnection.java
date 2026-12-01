package com.gym.app.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class DatabaseConnection {
    private static final String URL_VARIABLE = "GYM_DB_URL";
    private static final String USER_VARIABLE = "GYM_DB_USER";
    private static final String PASSWORD_VARIABLE = "GYM_DB_PASSWORD";

    public Connection getConnection() throws SQLException {
        String url = requiredEnvironmentVariable(URL_VARIABLE);
        String user = requiredEnvironmentVariable(USER_VARIABLE);
        String password = requiredEnvironmentVariable(PASSWORD_VARIABLE);

        return DriverManager.getConnection(url, user, password);
    }

    private static String requiredEnvironmentVariable(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Required environment variable is not set: " + name);
        }
        return value;
    }
}
