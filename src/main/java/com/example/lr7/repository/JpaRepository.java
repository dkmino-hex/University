package com.example.lr7.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.EntityTransaction;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

public abstract class JpaRepository<T> {
    private final EntityManagerFactory entityManagerFactory;
    private final Class<T> entityClass;

    protected JpaRepository(EntityManagerFactory entityManagerFactory, Class<T> entityClass) {
        this.entityManagerFactory = entityManagerFactory;
        this.entityClass = entityClass;
    }

    public T save(T entity) {
        return executeInTransaction(entityManager -> {
            entityManager.persist(entity);
            return entity;
        });
    }

    public Optional<T> findById(Long id) {
        return executeRead(entityManager -> Optional.ofNullable(entityManager.find(entityClass, id)));
    }

    public List<T> findAll() {
        return executeRead(entityManager -> entityManager.createQuery(
                "select item from " + entityClass.getSimpleName() + " item order by item.id",
                entityClass
        ).getResultList());
    }

    public T update(T entity) {
        return executeInTransaction(entityManager -> entityManager.merge(entity));
    }

    public void delete(Long id) {
        executeInTransaction(entityManager -> {
            T entity = entityManager.find(entityClass, id);
            if (entity != null) {
                entityManager.remove(entity);
            }
            return null;
        });
    }

    protected EntityManager createEntityManager() {
        return entityManagerFactory.createEntityManager();
    }

    protected <R> R executeRead(Function<EntityManager, R> action) {
        try (EntityManager entityManager = createEntityManager()) {
            return action.apply(entityManager);
        }
    }

    protected <R> R executeInTransaction(Function<EntityManager, R> action) {
        EntityManager entityManager = createEntityManager();
        EntityTransaction transaction = entityManager.getTransaction();

        try {
            transaction.begin();
            R result = action.apply(entityManager);
            transaction.commit();
            return result;
        } catch (RuntimeException exception) {
            if (transaction.isActive()) {
                transaction.rollback();
            }
            throw exception;
        } finally {
            entityManager.close();
        }
    }
}
