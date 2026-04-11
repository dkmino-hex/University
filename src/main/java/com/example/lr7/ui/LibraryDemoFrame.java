package com.example.lr7.ui;

import com.example.lr7.dao.BookDao;
import com.example.lr7.dao.MagazineDao;
import com.example.lr7.model.Book;
import com.example.lr7.model.Magazine;
import com.example.lr7.service.EditionTransactionService;
import com.example.lr7.service.EditionTransactionService.TransactionOutcome;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JToolBar;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.event.ListSelectionEvent;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.sql.SQLException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LibraryDemoFrame extends JFrame {
    private static final Logger LOGGER = Logger.getLogger(LibraryDemoFrame.class.getName());
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final BookDao bookDao;
    private final MagazineDao magazineDao;
    private final EditionTransactionService transactionService;

    private final BookTableModel bookTableModel = new BookTableModel();
    private final MagazineTableModel magazineTableModel = new MagazineTableModel();
    private final JTextArea logArea = new JTextArea(8, 0);

    private JTextField bookIdField;
    private JTextField bookTitleField;
    private JTextField bookYearField;
    private JTextField bookAuthorField;
    private JTable bookTable;

    private JTextField magazineIdField;
    private JTextField magazineTitleField;
    private JTextField magazineYearField;
    private JTextField magazineIssueField;
    private JTable magazineTable;

    private JTextField transactionBookTitleField;
    private JTextField transactionBookYearField;
    private JTextField transactionBookAuthorField;
    private JTextField transactionMagazineTitleField;
    private JTextField transactionMagazineYearField;
    private JTextField transactionMagazineIssueField;

    public LibraryDemoFrame(
            BookDao bookDao,
            MagazineDao magazineDao,
            EditionTransactionService transactionService
    ) {
        this.bookDao = bookDao;
        this.magazineDao = magazineDao;
        this.transactionService = transactionService;

        setTitle("Лабораторная 7 - Издания");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1100, 760));
        setLocationRelativeTo(null);

        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);

        JPanel contentPanel = new JPanel(new BorderLayout(12, 12));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        contentPanel.add(createToolbar(), BorderLayout.NORTH);
        contentPanel.add(createContent(), BorderLayout.CENTER);
        setContentPane(contentPanel);

        refreshAll();
        appendLog("Приложение запущено. Выберите вкладку и выполните CRUD-операции.");
    }

    private JToolBar createToolbar() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);

        JButton refreshButton = new JButton("Обновить всё");
        refreshButton.addActionListener(event -> refreshAll());

        JButton clearLogButton = new JButton("Очистить журнал");
        clearLogButton.addActionListener(event -> logArea.setText(""));

        toolBar.add(refreshButton);
        toolBar.add(clearLogButton);
        return toolBar;
    }

    private JSplitPane createContent() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Книги", createBookPanel());
        tabs.addTab("Журналы", createMagazinePanel());
        tabs.addTab("Транзакции", createTransactionPanel());

        JScrollPane logScrollPane = new JScrollPane(logArea);
        logScrollPane.setBorder(BorderFactory.createTitledBorder("Журнал операций"));

        JSplitPane splitPane = new JSplitPane(JSplitPane.VERTICAL_SPLIT, tabs, logScrollPane);
        splitPane.setResizeWeight(0.78);
        splitPane.setBorder(null);
        return splitPane;
    }

    private JPanel createBookPanel() {
        bookIdField = new JTextField(10);
        bookTitleField = new JTextField(22);
        bookYearField = new JTextField(10);
        bookAuthorField = new JTextField(22);

        JPanel formPanel = createFormPanel("Форма книги");
        addField(formPanel, 0, "ID", bookIdField);
        addField(formPanel, 1, "Название", bookTitleField);
        addField(formPanel, 2, "Год", bookYearField);
        addField(formPanel, 3, "Автор", bookAuthorField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton createButton = new JButton("Создать");
        createButton.addActionListener(event -> executeAction("create book", () -> {
            Book book = readBookFromForm(false);
            bookDao.create(book);
            refreshBooks();
            loadBookIntoForm(book);
            selectBookById(book.getId());
            appendLog("Создана книга: " + book);
        }));

        JButton findButton = new JButton("Прочитать по ID");
        findButton.addActionListener(event -> executeAction("find book", () -> {
            long id = parseRequiredLong(bookIdField, "Введите ID книги.");
            Optional<Book> book = bookDao.findById(id);
            if (book.isPresent()) {
                loadBookIntoForm(book.get());
                selectBookById(id);
                appendLog("Найдена книга: " + book.get());
            } else {
                showInfo("Книга с ID " + id + " не найдена.");
            }
        }));

        JButton updateButton = new JButton("Обновить");
        updateButton.addActionListener(event -> executeAction("update book", () -> {
            Book book = readBookFromForm(true);
            bookDao.update(book);
            refreshBooks();
            selectBookById(book.getId());
            appendLog("Обновлена книга: " + book);
        }));

        JButton deleteButton = new JButton("Удалить");
        deleteButton.addActionListener(event -> executeAction("delete book", () -> {
            long id = parseRequiredLong(bookIdField, "Введите ID книги для удаления.");
            if (confirmDelete("Удалить книгу с ID " + id + "?")) {
                bookDao.delete(id);
                refreshBooks();
                clearBookForm();
                appendLog("Удалена книга с ID " + id + ".");
            }
        }));

        JButton refreshButton = new JButton("Список");
        refreshButton.addActionListener(event -> refreshBooks());

        JButton clearButton = new JButton("Очистить форму");
        clearButton.addActionListener(event -> clearBookForm());

        buttonPanel.add(createButton);
        buttonPanel.add(findButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(refreshButton);
        buttonPanel.add(clearButton);

        bookTable = new JTable(bookTableModel);
        bookTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookTable.getSelectionModel().addListSelectionListener(this::onBookSelected);
        JScrollPane tableScrollPane = new JScrollPane(bookTable);
        tableScrollPane.setBorder(BorderFactory.createTitledBorder("Список книг"));

        JPanel topPanel = new JPanel(new BorderLayout(0, 8));
        topPanel.add(formPanel, BorderLayout.CENTER);
        topPanel.add(buttonPanel, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(tableScrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createMagazinePanel() {
        magazineIdField = new JTextField(10);
        magazineTitleField = new JTextField(22);
        magazineYearField = new JTextField(10);
        magazineIssueField = new JTextField(22);

        JPanel formPanel = createFormPanel("Форма журнала");
        addField(formPanel, 0, "ID", magazineIdField);
        addField(formPanel, 1, "Название", magazineTitleField);
        addField(formPanel, 2, "Год", magazineYearField);
        addField(formPanel, 3, "Номер выпуска", magazineIssueField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton createButton = new JButton("Создать");
        createButton.addActionListener(event -> executeAction("create magazine", () -> {
            Magazine magazine = readMagazineFromForm(false);
            magazineDao.create(magazine);
            refreshMagazines();
            loadMagazineIntoForm(magazine);
            selectMagazineById(magazine.getId());
            appendLog("Создан журнал: " + magazine);
        }));

        JButton findButton = new JButton("Прочитать по ID");
        findButton.addActionListener(event -> executeAction("find magazine", () -> {
            long id = parseRequiredLong(magazineIdField, "Введите ID журнала.");
            Optional<Magazine> magazine = magazineDao.findById(id);
            if (magazine.isPresent()) {
                loadMagazineIntoForm(magazine.get());
                selectMagazineById(id);
                appendLog("Найден журнал: " + magazine.get());
            } else {
                showInfo("Журнал с ID " + id + " не найден.");
            }
        }));

        JButton updateButton = new JButton("Обновить");
        updateButton.addActionListener(event -> executeAction("update magazine", () -> {
            Magazine magazine = readMagazineFromForm(true);
            magazineDao.update(magazine);
            refreshMagazines();
            selectMagazineById(magazine.getId());
            appendLog("Обновлён журнал: " + magazine);
        }));

        JButton deleteButton = new JButton("Удалить");
        deleteButton.addActionListener(event -> executeAction("delete magazine", () -> {
            long id = parseRequiredLong(magazineIdField, "Введите ID журнала для удаления.");
            if (confirmDelete("Удалить журнал с ID " + id + "?")) {
                magazineDao.delete(id);
                refreshMagazines();
                clearMagazineForm();
                appendLog("Удалён журнал с ID " + id + ".");
            }
        }));

        JButton refreshButton = new JButton("Список");
        refreshButton.addActionListener(event -> refreshMagazines());

        JButton clearButton = new JButton("Очистить форму");
        clearButton.addActionListener(event -> clearMagazineForm());

        buttonPanel.add(createButton);
        buttonPanel.add(findButton);
        buttonPanel.add(updateButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(refreshButton);
        buttonPanel.add(clearButton);

        magazineTable = new JTable(magazineTableModel);
        magazineTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        magazineTable.getSelectionModel().addListSelectionListener(this::onMagazineSelected);
        JScrollPane tableScrollPane = new JScrollPane(magazineTable);
        tableScrollPane.setBorder(BorderFactory.createTitledBorder("Список журналов"));

        JPanel topPanel = new JPanel(new BorderLayout(0, 8));
        topPanel.add(formPanel, BorderLayout.CENTER);
        topPanel.add(buttonPanel, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(tableScrollPane, BorderLayout.CENTER);
        return panel;
    }

    private JPanel createTransactionPanel() {
        transactionBookTitleField = new JTextField("Мастер и Маргарита", 18);
        transactionBookYearField = new JTextField("1967", 10);
        transactionBookAuthorField = new JTextField("Михаил Булгаков", 18);
        transactionMagazineTitleField = new JTextField("Техника молодежи", 18);
        transactionMagazineYearField = new JTextField("2025", 10);
        transactionMagazineIssueField = new JTextField("7", 10);

        JPanel bookForm = createFormPanel("Книга в транзакции");
        addField(bookForm, 0, "Название", transactionBookTitleField);
        addField(bookForm, 1, "Год", transactionBookYearField);
        addField(bookForm, 2, "Автор", transactionBookAuthorField);

        JPanel magazineForm = createFormPanel("Журнал в транзакции");
        addField(magazineForm, 0, "Название", transactionMagazineTitleField);
        addField(magazineForm, 1, "Год", transactionMagazineYearField);
        addField(magazineForm, 2, "Номер выпуска", transactionMagazineIssueField);

        JPanel formsPanel = new JPanel(new GridLayout(1, 2, 12, 12));
        formsPanel.add(bookForm);
        formsPanel.add(magazineForm);

        JLabel descriptionLabel = new JLabel(
                "<html>Здесь показана связанная операция: книга и журнал создаются в одной транзакции.<br>" +
                        "Кнопка rollback специально откатывает обе вставки.</html>"
        );
        descriptionLabel.setVerticalAlignment(SwingConstants.TOP);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton commitButton = new JButton("Выполнить commit");
        commitButton.addActionListener(event -> executeAction("transaction commit", () -> {
            Book book = readTransactionBook();
            Magazine magazine = readTransactionMagazine();
            TransactionOutcome outcome = transactionService.createBookAndMagazine(book, magazine);
            refreshAll();
            if (outcome.bookId() != null) {
                selectBookById(outcome.bookId());
            }
            if (outcome.magazineId() != null) {
                selectMagazineById(outcome.magazineId());
            }
            appendLog(outcome.message());
        }));

        JButton rollbackButton = new JButton("Показать rollback");
        rollbackButton.addActionListener(event -> executeAction("transaction rollback", () -> {
            Book book = readTransactionBook();
            Magazine magazine = readTransactionMagazine();
            TransactionOutcome outcome = transactionService.demonstrateRollback(book, magazine);
            refreshAll();
            appendLog(outcome.message());
            showInfo(outcome.message());
        }));

        buttonPanel.add(commitButton);
        buttonPanel.add(rollbackButton);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.add(descriptionLabel, BorderLayout.NORTH);
        panel.add(formsPanel, BorderLayout.CENTER);
        panel.add(buttonPanel, BorderLayout.SOUTH);
        return panel;
    }

    private JPanel createFormPanel(String title) {
        JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createTitledBorder(title));
        return panel;
    }

    private void addField(JPanel panel, int row, String labelText, JTextField field) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridx = 0;
        constraints.gridy = row;
        constraints.insets = new Insets(4, 4, 4, 8);
        constraints.anchor = GridBagConstraints.WEST;
        panel.add(new JLabel(labelText + ":"), constraints);

        constraints = new GridBagConstraints();
        constraints.gridx = 1;
        constraints.gridy = row;
        constraints.weightx = 1.0;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.insets = new Insets(4, 4, 4, 4);
        panel.add(field, constraints);
    }

    private void onBookSelected(ListSelectionEvent event) {
        if (event.getValueIsAdjusting()) {
            return;
        }

        int selectedRow = bookTable.getSelectedRow();
        if (selectedRow >= 0) {
            loadBookIntoForm(bookTableModel.getBookAt(selectedRow));
        }
    }

    private void onMagazineSelected(ListSelectionEvent event) {
        if (event.getValueIsAdjusting()) {
            return;
        }

        int selectedRow = magazineTable.getSelectedRow();
        if (selectedRow >= 0) {
            loadMagazineIntoForm(magazineTableModel.getMagazineAt(selectedRow));
        }
    }

    private Book readBookFromForm(boolean requireId) {
        Book book = new Book(
                requireText(bookTitleField, "Введите название книги."),
                parseRequiredInt(bookYearField, "Введите корректный год книги."),
                requireText(bookAuthorField, "Введите автора книги.")
        );

        if (requireId) {
            book.setId(parseRequiredLong(bookIdField, "Введите ID книги."));
        }

        return book;
    }

    private Magazine readMagazineFromForm(boolean requireId) {
        Magazine magazine = new Magazine(
                requireText(magazineTitleField, "Введите название журнала."),
                parseRequiredInt(magazineYearField, "Введите корректный год журнала."),
                parsePositiveInt(magazineIssueField, "Введите положительный номер выпуска.")
        );

        if (requireId) {
            magazine.setId(parseRequiredLong(magazineIdField, "Введите ID журнала."));
        }

        return magazine;
    }

    private Book readTransactionBook() {
        return new Book(
                requireText(transactionBookTitleField, "Введите название книги для транзакции."),
                parseRequiredInt(transactionBookYearField, "Введите корректный год книги для транзакции."),
                requireText(transactionBookAuthorField, "Введите автора книги для транзакции.")
        );
    }

    private Magazine readTransactionMagazine() {
        return new Magazine(
                requireText(transactionMagazineTitleField, "Введите название журнала для транзакции."),
                parseRequiredInt(transactionMagazineYearField, "Введите корректный год журнала для транзакции."),
                parsePositiveInt(transactionMagazineIssueField, "Введите положительный номер выпуска для транзакции.")
        );
    }

    private String requireText(JTextField field, String message) {
        String value = field.getText().trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private int parseRequiredInt(JTextField field, String message) {
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(message);
        }
    }

    private int parsePositiveInt(JTextField field, String message) {
        int value = parseRequiredInt(field, message);
        if (value <= 0) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private long parseRequiredLong(JTextField field, String message) {
        try {
            return Long.parseLong(field.getText().trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(message);
        }
    }

    private void loadBookIntoForm(Book book) {
        bookIdField.setText(String.valueOf(book.getId()));
        bookTitleField.setText(book.getTitle());
        bookYearField.setText(String.valueOf(book.getYear()));
        bookAuthorField.setText(book.getAuthor());
    }

    private void loadMagazineIntoForm(Magazine magazine) {
        magazineIdField.setText(String.valueOf(magazine.getId()));
        magazineTitleField.setText(magazine.getTitle());
        magazineYearField.setText(String.valueOf(magazine.getYear()));
        magazineIssueField.setText(String.valueOf(magazine.getIssueNumber()));
    }

    private void clearBookForm() {
        bookIdField.setText("");
        bookTitleField.setText("");
        bookYearField.setText("");
        bookAuthorField.setText("");
        bookTable.clearSelection();
    }

    private void clearMagazineForm() {
        magazineIdField.setText("");
        magazineTitleField.setText("");
        magazineYearField.setText("");
        magazineIssueField.setText("");
        magazineTable.clearSelection();
    }

    private void refreshAll() {
        refreshBooks();
        refreshMagazines();
    }

    private void refreshBooks() {
        executeAction("refresh books", () -> bookTableModel.setBooks(bookDao.findAll()));
    }

    private void refreshMagazines() {
        executeAction("refresh magazines", () -> magazineTableModel.setMagazines(magazineDao.findAll()));
    }

    private void selectBookById(Long id) {
        if (id == null || bookTable == null) {
            return;
        }

        int rowIndex = bookTableModel.indexOf(id);
        if (rowIndex >= 0) {
            bookTable.setRowSelectionInterval(rowIndex, rowIndex);
        }
    }

    private void selectMagazineById(Long id) {
        if (id == null || magazineTable == null) {
            return;
        }

        int rowIndex = magazineTableModel.indexOf(id);
        if (rowIndex >= 0) {
            magazineTable.setRowSelectionInterval(rowIndex, rowIndex);
        }
    }

    private boolean confirmDelete(String message) {
        return JOptionPane.showConfirmDialog(
                this,
                message,
                "Подтверждение",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        ) == JOptionPane.YES_OPTION;
    }

    private void showInfo(String message) {
        JOptionPane.showMessageDialog(this, message, "Информация", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    private void appendLog(String message) {
        logArea.append("[%s] %s%n".formatted(LocalTime.now().format(TIME_FORMAT), message));
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void executeAction(String actionName, UiAction action) {
        try {
            action.run();
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            LOGGER.log(Level.SEVERE, "Database error during " + actionName + ".", exception);
            showError("Ошибка базы данных: " + exception.getMessage());
        } catch (Exception exception) {
            LOGGER.log(Level.SEVERE, "Unexpected error during " + actionName + ".", exception);
            showError("Непредвиденная ошибка: " + exception.getMessage());
        }
    }

    @FunctionalInterface
    private interface UiAction {
        void run() throws Exception;
    }

    private static final class BookTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Название", "Год", "Автор"};
        private List<Book> books = new ArrayList<>();

        @Override
        public int getRowCount() {
            return books.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Book book = books.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> book.getId();
                case 1 -> book.getTitle();
                case 2 -> book.getYear();
                case 3 -> book.getAuthor();
                default -> "";
            };
        }

        public void setBooks(List<Book> books) {
            this.books = new ArrayList<>(books);
            fireTableDataChanged();
        }

        public Book getBookAt(int rowIndex) {
            return books.get(rowIndex);
        }

        public int indexOf(Long id) {
            for (int index = 0; index < books.size(); index++) {
                if (id.equals(books.get(index).getId())) {
                    return index;
                }
            }
            return -1;
        }
    }

    private static final class MagazineTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Название", "Год", "Выпуск"};
        private List<Magazine> magazines = new ArrayList<>();

        @Override
        public int getRowCount() {
            return magazines.size();
        }

        @Override
        public int getColumnCount() {
            return columns.length;
        }

        @Override
        public String getColumnName(int column) {
            return columns[column];
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            Magazine magazine = magazines.get(rowIndex);
            return switch (columnIndex) {
                case 0 -> magazine.getId();
                case 1 -> magazine.getTitle();
                case 2 -> magazine.getYear();
                case 3 -> magazine.getIssueNumber();
                default -> "";
            };
        }

        public void setMagazines(List<Magazine> magazines) {
            this.magazines = new ArrayList<>(magazines);
            fireTableDataChanged();
        }

        public Magazine getMagazineAt(int rowIndex) {
            return magazines.get(rowIndex);
        }

        public int indexOf(Long id) {
            for (int index = 0; index < magazines.size(); index++) {
                if (id.equals(magazines.get(index).getId())) {
                    return index;
                }
            }
            return -1;
        }
    }
}
