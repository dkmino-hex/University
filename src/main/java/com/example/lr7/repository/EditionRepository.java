package com.example.lr7.repository;

import com.example.lr7.model.Edition;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;

public class EditionRepository extends JpaRepository<Edition> {
    public EditionRepository(EntityManagerFactory entityManagerFactory) {
        super(entityManagerFactory, Edition.class);
    }

    public List<Edition> findByTitleContaining(String titleFragment) {
        return executeRead(entityManager -> entityManager.createQuery(
                """
                select e
                from Edition e
                join fetch e.publisher p
                where lower(e.title) like :pattern
                order by e.id
                """,
                Edition.class
        ).setParameter("pattern", "%" + titleFragment.toLowerCase() + "%").getResultList());
    }

    public List<Edition> findByPublisherName(String publisherName) {
        return executeRead(entityManager -> entityManager.createQuery(
                """
                select e
                from Edition e
                join fetch e.publisher p
                where lower(p.name) = :publisherName
                order by e.id
                """,
                Edition.class
        ).setParameter("publisherName", publisherName.toLowerCase()).getResultList());
    }

    public List<Edition> findAllWithPublishers() {
        return executeRead(entityManager -> entityManager.createQuery(
                """
                select e
                from Edition e
                join fetch e.publisher
                order by e.id
                """,
                Edition.class
        ).getResultList());
    }
}
