package com.example.lr7.repository;

import com.example.lr7.model.Book;
import jakarta.persistence.EntityManagerFactory;

import java.util.List;
import java.util.Optional;

public class BookRepository extends EditionEntityRepository<Book> {
    public BookRepository(EntityManagerFactory entityManagerFactory) {
        super(entityManagerFactory, Book.class);
    }

    @Override
    public Optional<Book> findById(Long id) {
        return executeRead(entityManager -> entityManager.createQuery(
                        """
                        select b
                        from Book b
                        join fetch b.publisher
                        where b.id = :id
                        """,
                        Book.class
                )
                .setParameter("id", id)
                .getResultStream()
                .findFirst());
    }

    @Override
    public List<Book> findAll() {
        return executeRead(entityManager -> entityManager.createQuery(
                """
                select b
                from Book b
                join fetch b.publisher
                order by b.id
                """,
                Book.class
        ).getResultList());
    }

    public List<Book> findByAuthorContaining(String authorFragment) {
        return executeRead(entityManager -> entityManager.createQuery(
                """
                select b
                from Book b
                join fetch b.publisher p
                where lower(b.author) like :pattern
                order by b.id
                """,
                Book.class
        ).setParameter("pattern", "%" + authorFragment.toLowerCase() + "%").getResultList());
    }
}
