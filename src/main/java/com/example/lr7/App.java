package com.example.lr7;

import com.example.lr7.dao.BookDao;
import com.example.lr7.dao.MagazineDao;
import com.example.lr7.db.DatabaseManager;
import com.example.lr7.service.EditionTransactionService;
import com.example.lr7.ui.LibraryDemoFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.logging.Level;
import java.util.logging.Logger;

public class App {
    private static final Logger LOGGER = Logger.getLogger(App.class.getName());

    public static void main(String[] args) {
        DatabaseManager databaseManager = new DatabaseManager();

        try {
            databaseManager.initSchema();
            setLookAndFeel();

            BookDao bookDao = new BookDao(databaseManager);
            MagazineDao magazineDao = new MagazineDao(databaseManager);
            EditionTransactionService transactionService = new EditionTransactionService(databaseManager);

            SwingUtilities.invokeLater(() -> {
                LibraryDemoFrame frame = new LibraryDemoFrame(bookDao, magazineDao, transactionService);
                frame.setVisible(true);
            });
        } catch (Exception exception) {
            LOGGER.log(Level.SEVERE, "Failed to start application.", exception);
            JOptionPane.showMessageDialog(
                    null,
                    "Не удалось запустить приложение: " + exception.getMessage(),
                    "Ошибка запуска",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private static void setLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception exception) {
            LOGGER.log(Level.WARNING, "Failed to apply system look and feel.", exception);
        }
    }
}
