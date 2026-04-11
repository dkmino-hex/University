package com.example.lr7;

import com.example.lr7.dao.BookDao;
import com.example.lr7.dao.MagazineDao;
import com.example.lr7.db.DatabaseManager;
import com.example.lr7.model.Book;
import com.example.lr7.model.Magazine;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class App {
    private static final Logger LOGGER = Logger.getLogger(App.class.getName());

    public static void main(String[] args) {
        DatabaseManager databaseManager = new DatabaseManager();

        try {
            databaseManager.initSchema();

            BookDao bookDao = new BookDao(databaseManager);
            MagazineDao magazineDao = new MagazineDao(databaseManager);

            Book book = new Book("Война и мир", 1869, "Лев Толстой");
            Magazine magazine = new Magazine("Наука и жизнь", 2024, 5);

            bookDao.create(book);
            magazineDao.create(magazine);
            System.out.println("CREATE: " + book);
            System.out.println("CREATE: " + magazine);

            System.out.println("READ by id: " + bookDao.findById(book.getId()).orElseThrow());
            System.out.println("READ by id: " + magazineDao.findById(magazine.getId()).orElseThrow());

            List<Book> books = bookDao.findAll();
            List<Magazine> magazines = magazineDao.findAll();
            System.out.println("READ all books: " + books);
            System.out.println("READ all magazines: " + magazines);

            book.setTitle("Война и мир. Том 1");
            book.setAuthor("Л. Н. Толстой");
            bookDao.update(book);

            magazine.setIssueNumber(6);
            magazineDao.update(magazine);

            System.out.println("UPDATE: " + bookDao.findById(book.getId()).orElseThrow());
            System.out.println("UPDATE: " + magazineDao.findById(magazine.getId()).orElseThrow());

            bookDao.delete(book.getId());
            magazineDao.delete(magazine.getId());
            System.out.println("DELETE: записи удалены");

            runTransactionalExample(databaseManager);
        } catch (Exception exception) {
            LOGGER.log(Level.SEVERE, "Ошибка выполнения приложения.", exception);
        }
    }

    private static void runTransactionalExample(DatabaseManager databaseManager) {
        System.out.println("\nТранзакционная операция создания связанных объектов...");

        Connection connection = null;
        try {
            connection = databaseManager.getConnection();
            connection.setAutoCommit(false);

            long bookId = insertEdition(connection, "Преступление и наказание", 1866, "BOOK");
            insertBook(connection, bookId, "Ф. М. Достоевский");

            long magazineId = insertEdition(connection, "Вокруг света", 2025, "MAGAZINE");
            insertMagazine(connection, magazineId, 4);

            connection.commit();
            System.out.println("Транзакция выполнена успешно. Созданы id: книга=" + bookId + ", журнал=" + magazineId);
            printTransactionResult(connection);
        } catch (SQLException exception) {
            rollback(connection);
            LOGGER.log(Level.SEVERE, "Транзакция завершилась ошибкой.", exception);
        } finally {
            resetAutoCommit(connection);
            databaseManager.closeConnection(connection);
        }
    }

    private static long insertEdition(Connection connection, String title, int year, String type) throws SQLException {
        String sql = "INSERT INTO edition(title, publication_year, edition_type) VALUES (?, ?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, title);
            statement.setInt(2, year);
            statement.setString(3, type);
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getLong(1);
                }
            }
        }

        throw new SQLException("Не удалось получить id записи edition.");
    }

    private static void insertBook(Connection connection, long editionId, String author) throws SQLException {
        String sql = "INSERT INTO book(edition_id, author) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, editionId);
            statement.setString(2, author);
            statement.executeUpdate();
        }
    }

    private static void insertMagazine(Connection connection, long editionId, int issueNumber) throws SQLException {
        String sql = "INSERT INTO magazine(edition_id, issue_number) VALUES (?, ?)";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, editionId);
            statement.setInt(2, issueNumber);
            statement.executeUpdate();
        }
    }

    private static void printTransactionResult(Connection connection) throws SQLException {
        String sql = """
                SELECT e.id, e.title, e.publication_year, e.edition_type
                FROM edition e
                ORDER BY e.id
                """;

        try (PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                System.out.println(
                        "TRANSACTION READ: id=" + resultSet.getLong("id")
                                + ", title=" + resultSet.getString("title")
                                + ", year=" + resultSet.getInt("publication_year")
                                + ", type=" + resultSet.getString("edition_type")
                );
            }
        }
    }

    private static void rollback(Connection connection) {
        if (connection == null) {
            return;
        }

        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            LOGGER.log(Level.SEVERE, "Не удалось откатить транзакцию.", rollbackException);
        }
    }

    private static void resetAutoCommit(Connection connection) {
        if (connection == null) {
            return;
        }

        try {
            connection.setAutoCommit(true);
        } catch (SQLException exception) {
            LOGGER.log(Level.WARNING, "Не удалось восстановить auto-commit.", exception);
        }
    }
}
