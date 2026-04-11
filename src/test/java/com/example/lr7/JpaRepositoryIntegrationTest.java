package com.example.lr7;

import com.example.lr7.model.Book;
import com.example.lr7.model.Magazine;
import com.example.lr7.model.Publisher;
import com.example.lr7.repository.BookRepository;
import com.example.lr7.repository.EditionRepository;
import com.example.lr7.repository.MagazineRepository;
import com.example.lr7.repository.PublisherRepository;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JpaRepositoryIntegrationTest {
    private static EntityManagerFactory entityManagerFactory;

    private PublisherRepository publisherRepository;
    private BookRepository bookRepository;
    private MagazineRepository magazineRepository;
    private EditionRepository editionRepository;

    @BeforeAll
    static void beforeAll() {
        entityManagerFactory = Persistence.createEntityManagerFactory("lr7-test-persistence-unit");
    }

    @AfterAll
    static void afterAll() {
        if (entityManagerFactory != null && entityManagerFactory.isOpen()) {
            entityManagerFactory.close();
        }
    }

    @BeforeEach
    void setUp() {
        publisherRepository = new PublisherRepository(entityManagerFactory);
        bookRepository = new BookRepository(entityManagerFactory);
        magazineRepository = new MagazineRepository(entityManagerFactory);
        editionRepository = new EditionRepository(entityManagerFactory);
        publisherRepository.deleteAllWithCascade();
    }

    @Test
    void shouldCascadePersistPublisherAndEditions() {
        Publisher publisher = new Publisher("Tech Books", "USA");
        Book book = new Book("Clean Code", 2008, "Robert Martin");
        Magazine magazine = new Magazine("Architecture Weekly", 2026, 4);

        publisher.addEdition(book);
        publisher.addEdition(magazine);

        publisherRepository.save(publisher);

        Publisher loadedPublisher = publisherRepository.findByIdWithEditions(publisher.getId()).orElseThrow();

        assertNotNull(publisher.getId());
        assertNotNull(book.getId());
        assertNotNull(magazine.getId());
        assertEquals(2, loadedPublisher.getEditions().size());
        assertEquals(2, editionRepository.findAll().size());
    }

    @Test
    void shouldPerformCrudAndJpqlQueries() {
        Publisher publisher = publisherRepository.save(new Publisher("Penguin", "United Kingdom"));

        Book book = new Book("1984", 1949, "George Orwell");
        book.setPublisher(publisher);
        bookRepository.save(book);

        Book loadedBook = bookRepository.findById(book.getId()).orElseThrow();
        loadedBook.setAuthor("George Orwell Updated");
        loadedBook.setYear(1950);
        loadedBook.setPublisher(publisher);
        bookRepository.update(loadedBook);

        assertEquals(1, bookRepository.findAll().size());
        assertEquals(1, bookRepository.findByAuthorContaining("orwell").size());
        assertEquals(1, editionRepository.findByTitleContaining("1984").size());
        assertEquals(1, editionRepository.findByPublisherName("Penguin").size());
    }

    @Test
    void shouldCascadeDeletePublisherAndChildren() {
        Publisher publisher = new Publisher("Cascade House", "Canada");
        publisher.addEdition(new Book("Domain-Driven Design", 2003, "Eric Evans"));
        publisher.addEdition(new Magazine("Patterns Monthly", 2026, 6));
        publisherRepository.save(publisher);

        publisherRepository.delete(publisher.getId());

        assertTrue(publisherRepository.findAll().isEmpty());
        assertTrue(editionRepository.findAll().isEmpty());
        assertTrue(bookRepository.findAll().isEmpty());
        assertTrue(magazineRepository.findAll().isEmpty());
        assertFalse(publisherRepository.findByName("Cascade House").isPresent());
    }
}
