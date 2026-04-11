package com.example.lr7.db;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class DatabaseManager {
    private static final Logger LOGGER = Logger.getLogger(DatabaseManager.class.getName());
    private static final String URL = "jdbc:h2:./data/lr7db";
    private static final String USER = "sa";
    private static final String PASSWORD = "";

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public void closeConnection(Connection connection) {
        if (connection == null) {
            return;
        }

        try {
            connection.close();
        } catch (SQLException exception) {
            LOGGER.log(Level.WARNING, "Не удалось закрыть соединение с БД.", exception);
        }
    }

    public void initSchema() throws SQLException {
        Connection connection = null;
        try {
            connection = getConnection();
            String[] statements = loadSchemaStatements();
            try (Statement statement = connection.createStatement()) {
                for (String sql : statements) {
                    statement.execute(sql);
                }
            }
            LOGGER.info("Схема базы данных успешно инициализирована.");
        } catch (IOException exception) {
            throw new SQLException("Не удалось загрузить SQL-скрипт инициализации схемы.", exception);
        } finally {
            closeConnection(connection);
        }
    }

    private String[] loadSchemaStatements() throws IOException {
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream("schema.sql")) {
            if (inputStream == null) {
                throw new IOException("Файл schema.sql не найден.");
            }

            try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
                String script = reader.lines().collect(Collectors.joining("\n"));
                return Arrays.stream(script.split(";"))
                        .map(String::trim)
                        .filter(sql -> !sql.isBlank())
                        .toArray(String[]::new);
            }
        }
    }
}
