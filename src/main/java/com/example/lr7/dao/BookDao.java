package com.example.lr7.dao;

import com.example.lr7.db.DatabaseManager;
import com.example.lr7.model.Book;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class BookDao implements EditionDao<Book> {
    private static final Logger LOGGER = Logger.getLogger(BookDao.class.getName());
    private static final String INSERT_EDITION =
            "INSERT INTO edition(title, publication_year, edition_type) VALUES (?, ?, 'BOOK')";
    private static final String INSERT_BOOK =
            "INSERT INTO book(edition_id, author) VALUES (?, ?)";
    private static final String SELECT_BY_ID = """
            SELECT e.id, e.title, e.publication_year, b.author
            FROM edition e
            JOIN book b ON e.id = b.edition_id
            WHERE e.id = ?
            """;
    private static final String SELECT_ALL = """
            SELECT e.id, e.title, e.publication_year, b.author
            FROM edition e
            JOIN book b ON e.id = b.edition_id
            ORDER BY e.id
            """;
    private static final String UPDATE_EDITION =
            "UPDATE edition SET title = ?, publication_year = ? WHERE id = ? AND edition_type = 'BOOK'";
    private static final String UPDATE_BOOK =
            "UPDATE book SET author = ? WHERE edition_id = ?";
    private static final String DELETE_BOOK =
            "DELETE FROM book WHERE edition_id = ?";
    private static final String DELETE_EDITION =
            "DELETE FROM edition WHERE id = ? AND edition_type = 'BOOK'";

    private final DatabaseManager databaseManager;

    public BookDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    @Override
    public void create(Book book) throws SQLException {
        Connection connection = null;
        try {
            connection = databaseManager.getConnection();
            connection.setAutoCommit(false);

            long editionId = insertEdition(connection, book.getTitle(), book.getYear());
            insertBook(connection, editionId, book.getAuthor());

            connection.commit();
            book.setId(editionId);
            LOGGER.info(() -> "Книга успешно создана, id=" + editionId);
        } catch (SQLException exception) {
            rollback(connection, "Ошибка при создании книги.");
            throw exception;
        } finally {
            resetAutoCommit(connection);
            databaseManager.closeConnection(connection);
        }
    }

    @Override
    public Optional<Book> findById(long id) throws SQLException {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapBook(resultSet));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Book> findAll() throws SQLException {
        List<Book> books = new ArrayList<>();
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                books.add(mapBook(resultSet));
            }
        }
        return books;
    }

    @Override
    public void update(Book book) throws SQLException {
        requireId(book.getId(), "Нельзя обновить книгу без id.");

        Connection connection = null;
        try {
            connection = databaseManager.getConnection();
            connection.setAutoCommit(false);

            try (PreparedStatement editionStatement = connection.prepareStatement(UPDATE_EDITION);
                 PreparedStatement bookStatement = connection.prepareStatement(UPDATE_BOOK)) {
                editionStatement.setString(1, book.getTitle());
                editionStatement.setInt(2, book.getYear());
                editionStatement.setLong(3, book.getId());

                bookStatement.setString(1, book.getAuthor());
                bookStatement.setLong(2, book.getId());

                editionStatement.executeUpdate();
                bookStatement.executeUpdate();
            }

            connection.commit();
            LOGGER.info(() -> "Книга обновлена, id=" + book.getId());
        } catch (SQLException exception) {
            rollback(connection, "Ошибка при обновлении книги.");
            throw exception;
        } finally {
            resetAutoCommit(connection);
            databaseManager.closeConnection(connection);
        }
    }

    @Override
    public void delete(long id) throws SQLException {
        Connection connection = null;
        try {
            connection = databaseManager.getConnection();
            connection.setAutoCommit(false);

            try (PreparedStatement bookStatement = connection.prepareStatement(DELETE_BOOK);
                 PreparedStatement editionStatement = connection.prepareStatement(DELETE_EDITION)) {
                bookStatement.setLong(1, id);
                editionStatement.setLong(1, id);

                bookStatement.executeUpdate();
                editionStatement.executeUpdate();
            }

            connection.commit();
            LOGGER.info(() -> "Книга удалена, id=" + id);
        } catch (SQLException exception) {
            rollback(connection, "Ошибка при удалении книги.");
            throw exception;
        } finally {
            resetAutoCommit(connection);
            databaseManager.closeConnection(connection);
        }
    }

    private long insertEdition(Connection connection, String title, int year) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_EDITION, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, title);
            statement.setInt(2, year);
            statement.executeUpdate();

            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    return generatedKeys.getLong(1);
                }
            }
        }

        throw new SQLException("Не удалось получить id созданной книги.");
    }

    private void insertBook(Connection connection, long editionId, String author) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_BOOK)) {
            statement.setLong(1, editionId);
            statement.setString(2, author);
            statement.executeUpdate();
        }
    }

    private Book mapBook(ResultSet resultSet) throws SQLException {
        Book book = new Book(
                resultSet.getString("title"),
                resultSet.getInt("publication_year"),
                resultSet.getString("author")
        );
        book.setId(resultSet.getLong("id"));
        return book;
    }

    private void requireId(Long id, String message) {
        if (id == null) {
            throw new IllegalArgumentException(message);
        }
    }

    private void rollback(Connection connection, String message) {
        if (connection == null) {
            return;
        }

        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            LOGGER.log(Level.SEVERE, message, rollbackException);
        }
    }

    private void resetAutoCommit(Connection connection) {
        if (connection == null) {
            return;
        }

        try {
            connection.setAutoCommit(true);
        } catch (SQLException exception) {
            LOGGER.log(Level.WARNING, "Не удалось восстановить auto-commit для книги.", exception);
        }
    }
}
