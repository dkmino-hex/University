package com.example.lr7.dao;

import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface EditionDao<T> {
    void create(T entity) throws SQLException;

    Optional<T> findById(long id) throws SQLException;

    List<T> findAll() throws SQLException;

    void update(T entity) throws SQLException;

    void delete(long id) throws SQLException;
}
