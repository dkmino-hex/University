package com.example.lr7.service;

import com.example.lr7.db.DatabaseManager;
import com.example.lr7.model.Book;
import com.example.lr7.model.Magazine;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.logging.Level;
import java.util.logging.Logger;

public class EditionTransactionService {
    private static final Logger LOGGER = Logger.getLogger(EditionTransactionService.class.getName());
    private static final String INSERT_EDITION =
            "INSERT INTO edition(title, publication_year, edition_type) VALUES (?, ?, ?)";
    private static final String INSERT_BOOK =
            "INSERT INTO book(edition_id, author) VALUES (?, ?)";
    private static final String INSERT_MAGAZINE =
            "INSERT INTO magazine(edition_id, issue_number) VALUES (?, ?)";

    private final DatabaseManager databaseManager;

    public EditionTransactionService(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public TransactionOutcome createBookAndMagazine(Book book, Magazine magazine) throws SQLException {
        return executeTransaction(book, magazine, false);
    }

    public TransactionOutcome demonstrateRollback(Book book, Magazine magazine) throws SQLException {
        return executeTransaction(book, magazine, true);
    }

    private TransactionOutcome executeTransaction(Book book, Magazine magazine, boolean forceRollback) throws SQLException {
        Connection connection = null;
        Long bookId = null;
        Long magazineId = null;

        try {
            connection = databaseManager.getConnection();
            connection.setAutoCommit(false);

            bookId = insertEdition(connection, book.getTitle(), book.getYear(), "BOOK");
            insertBook(connection, bookId, book.getAuthor());

            magazineId = insertEdition(connection, magazine.getTitle(), magazine.getYear(), "MAGAZINE");
            insertMagazine(connection, magazineId, magazine.getIssueNumber());

            if (forceRollback) {
                throw new RollbackDemoException("Demonstration rollback requested.");
            }

            connection.commit();
            return new TransactionOutcome(
                    true,
                    bookId,
                    magazineId,
                    "Транзакция выполнена успешно: книга id=%d, журнал id=%d.".formatted(bookId, magazineId)
            );
        } catch (RollbackDemoException exception) {
            rollback(connection);
            return new TransactionOutcome(
                    false,
                    bookId,
                    magazineId,
                    "Транзакция откатилась. Создание книги и журнала отменено."
            );
        } catch (SQLException exception) {
            rollback(connection);
            throw exception;
        } finally {
            resetAutoCommit(connection);
            databaseManager.closeConnection(connection);
        }
    }

    private long insertEdition(Connection connection, String title, int year, String type) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_EDITION, Statement.RETURN_GENERATED_KEYS)) {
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

        throw new SQLException("Failed to get generated edition id.");
    }

    private void insertBook(Connection connection, long editionId, String author) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_BOOK)) {
            statement.setLong(1, editionId);
            statement.setString(2, author);
            statement.executeUpdate();
        }
    }

    private void insertMagazine(Connection connection, long editionId, int issueNumber) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_MAGAZINE)) {
            statement.setLong(1, editionId);
            statement.setInt(2, issueNumber);
            statement.executeUpdate();
        }
    }

    private void rollback(Connection connection) {
        if (connection == null) {
            return;
        }

        try {
            connection.rollback();
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Failed to roll back transaction.", exception);
        }
    }

    private void resetAutoCommit(Connection connection) {
        if (connection == null) {
            return;
        }

        try {
            connection.setAutoCommit(true);
        } catch (SQLException exception) {
            LOGGER.log(Level.WARNING, "Failed to restore auto-commit.", exception);
        }
    }

    public record TransactionOutcome(boolean committed, Long bookId, Long magazineId, String message) {
    }

    private static final class RollbackDemoException extends RuntimeException {
        private RollbackDemoException(String message) {
            super(message);
        }
    }
}
