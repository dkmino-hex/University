package com.example.lr7.persistence;

import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;

public class JpaManager implements AutoCloseable {
    private static final String PERSISTENCE_UNIT_NAME = "lr7-persistence-unit";

    private final EntityManagerFactory entityManagerFactory;

    public JpaManager() {
        entityManagerFactory = Persistence.createEntityManagerFactory(PERSISTENCE_UNIT_NAME);
    }

    public EntityManagerFactory getEntityManagerFactory() {
        return entityManagerFactory;
    }

    @Override
    public void close() {
        if (entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
        }
    }
}
