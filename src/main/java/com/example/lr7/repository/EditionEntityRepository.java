package com.example.lr7.repository;

import com.example.lr7.model.Edition;
import com.example.lr7.model.Publisher;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;

public abstract class EditionEntityRepository<T extends Edition> extends JpaRepository<T> {
    protected EditionEntityRepository(EntityManagerFactory entityManagerFactory, Class<T> entityClass) {
        super(entityManagerFactory, entityClass);
    }

    @Override
    public T save(T entity) {
        validatePublisher(entity);
        return executeInTransaction(entityManager -> {
            attachPublisher(entityManager, entity);
            entityManager.persist(entity);
            return entity;
        });
    }

    @Override
    public T update(T entity) {
        validatePublisher(entity);
        return executeInTransaction(entityManager -> {
            attachPublisher(entityManager, entity);
            return entityManager.merge(entity);
        });
    }

    private void validatePublisher(T entity) {
        if (entity.getPublisher() == null) {
            throw new IllegalArgumentException("Each edition must be linked to a publisher.");
        }
    }

    private void attachPublisher(EntityManager entityManager, T entity) {
        Publisher publisher = entity.getPublisher();
        if (publisher.getId() == null) {
            entityManager.persist(publisher);
            return;
        }

        entity.setPublisher(entityManager.getReference(Publisher.class, publisher.getId()));
    }
}
