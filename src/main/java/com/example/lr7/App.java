package com.example.lr7;

import com.example.lr7.model.Book;
import com.example.lr7.model.Edition;
import com.example.lr7.model.Magazine;
import com.example.lr7.model.Publisher;
import com.example.lr7.persistence.JpaManager;
import com.example.lr7.repository.BookRepository;
import com.example.lr7.repository.EditionRepository;
import com.example.lr7.repository.MagazineRepository;
import com.example.lr7.repository.PublisherRepository;
import com.example.lr7.ui.JpaLibraryFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.logging.Level;
import java.util.logging.Logger;

public class App {
    private static final Logger LOGGER = Logger.getLogger(App.class.getName());

    public static void main(String[] args) {
        if (GraphicsEnvironment.isHeadless() || Arrays.asList(args).contains("--console")) {
            runConsoleDemo();
            return;
        }

        launchGui();
    }

    private static void launchGui() {
        final JpaManager jpaManager;
        try {
            jpaManager = new JpaManager();
        } catch (Exception exception) {
            showStartupError(exception);
            return;
        }

        setLookAndFeel();

        SwingUtilities.invokeLater(() -> {
            try {
                JpaLibraryFrame frame = new JpaLibraryFrame(
                        new BookRepository(jpaManager.getEntityManagerFactory()),
                        new MagazineRepository(jpaManager.getEntityManagerFactory()),
                        new EditionRepository(jpaManager.getEntityManagerFactory()),
                        new PublisherRepository(jpaManager.getEntityManagerFactory()),
                        jpaManager::close
                );
                frame.setVisible(true);
            } catch (Exception exception) {
                jpaManager.close();
                showStartupError(exception);
            }
        });
    }

    private static void runConsoleDemo() {
        try (JpaManager jpaManager = new JpaManager()) {
            PublisherRepository publisherRepository = new PublisherRepository(jpaManager.getEntityManagerFactory());
            EditionRepository editionRepository = new EditionRepository(jpaManager.getEntityManagerFactory());
            BookRepository bookRepository = new BookRepository(jpaManager.getEntityManagerFactory());
            MagazineRepository magazineRepository = new MagazineRepository(jpaManager.getEntityManagerFactory());

            publisherRepository.deleteAllWithCascade();

            runCascadePersistDemo(publisherRepository);
            Publisher classicPublisher = runBookCrudDemo(publisherRepository, bookRepository, magazineRepository);
            runJpqlDemo(editionRepository, bookRepository);
            runRelationDemo(publisherRepository);
            runCascadeDeleteDemo(publisherRepository, editionRepository, classicPublisher.getId());
        } catch (Exception exception) {
            LOGGER.log(Level.SEVERE, "Failed to run console demo.", exception);
        }
    }

    private static void runCascadePersistDemo(PublisherRepository publisherRepository) {
        printHeader("Cascade Persist");

        Publisher technicalPublisher = new Publisher("OReilly Media", "USA");
        technicalPublisher.addEdition(new Book("Effective Java", 2018, "Joshua Bloch"));
        technicalPublisher.addEdition(new Magazine("Java Magazine", 2026, 2));
        publisherRepository.save(technicalPublisher);

        Publisher storedPublisher = publisherRepository.findByIdWithEditions(technicalPublisher.getId())
                .orElseThrow(() -> new IllegalStateException("Publisher was not saved."));

        System.out.println("Publisher saved with cascade:");
        printPublisherWithEditions(storedPublisher);
    }

    private static Publisher runBookCrudDemo(
            PublisherRepository publisherRepository,
            BookRepository bookRepository,
            MagazineRepository magazineRepository
    ) {
        printHeader("CRUD Demo");

        Publisher classicPublisher = publisherRepository.save(new Publisher("Penguin Classics", "United Kingdom"));

        Book book = new Book("1984", 1949, "George Orwell");
        book.setPublisher(classicPublisher);
        bookRepository.save(book);
        System.out.println("Saved book: " + book);

        Book foundBook = bookRepository.findById(book.getId())
                .orElseThrow(() -> new IllegalStateException("Book was not found by id."));
        System.out.println("Found by id: " + foundBook);

        foundBook.setYear(1950);
        foundBook.setAuthor("George Orwell (updated)");
        foundBook.setPublisher(classicPublisher);
        Book updatedBook = bookRepository.update(foundBook);
        System.out.println("Updated book: " + updatedBook);

        Magazine magazine = new Magazine("Penguin Review", 2026, 1);
        magazine.setPublisher(classicPublisher);
        magazineRepository.save(magazine);
        System.out.println("Saved magazine: " + magazine);

        System.out.println("All books:");
        for (Book storedBook : bookRepository.findAll()) {
            System.out.println("  " + storedBook);
        }

        magazineRepository.delete(magazine.getId());
        System.out.println("Deleted magazine with id=" + magazine.getId());

        return classicPublisher;
    }

    private static void runJpqlDemo(EditionRepository editionRepository, BookRepository bookRepository) {
        printHeader("JPQL Demo");

        System.out.println("Editions where title contains 'Java':");
        for (Edition edition : editionRepository.findByTitleContaining("Java")) {
            printEditionDetails(edition);
        }

        System.out.println("Books where author contains 'orwell':");
        for (Book book : bookRepository.findByAuthorContaining("orwell")) {
            printEditionDetails(book);
        }

        System.out.println("Editions from publisher 'Penguin Classics':");
        for (Edition edition : editionRepository.findByPublisherName("Penguin Classics")) {
            printEditionDetails(edition);
        }
    }

    private static void runRelationDemo(PublisherRepository publisherRepository) {
        printHeader("Related Objects");

        for (Publisher publisher : publisherRepository.findAllWithEditions()) {
            printPublisherWithEditions(publisher);
        }
    }

    private static void runCascadeDeleteDemo(
            PublisherRepository publisherRepository,
            EditionRepository editionRepository,
            Long publisherId
    ) {
        printHeader("Cascade Delete");

        publisherRepository.delete(publisherId);
        System.out.println("Deleted publisher with id=" + publisherId);
        System.out.println("Editions linked to deleted publisher: " + editionRepository.findByPublisherName("Penguin Classics").size());
        System.out.println("Remaining editions in database: " + editionRepository.findAll().size());
    }

    private static void setLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception exception) {
            LOGGER.log(Level.WARNING, "Failed to apply system look and feel.", exception);
        }
    }

    private static void showStartupError(Exception exception) {
        LOGGER.log(Level.SEVERE, "Failed to start application.", exception);
        JOptionPane.showMessageDialog(
                null,
                "Не удалось запустить приложение: " + exception.getMessage(),
                "Ошибка запуска",
                JOptionPane.ERROR_MESSAGE
        );
    }

    private static void printHeader(String title) {
        System.out.println();
        System.out.println("=== " + title + " ===");
    }

    private static void printPublisherWithEditions(Publisher publisher) {
        System.out.println(publisher);
        for (Edition edition : publisher.getEditions()) {
            printEditionDetails(edition);
        }
    }

    private static void printEditionDetails(Edition edition) {
        System.out.printf(
                "  %s{id=%d, title='%s', year=%d, publisher='%s'}%n",
                edition.getClass().getSimpleName(),
                edition.getId(),
                edition.getTitle(),
                edition.getYear(),
                edition.getPublisher().getName()
        );
    }
}
