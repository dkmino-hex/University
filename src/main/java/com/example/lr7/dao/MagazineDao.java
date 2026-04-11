package com.example.lr7.dao;

import com.example.lr7.db.DatabaseManager;
import com.example.lr7.model.Magazine;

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

public class MagazineDao implements EditionDao<Magazine> {
    private static final Logger LOGGER = Logger.getLogger(MagazineDao.class.getName());
    private static final String INSERT_EDITION =
            "INSERT INTO edition(title, publication_year, edition_type) VALUES (?, ?, 'MAGAZINE')";
    private static final String INSERT_MAGAZINE =
            "INSERT INTO magazine(edition_id, issue_number) VALUES (?, ?)";
    private static final String SELECT_BY_ID = """
            SELECT e.id, e.title, e.publication_year, m.issue_number
            FROM edition e
            JOIN magazine m ON e.id = m.edition_id
            WHERE e.id = ?
            """;
    private static final String SELECT_ALL = """
            SELECT e.id, e.title, e.publication_year, m.issue_number
            FROM edition e
            JOIN magazine m ON e.id = m.edition_id
            ORDER BY e.id
            """;
    private static final String UPDATE_EDITION =
            "UPDATE edition SET title = ?, publication_year = ? WHERE id = ? AND edition_type = 'MAGAZINE'";
    private static final String UPDATE_MAGAZINE =
            "UPDATE magazine SET issue_number = ? WHERE edition_id = ?";
    private static final String DELETE_MAGAZINE =
            "DELETE FROM magazine WHERE edition_id = ?";
    private static final String DELETE_EDITION =
            "DELETE FROM edition WHERE id = ? AND edition_type = 'MAGAZINE'";

    private final DatabaseManager databaseManager;

    public MagazineDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    @Override
    public void create(Magazine magazine) throws SQLException {
        Connection connection = null;
        try {
            connection = databaseManager.getConnection();
            connection.setAutoCommit(false);

            long editionId = insertEdition(connection, magazine.getTitle(), magazine.getYear());
            insertMagazine(connection, editionId, magazine.getIssueNumber());

            connection.commit();
            magazine.setId(editionId);
            LOGGER.info(() -> "Журнал успешно создан, id=" + editionId);
        } catch (SQLException exception) {
            rollback(connection, "Ошибка при создании журнала.");
            throw exception;
        } finally {
            resetAutoCommit(connection);
            databaseManager.closeConnection(connection);
        }
    }

    @Override
    public Optional<Magazine> findById(long id) throws SQLException {
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_BY_ID)) {
            statement.setLong(1, id);
            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapMagazine(resultSet));
                }
            }
        }
        return Optional.empty();
    }

    @Override
    public List<Magazine> findAll() throws SQLException {
        List<Magazine> magazines = new ArrayList<>();
        try (Connection connection = databaseManager.getConnection();
             PreparedStatement statement = connection.prepareStatement(SELECT_ALL);
             ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                magazines.add(mapMagazine(resultSet));
            }
        }
        return magazines;
    }

    @Override
    public void update(Magazine magazine) throws SQLException {
        requireId(magazine.getId(), "Нельзя обновить журнал без id.");

        Connection connection = null;
        try {
            connection = databaseManager.getConnection();
            connection.setAutoCommit(false);

            try (PreparedStatement editionStatement = connection.prepareStatement(UPDATE_EDITION);
                 PreparedStatement magazineStatement = connection.prepareStatement(UPDATE_MAGAZINE)) {
                editionStatement.setString(1, magazine.getTitle());
                editionStatement.setInt(2, magazine.getYear());
                editionStatement.setLong(3, magazine.getId());

                magazineStatement.setInt(1, magazine.getIssueNumber());
                magazineStatement.setLong(2, magazine.getId());

                editionStatement.executeUpdate();
                magazineStatement.executeUpdate();
            }

            connection.commit();
            LOGGER.info(() -> "Журнал обновлён, id=" + magazine.getId());
        } catch (SQLException exception) {
            rollback(connection, "Ошибка при обновлении журнала.");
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

            try (PreparedStatement magazineStatement = connection.prepareStatement(DELETE_MAGAZINE);
                 PreparedStatement editionStatement = connection.prepareStatement(DELETE_EDITION)) {
                magazineStatement.setLong(1, id);
                editionStatement.setLong(1, id);

                magazineStatement.executeUpdate();
                editionStatement.executeUpdate();
            }

            connection.commit();
            LOGGER.info(() -> "Журнал удалён, id=" + id);
        } catch (SQLException exception) {
            rollback(connection, "Ошибка при удалении журнала.");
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

        throw new SQLException("Не удалось получить id созданного журнала.");
    }

    private void insertMagazine(Connection connection, long editionId, int issueNumber) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(INSERT_MAGAZINE)) {
            statement.setLong(1, editionId);
            statement.setInt(2, issueNumber);
            statement.executeUpdate();
        }
    }

    private Magazine mapMagazine(ResultSet resultSet) throws SQLException {
        Magazine magazine = new Magazine(
                resultSet.getString("title"),
                resultSet.getInt("publication_year"),
                resultSet.getInt("issue_number")
        );
        magazine.setId(resultSet.getLong("id"));
        return magazine;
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
            LOGGER.log(Level.WARNING, "Не удалось восстановить auto-commit для журнала.", exception);
        }
    }
}
