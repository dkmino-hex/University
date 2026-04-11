package com.example.lr7.repository;

import com.example.lr7.model.Magazine;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.Optional;

public class MagazineRepository extends EditionEntityRepository<Magazine> {
    public MagazineRepository(EntityManagerFactory entityManagerFactory) {
        super(entityManagerFactory, Magazine.class);
    }

    @Override
    public Optional<Magazine> findById(Long id) {
        return executeRead(entityManager -> entityManager.createQuery(
                        """
                        select m
                        from Magazine m
                        join fetch m.publisher
                        where m.id = :id
                        """,
                        Magazine.class
                )
                .setParameter("id", id)
                .getResultStream()
                .findFirst());
    }

    @Override
    public List<Magazine> findAll() {
        return executeRead(entityManager -> entityManager.createQuery(
                """
                select m
                from Magazine m
                join fetch m.publisher
                order by m.id
                """,
                Magazine.class
        ).getResultList());
    }
}
