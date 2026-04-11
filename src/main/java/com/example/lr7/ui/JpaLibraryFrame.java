package com.example.lr7.ui;

import com.example.lr7.model.Book;
import com.example.lr7.model.Edition;
import com.example.lr7.model.Magazine;
import com.example.lr7.model.Publisher;
import com.example.lr7.repository.BookRepository;
import com.example.lr7.repository.EditionRepository;
import com.example.lr7.repository.MagazineRepository;
import com.example.lr7.repository.PublisherRepository;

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
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class JpaLibraryFrame extends JFrame {
    private static final Logger LOGGER = Logger.getLogger(JpaLibraryFrame.class.getName());
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final BookRepository bookRepository;
    private final MagazineRepository magazineRepository;
    private final EditionRepository editionRepository;
    private final PublisherRepository publisherRepository;
    private final Runnable onClose;

    private final BookTableModel bookTableModel = new BookTableModel();
    private final MagazineTableModel magazineTableModel = new MagazineTableModel();
    private final JTextArea logArea = new JTextArea(8, 0);
    private final JTextArea queryResultArea = new JTextArea();

    private JTextField bookIdField;
    private JTextField bookTitleField;
    private JTextField bookYearField;
    private JTextField bookAuthorField;
    private JTextField bookPublisherField;
    private JTextField bookPublisherCountryField;
    private JTable bookTable;

    private JTextField magazineIdField;
    private JTextField magazineTitleField;
    private JTextField magazineYearField;
    private JTextField magazineIssueField;
    private JTextField magazinePublisherField;
    private JTextField magazinePublisherCountryField;
    private JTable magazineTable;

    private JTextField titleQueryField;
    private JTextField authorQueryField;
    private JTextField publisherQueryField;
    private JTextField deletePublisherField;

    public JpaLibraryFrame(
            BookRepository bookRepository,
            MagazineRepository magazineRepository,
            EditionRepository editionRepository,
            PublisherRepository publisherRepository,
            Runnable onClose
    ) {
        this.bookRepository = bookRepository;
        this.magazineRepository = magazineRepository;
        this.editionRepository = editionRepository;
        this.publisherRepository = publisherRepository;
        this.onClose = onClose;

        setTitle("Лабораторная 7 - Hibernate/JPA");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1280, 820));
        setLocationRelativeTo(null);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                JpaLibraryFrame.this.onClose.run();
            }
        });

        logArea.setEditable(false);
        logArea.setLineWrap(true);
        logArea.setWrapStyleWord(true);

        queryResultArea.setEditable(false);
        queryResultArea.setLineWrap(true);
        queryResultArea.setWrapStyleWord(true);

        JPanel contentPanel = new JPanel(new BorderLayout(12, 12));
        contentPanel.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        contentPanel.add(createToolbar(), BorderLayout.NORTH);
        contentPanel.add(createContent(), BorderLayout.CENTER);
        setContentPane(contentPanel);

        refreshAll();
        showRelatedObjects();
        appendLog("Приложение запущено. Окно работает на JPA/Hibernate и EntityManager.");
    }

    private JToolBar createToolbar() {
        JToolBar toolBar = new JToolBar();
        toolBar.setFloatable(false);

        JButton refreshButton = new JButton("Обновить всё");
        refreshButton.addActionListener(event -> refreshAll());

        JButton relationsButton = new JButton("Связанные объекты");
        relationsButton.addActionListener(event -> executeAction("show relations", this::showRelatedObjects));

        JButton clearLogButton = new JButton("Очистить журнал");
        clearLogButton.addActionListener(event -> logArea.setText(""));

        toolBar.add(refreshButton);
        toolBar.add(relationsButton);
        toolBar.add(clearLogButton);
        return toolBar;
    }

    private JSplitPane createContent() {
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Книги", createBookPanel());
        tabs.addTab("Журналы", createMagazinePanel());
        tabs.addTab("JPQL и связи", createQueryPanel());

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
        bookPublisherField = new JTextField(22);
        bookPublisherCountryField = new JTextField(22);

        JPanel formPanel = createFormPanel("Форма книги");
        addField(formPanel, 0, "ID", bookIdField);
        addField(formPanel, 1, "Название", bookTitleField);
        addField(formPanel, 2, "Год", bookYearField);
        addField(formPanel, 3, "Автор", bookAuthorField);
        addField(formPanel, 4, "Издатель", bookPublisherField);
        addField(formPanel, 5, "Страна издателя", bookPublisherCountryField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton createButton = new JButton("Создать");
        createButton.addActionListener(event -> executeAction("create book", () -> {
            Book book = readBookFromForm(false);
            bookRepository.save(book);
            refreshBooks();
            loadBookIntoForm(bookRepository.findById(book.getId()).orElse(book));
            selectBookById(book.getId());
            appendLog("Создана книга: " + formatBook(book));
        }));

        JButton findButton = new JButton("Найти по ID");
        findButton.addActionListener(event -> executeAction("find book", () -> {
            long id = parseRequiredLong(bookIdField, "Введите ID книги.");
            Optional<Book> book = bookRepository.findById(id);
            if (book.isPresent()) {
                loadBookIntoForm(book.get());
                selectBookById(id);
                appendLog("Найдена книга: " + formatBook(book.get()));
            } else {
                showInfo("Книга с ID " + id + " не найдена.");
            }
        }));

        JButton updateButton = new JButton("Обновить");
        updateButton.addActionListener(event -> executeAction("update book", () -> {
            Book book = readBookFromForm(true);
            Book updatedBook = bookRepository.update(book);
            Book reloadedBook = bookRepository.findById(updatedBook.getId()).orElse(updatedBook);
            refreshBooks();
            loadBookIntoForm(reloadedBook);
            selectBookById(reloadedBook.getId());
            appendLog("Обновлена книга: " + formatBook(reloadedBook));
        }));

        JButton deleteButton = new JButton("Удалить");
        deleteButton.addActionListener(event -> executeAction("delete book", () -> {
            long id = parseRequiredLong(bookIdField, "Введите ID книги для удаления.");
            if (confirmDelete("Удалить книгу с ID " + id + "?")) {
                bookRepository.delete(id);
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
        magazinePublisherField = new JTextField(22);
        magazinePublisherCountryField = new JTextField(22);

        JPanel formPanel = createFormPanel("Форма журнала");
        addField(formPanel, 0, "ID", magazineIdField);
        addField(formPanel, 1, "Название", magazineTitleField);
        addField(formPanel, 2, "Год", magazineYearField);
        addField(formPanel, 3, "Номер выпуска", magazineIssueField);
        addField(formPanel, 4, "Издатель", magazinePublisherField);
        addField(formPanel, 5, "Страна издателя", magazinePublisherCountryField);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton createButton = new JButton("Создать");
        createButton.addActionListener(event -> executeAction("create magazine", () -> {
            Magazine magazine = readMagazineFromForm(false);
            magazineRepository.save(magazine);
            refreshMagazines();
            loadMagazineIntoForm(magazineRepository.findById(magazine.getId()).orElse(magazine));
            selectMagazineById(magazine.getId());
            appendLog("Создан журнал: " + formatMagazine(magazine));
        }));

        JButton findButton = new JButton("Найти по ID");
        findButton.addActionListener(event -> executeAction("find magazine", () -> {
            long id = parseRequiredLong(magazineIdField, "Введите ID журнала.");
            Optional<Magazine> magazine = magazineRepository.findById(id);
            if (magazine.isPresent()) {
                loadMagazineIntoForm(magazine.get());
                selectMagazineById(id);
                appendLog("Найден журнал: " + formatMagazine(magazine.get()));
            } else {
                showInfo("Журнал с ID " + id + " не найден.");
            }
        }));

        JButton updateButton = new JButton("Обновить");
        updateButton.addActionListener(event -> executeAction("update magazine", () -> {
            Magazine magazine = readMagazineFromForm(true);
            Magazine updatedMagazine = magazineRepository.update(magazine);
            Magazine reloadedMagazine = magazineRepository.findById(updatedMagazine.getId()).orElse(updatedMagazine);
            refreshMagazines();
            loadMagazineIntoForm(reloadedMagazine);
            selectMagazineById(reloadedMagazine.getId());
            appendLog("Обновлён журнал: " + formatMagazine(reloadedMagazine));
        }));

        JButton deleteButton = new JButton("Удалить");
        deleteButton.addActionListener(event -> executeAction("delete magazine", () -> {
            long id = parseRequiredLong(magazineIdField, "Введите ID журнала для удаления.");
            if (confirmDelete("Удалить журнал с ID " + id + "?")) {
                magazineRepository.delete(id);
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

    private JPanel createQueryPanel() {
        titleQueryField = new JTextField("Java", 20);
        authorQueryField = new JTextField("Orwell", 20);
        publisherQueryField = new JTextField("OReilly Media", 20);
        deletePublisherField = new JTextField(20);

        JPanel queryForm = createFormPanel("JPQL-запросы");
        addField(queryForm, 0, "Фрагмент названия", titleQueryField);
        addField(queryForm, 1, "Фрагмент автора", authorQueryField);
        addField(queryForm, 2, "Издатель", publisherQueryField);
        addField(queryForm, 3, "Удалить издателя", deletePublisherField);

        JLabel descriptionLabel = new JLabel(
                "<html>На этой вкладке можно выполнить JPQL-запросы, посмотреть связанные объекты<br>" +
                        "и продемонстрировать каскадное удаление издателя вместе с его изданиями.</html>"
        );
        descriptionLabel.setVerticalAlignment(SwingConstants.TOP);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JButton titleButton = new JButton("Поиск по названию");
        titleButton.addActionListener(event -> executeAction("query by title", this::showEditionsByTitle));

        JButton authorButton = new JButton("Поиск по автору");
        authorButton.addActionListener(event -> executeAction("query by author", this::showBooksByAuthor));

        JButton publisherButton = new JButton("Поиск по издателю");
        publisherButton.addActionListener(event -> executeAction("query by publisher", this::showEditionsByPublisher));

        JButton relationsButton = new JButton("Показать связи");
        relationsButton.addActionListener(event -> executeAction("show relations", this::showRelatedObjects));

        JButton deletePublisherButton = new JButton("Cascade delete");
        deletePublisherButton.addActionListener(event -> executeAction("cascade delete publisher", this::deletePublisherWithCascade));

        JButton clearButton = new JButton("Очистить вывод");
        clearButton.addActionListener(event -> queryResultArea.setText(""));

        buttonPanel.add(titleButton);
        buttonPanel.add(authorButton);
        buttonPanel.add(publisherButton);
        buttonPanel.add(relationsButton);
        buttonPanel.add(deletePublisherButton);
        buttonPanel.add(clearButton);

        JScrollPane resultScrollPane = new JScrollPane(queryResultArea);
        resultScrollPane.setBorder(BorderFactory.createTitledBorder("Результаты"));

        JPanel topPanel = new JPanel(new BorderLayout(0, 8));
        topPanel.add(descriptionLabel, BorderLayout.NORTH);
        topPanel.add(queryForm, BorderLayout.CENTER);
        topPanel.add(buttonPanel, BorderLayout.SOUTH);

        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.add(topPanel, BorderLayout.NORTH);
        panel.add(resultScrollPane, BorderLayout.CENTER);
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
        book.setPublisher(readPublisher(bookPublisherField, bookPublisherCountryField));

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
        magazine.setPublisher(readPublisher(magazinePublisherField, magazinePublisherCountryField));

        if (requireId) {
            magazine.setId(parseRequiredLong(magazineIdField, "Введите ID журнала."));
        }

        return magazine;
    }

    private Publisher readPublisher(JTextField publisherField, JTextField countryField) {
        return new Publisher(
                requireText(publisherField, "Введите название издателя."),
                requireText(countryField, "Введите страну издателя.")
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
        if (book.getPublisher() != null) {
            bookPublisherField.setText(book.getPublisher().getName());
            bookPublisherCountryField.setText(book.getPublisher().getCountry());
        }
    }

    private void loadMagazineIntoForm(Magazine magazine) {
        magazineIdField.setText(String.valueOf(magazine.getId()));
        magazineTitleField.setText(magazine.getTitle());
        magazineYearField.setText(String.valueOf(magazine.getYear()));
        magazineIssueField.setText(String.valueOf(magazine.getIssueNumber()));
        if (magazine.getPublisher() != null) {
            magazinePublisherField.setText(magazine.getPublisher().getName());
            magazinePublisherCountryField.setText(magazine.getPublisher().getCountry());
        }
    }

    private void clearBookForm() {
        bookIdField.setText("");
        bookTitleField.setText("");
        bookYearField.setText("");
        bookAuthorField.setText("");
        bookPublisherField.setText("");
        bookPublisherCountryField.setText("");
        bookTable.clearSelection();
    }

    private void clearMagazineForm() {
        magazineIdField.setText("");
        magazineTitleField.setText("");
        magazineYearField.setText("");
        magazineIssueField.setText("");
        magazinePublisherField.setText("");
        magazinePublisherCountryField.setText("");
        magazineTable.clearSelection();
    }

    private void refreshAll() {
        refreshBooks();
        refreshMagazines();
    }

    private void refreshBooks() {
        executeAction("refresh books", () -> bookTableModel.setBooks(bookRepository.findAll()));
    }

    private void refreshMagazines() {
        executeAction("refresh magazines", () -> magazineTableModel.setMagazines(magazineRepository.findAll()));
    }

    private void showEditionsByTitle() {
        String fragment = requireText(titleQueryField, "Введите фрагмент названия.");
        List<Edition> editions = editionRepository.findByTitleContaining(fragment);
        queryResultArea.setText(formatEditions("JPQL: поиск по названию", editions));
        appendLog("Выполнен JPQL-запрос по названию: " + fragment);
    }

    private void showBooksByAuthor() {
        String fragment = requireText(authorQueryField, "Введите фрагмент автора.");
        List<Book> books = bookRepository.findByAuthorContaining(fragment);
        queryResultArea.setText(formatBooks("JPQL: поиск по автору", books));
        appendLog("Выполнен JPQL-запрос по автору: " + fragment);
    }

    private void showEditionsByPublisher() {
        String publisherName = requireText(publisherQueryField, "Введите название издателя.");
        List<Edition> editions = editionRepository.findByPublisherName(publisherName);
        queryResultArea.setText(formatEditions("JPQL: поиск по издателю", editions));
        appendLog("Выполнен JPQL-запрос по издателю: " + publisherName);
    }

    private void showRelatedObjects() {
        List<Publisher> publishers = publisherRepository.findAllWithEditions();
        StringBuilder builder = new StringBuilder("Связанные объекты Publisher -> Editions").append(System.lineSeparator());
        builder.append(System.lineSeparator());

        if (publishers.isEmpty()) {
            builder.append("Записей пока нет.");
        } else {
            for (Publisher publisher : publishers) {
                builder.append("Publisher: ")
                        .append(publisher.getName())
                        .append(" (")
                        .append(publisher.getCountry())
                        .append(")")
                        .append(System.lineSeparator());

                if (publisher.getEditions().isEmpty()) {
                    builder.append("  Изданий нет").append(System.lineSeparator());
                } else {
                    for (Edition edition : publisher.getEditions()) {
                        builder.append("  ")
                                .append(formatEditionLine(edition))
                                .append(System.lineSeparator());
                    }
                }

                builder.append(System.lineSeparator());
            }
        }

        queryResultArea.setText(builder.toString());
        appendLog("Показаны связанные объекты издателей и изданий.");
    }

    private void deletePublisherWithCascade() {
        String publisherName = requireText(deletePublisherField, "Введите издателя для каскадного удаления.");
        Optional<Publisher> publisher = publisherRepository.findByName(publisherName);

        if (publisher.isEmpty()) {
            showInfo("Издатель '" + publisherName + "' не найден.");
            return;
        }

        Publisher publisherToDelete = publisher.get();
        if (!confirmDelete("Удалить издателя '" + publisherToDelete.getName() + "' вместе со связанными изданиями?")) {
            return;
        }

        publisherRepository.delete(publisherToDelete.getId());
        refreshAll();
        showRelatedObjects();
        appendLog("Каскадно удалён издатель: " + publisherToDelete.getName());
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

    private String formatBook(Book book) {
        return "%s, издатель=%s".formatted(book, book.getPublisher().getName());
    }

    private String formatMagazine(Magazine magazine) {
        return "%s, издатель=%s".formatted(magazine, magazine.getPublisher().getName());
    }

    private String formatEditions(String title, List<Edition> editions) {
        StringBuilder builder = new StringBuilder(title).append(System.lineSeparator()).append(System.lineSeparator());
        if (editions.isEmpty()) {
            builder.append("Ничего не найдено.");
            return builder.toString();
        }

        for (Edition edition : editions) {
            builder.append(formatEditionLine(edition)).append(System.lineSeparator());
        }
        return builder.toString();
    }

    private String formatBooks(String title, List<Book> books) {
        StringBuilder builder = new StringBuilder(title).append(System.lineSeparator()).append(System.lineSeparator());
        if (books.isEmpty()) {
            builder.append("Ничего не найдено.");
            return builder.toString();
        }

        for (Book book : books) {
            builder.append(formatEditionLine(book)).append(System.lineSeparator());
        }
        return builder.toString();
    }

    private String formatEditionLine(Edition edition) {
        if (edition instanceof Book book) {
            return "Book{id=%d, title='%s', year=%d, author='%s', publisher='%s'}".formatted(
                    book.getId(),
                    book.getTitle(),
                    book.getYear(),
                    book.getAuthor(),
                    book.getPublisher().getName()
            );
        }

        if (edition instanceof Magazine magazine) {
            return "Magazine{id=%d, title='%s', year=%d, issue=%d, publisher='%s'}".formatted(
                    magazine.getId(),
                    magazine.getTitle(),
                    magazine.getYear(),
                    magazine.getIssueNumber(),
                    magazine.getPublisher().getName()
            );
        }

        return "Edition{id=%d, title='%s', year=%d, publisher='%s'}".formatted(
                edition.getId(),
                edition.getTitle(),
                edition.getYear(),
                edition.getPublisher().getName()
        );
    }

    private void executeAction(String actionName, UiAction action) {
        try {
            action.run();
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (Exception exception) {
            LOGGER.log(Level.SEVERE, "Unexpected error during " + actionName + ".", exception);
            showError("Ошибка: " + exception.getMessage());
        }
    }

    @FunctionalInterface
    private interface UiAction {
        void run() throws Exception;
    }

    private static final class BookTableModel extends AbstractTableModel {
        private final String[] columns = {"ID", "Название", "Год", "Автор", "Издатель"};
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
                case 4 -> book.getPublisher().getName();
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
        private final String[] columns = {"ID", "Название", "Год", "Выпуск", "Издатель"};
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
                case 4 -> magazine.getPublisher().getName();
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
