package com.example.lr7.repository;

import com.example.lr7.model.Publisher;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.Optional;

public class PublisherRepository extends JpaRepository<Publisher> {
    public PublisherRepository(EntityManagerFactory entityManagerFactory) {
        super(entityManagerFactory, Publisher.class);
    }

    public Optional<Publisher> findByName(String name) {
        return executeRead(entityManager -> entityManager.createQuery(
                        """
                        select p
                        from Publisher p
                        where lower(p.name) = :name
                        """,
                        Publisher.class
                )
                .setParameter("name", name.toLowerCase())
                .getResultStream()
                .findFirst());
    }

    public Optional<Publisher> findByIdWithEditions(Long id) {
        return executeRead(entityManager -> entityManager.createQuery(
                        """
                        select distinct p
                        from Publisher p
                        left join fetch p.editions
                        where p.id = :id
                        """,
                        Publisher.class
                )
                .setParameter("id", id)
                .getResultStream()
                .findFirst());
    }

    public List<Publisher> findAllWithEditions() {
        return executeRead(entityManager -> entityManager.createQuery(
                """
                select distinct p
                from Publisher p
                left join fetch p.editions
                order by p.id
                """,
                Publisher.class
        ).getResultList());
    }

    public void deleteAllWithCascade() {
        executeInTransaction(entityManager -> {
            List<Publisher> publishers = entityManager.createQuery(
                    "select p from Publisher p",
                    Publisher.class
            ).getResultList();

            for (Publisher publisher : publishers) {
                entityManager.remove(publisher);
            }

            return null;
        });
    }
}
