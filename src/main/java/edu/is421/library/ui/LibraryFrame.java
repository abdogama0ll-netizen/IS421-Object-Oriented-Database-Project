package edu.is421.library.ui;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableModel;

import edu.is421.library.model.Book;
import edu.is421.library.model.Category;
import edu.is421.library.model.Loan;
import edu.is421.library.model.Member;
import edu.is421.library.report.Reports;
import edu.is421.library.service.LibraryService;

/**
 * The Swing front end: four tabs over the same service layer.
 *
 * <ul>
 *   <li>Books: create, read, update and delete books.</li>
 *   <li>Members: create, read, update and delete members.</li>
 *   <li>Loans: borrow a copy, take a copy back, list overdue loans.</li>
 *   <li>Reports: the aggregate JPQL queries.</li>
 * </ul>
 *
 * <p>The GUI holds no database logic of its own; every button ends in a
 * {@link LibraryService} call, so a rule broken in the form shows the same error
 * the console demo would show.</p>
 */
public class LibraryFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    private final transient LibraryService service;
    private final transient Reports reports;
    private final Map<String, String> reportCatalog;

    private final JLabel statusBar = new JLabel(" ");

    // --- Books tab
    private final DefaultTableModel bookModel = readOnlyModel(
            new String[] {"ID", "ISBN", "Title", "Author", "Year", "Price", "Copies", "Available", "Category"});
    private final JTable bookTable = new JTable(bookModel);
    private final JTextField bookSearch = new JTextField(16);
    private final JTextField isbnField = new JTextField();
    private final JTextField titleField = new JTextField();
    private final JTextField authorField = new JTextField();
    private final JTextField yearField = new JTextField();
    private final JTextField priceField = new JTextField();
    private final JTextField copiesField = new JTextField();
    private final JComboBox<Category> categoryBox = new JComboBox<>();
    private transient List<Book> currentBooks = new ArrayList<>();

    // --- Members tab
    private final DefaultTableModel memberModel = readOnlyModel(
            new String[] {"ID", "Name", "Email", "Phone", "Joined", "Active"});
    private final JTable memberTable = new JTable(memberModel);
    private final JTextField memberSearch = new JTextField(16);
    private final JTextField nameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JCheckBox activeBox = new JCheckBox("Active", true);
    private transient List<Member> currentMembers = new ArrayList<>();

    // --- Loans tab
    private final DefaultTableModel loanModel = readOnlyModel(
            new String[] {"ID", "Book", "Member", "Borrowed", "Due", "Returned", "Fine"});
    private final JTable loanTable = new JTable(loanModel);
    private final JComboBox<Member> loanMemberBox = new JComboBox<>();
    private final JComboBox<Book> loanBookBox = new JComboBox<>();
    private final JTextField daysField = new JTextField(String.valueOf(LibraryService.DEFAULT_LOAN_DAYS), 4);
    private final JCheckBox overdueOnly = new JCheckBox("Overdue only");
    private transient List<Loan> currentLoans = new ArrayList<>();

    // --- Reports tab
    private final JComboBox<String> reportBox;
    private final JTextArea reportArea = new JTextArea();

    public LibraryFrame(LibraryService service) {
        super("IS421 Library - ObjectDB");
        this.service = service;
        this.reports = new Reports();
        this.reportCatalog = reports.catalog();
        this.reportBox = new JComboBox<>(reportCatalog.values().toArray(new String[0]));

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 660));

        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Books", buildBooksTab());
        tabs.addTab("Members", buildMembersTab());
        tabs.addTab("Loans", buildLoansTab());
        tabs.addTab("Reports", buildReportsTab());

        JPanel root = new JPanel(new BorderLayout());
        root.add(tabs, BorderLayout.CENTER);
        statusBar.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        root.add(statusBar, BorderLayout.SOUTH);
        setContentPane(root);

        refreshAll();
        pack();
        setLocationRelativeTo(null);
    }

    // ==================================================================
    // Books tab
    // ==================================================================

    private JPanel buildBooksTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel form = new JPanel(new GridLayout(0, 4, 8, 6));
        form.add(new JLabel("ISBN"));
        form.add(isbnField);
        form.add(new JLabel("Title"));
        form.add(titleField);
        form.add(new JLabel("Author"));
        form.add(authorField);
        form.add(new JLabel("Published year"));
        form.add(yearField);
        form.add(new JLabel("Price (EGP)"));
        form.add(priceField);
        form.add(new JLabel("Total copies"));
        form.add(copiesField);
        form.add(new JLabel("Category"));
        form.add(categoryBox);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton addButton = new JButton("Add book");
        addButton.addActionListener(e -> addBook());
        JButton saveButton = new JButton("Save changes");
        saveButton.addActionListener(e -> updateBook());
        JButton deleteButton = new JButton("Delete");
        deleteButton.addActionListener(e -> deleteBook());
        JButton clearButton = new JButton("Clear form");
        clearButton.addActionListener(e -> clearBookForm());
        buttons.add(addButton);
        buttons.add(saveButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);

        JPanel north = new JPanel(new BorderLayout());
        north.add(form, BorderLayout.CENTER);
        north.add(buttons, BorderLayout.SOUTH);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        search.add(new JLabel("Search by title:"));
        search.add(bookSearch);
        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> refreshBooks(bookSearch.getText()));
        JButton allButton = new JButton("Show all");
        allButton.addActionListener(e -> {
            bookSearch.setText("");
            refreshBooks("");
        });
        search.add(searchButton);
        search.add(allButton);

        bookTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        bookTable.setAutoCreateRowSorter(true);
        setColumnWidths(bookTable, 50, 140, 190, 150, 60, 80, 70, 80, 150);
        bookTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectBookRow();
            }
        });

        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.add(search, BorderLayout.NORTH);
        center.add(new JScrollPane(bookTable), BorderLayout.CENTER);

        panel.add(north, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private void selectBookRow() {
        int viewRow = bookTable.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int row = bookTable.convertRowIndexToModel(viewRow);
        if (row >= currentBooks.size()) {
            return;
        }
        Book book = currentBooks.get(row);
        isbnField.setText(book.getIsbn());
        titleField.setText(book.getTitle());
        authorField.setText(book.getAuthor());
        yearField.setText(String.valueOf(book.getPublishedYear()));
        priceField.setText(String.valueOf(book.getPrice()));
        copiesField.setText(String.valueOf(book.getTotalCopies()));
        selectCategory(book.getCategory());
        status("Editing '" + book.getTitle() + "' (id " + book.getId() + ")");
    }

    private void addBook() {
        try {
            Category category = (Category) categoryBox.getSelectedItem();
            if (category == null) {
                throw new IllegalStateException("There is no category to file the book under yet.");
            }
            Book book = service.addBook(isbnField.getText(), titleField.getText(), authorField.getText(),
                    parseInt(yearField, "Published year"), parseDouble(priceField, "Price"),
                    parseInt(copiesField, "Total copies"), category.getId());
            refreshAll();
            clearBookForm();
            status("Added '" + book.getTitle() + "'.");
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void updateBook() {
        int viewRow = bookTable.getSelectedRow();
        if (viewRow < 0) {
            error(new IllegalStateException("Select a book in the table first."));
            return;
        }
        Book selected = currentBooks.get(bookTable.convertRowIndexToModel(viewRow));
        try {
            Category category = (Category) categoryBox.getSelectedItem();
            if (category == null) {
                throw new IllegalStateException("Pick a category.");
            }
            service.updateBook(selected.getId(), isbnField.getText(), titleField.getText(), authorField.getText(),
                    parseInt(yearField, "Published year"), parseDouble(priceField, "Price"),
                    parseInt(copiesField, "Total copies"), category.getId());
            refreshAll();
            status("Saved changes to '" + selected.getTitle() + "'.");
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void deleteBook() {
        int viewRow = bookTable.getSelectedRow();
        if (viewRow < 0) {
            error(new IllegalStateException("Select a book in the table first."));
            return;
        }
        Book selected = currentBooks.get(bookTable.convertRowIndexToModel(viewRow));
        int answer = JOptionPane.showConfirmDialog(this, "Delete '" + selected.getTitle() + "'?",
                "Delete book", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.deleteBook(selected.getId());
            refreshAll();
            clearBookForm();
            status("Deleted '" + selected.getTitle() + "'.");
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void clearBookForm() {
        isbnField.setText("");
        titleField.setText("");
        authorField.setText("");
        yearField.setText("");
        priceField.setText("");
        copiesField.setText("");
        bookTable.clearSelection();
    }

    private void refreshBooks(String filter) {
        currentBooks = service.searchBooks(filter);
        bookModel.setRowCount(0);
        for (Book book : currentBooks) {
            bookModel.addRow(new Object[] {
                    book.getId(), book.getIsbn(), book.getTitle(), book.getAuthor(),
                    book.getPublishedYear(), String.format("%.2f", book.getPrice()),
                    book.getTotalCopies(), book.getAvailableCopies(),
                    book.getCategory() == null ? "" : book.getCategory().getName()});
        }
        status(currentBooks.size() + " book(s) shown");
    }

    private void selectCategory(Category category) {
        if (category == null || categoryBox.getItemCount() == 0) {
            return;
        }
        for (int i = 0; i < categoryBox.getItemCount(); i++) {
            if (categoryBox.getItemAt(i).getId() == category.getId()) {
                categoryBox.setSelectedIndex(i);
                return;
            }
        }
    }

    // ==================================================================
    // Members tab
    // ==================================================================

    private JPanel buildMembersTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel form = new JPanel(new GridLayout(0, 4, 8, 6));
        form.add(new JLabel("Full name"));
        form.add(nameField);
        form.add(new JLabel("Email"));
        form.add(emailField);
        form.add(new JLabel("Phone"));
        form.add(phoneField);
        form.add(new JLabel("Status"));
        form.add(activeBox);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton addButton = new JButton("Add member");
        addButton.addActionListener(e -> addMember());
        JButton saveButton = new JButton("Save changes");
        saveButton.addActionListener(e -> updateMember());
        JButton deleteButton = new JButton("Delete");
        deleteButton.addActionListener(e -> deleteMember());
        JButton clearButton = new JButton("Clear form");
        clearButton.addActionListener(e -> clearMemberForm());
        buttons.add(addButton);
        buttons.add(saveButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);

        JPanel north = new JPanel(new BorderLayout());
        north.add(form, BorderLayout.CENTER);
        north.add(buttons, BorderLayout.SOUTH);

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        search.add(new JLabel("Filter by name or email:"));
        search.add(memberSearch);
        JButton filterButton = new JButton("Filter");
        filterButton.addActionListener(e -> refreshMembers(memberSearch.getText()));
        search.add(filterButton);

        memberTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setColumnWidths(memberTable, 50, 170, 220, 140, 110, 70);
        memberTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                selectMemberRow();
            }
        });

        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.add(search, BorderLayout.NORTH);
        center.add(new JScrollPane(memberTable), BorderLayout.CENTER);

        panel.add(north, BorderLayout.NORTH);
        panel.add(center, BorderLayout.CENTER);
        return panel;
    }

    private void selectMemberRow() {
        int row = memberTable.getSelectedRow();
        if (row < 0 || row >= currentMembers.size()) {
            return;
        }
        Member member = currentMembers.get(row);
        nameField.setText(member.getFullName());
        emailField.setText(member.getEmail());
        phoneField.setText(member.getPhone());
        activeBox.setSelected(member.isActive());
        status("Editing '" + member.getFullName() + "' (id " + member.getId() + ")");
    }

    private void addMember() {
        try {
            Member member = service.addMember(nameField.getText(), emailField.getText(),
                    phoneField.getText(), activeBox.isSelected());
            refreshAll();
            clearMemberForm();
            status("Added member '" + member.getFullName() + "'.");
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void updateMember() {
        int row = memberTable.getSelectedRow();
        if (row < 0 || row >= currentMembers.size()) {
            error(new IllegalStateException("Select a member in the table first."));
            return;
        }
        Member selected = currentMembers.get(row);
        try {
            service.updateMember(selected.getId(), nameField.getText(), emailField.getText(),
                    phoneField.getText(), activeBox.isSelected());
            refreshAll();
            status("Saved changes to '" + selected.getFullName() + "'.");
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void deleteMember() {
        int row = memberTable.getSelectedRow();
        if (row < 0 || row >= currentMembers.size()) {
            error(new IllegalStateException("Select a member in the table first."));
            return;
        }
        Member selected = currentMembers.get(row);
        int answer = JOptionPane.showConfirmDialog(this, "Delete '" + selected.getFullName() + "'?",
                "Delete member", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            service.deleteMember(selected.getId());
            refreshAll();
            clearMemberForm();
            status("Deleted '" + selected.getFullName() + "'.");
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void clearMemberForm() {
        nameField.setText("");
        emailField.setText("");
        phoneField.setText("");
        activeBox.setSelected(true);
        memberTable.clearSelection();
    }

    private void refreshMembers(String filter) {
        String needle = filter == null ? "" : filter.trim().toLowerCase();
        List<Member> all = service.listMembers();
        currentMembers = new ArrayList<>();
        for (Member member : all) {
            if (needle.isEmpty()
                    || member.getFullName().toLowerCase().contains(needle)
                    || member.getEmail().toLowerCase().contains(needle)) {
                currentMembers.add(member);
            }
        }
        memberModel.setRowCount(0);
        for (Member member : currentMembers) {
            memberModel.addRow(new Object[] {
                    member.getId(), member.getFullName(), member.getEmail(), member.getPhone(),
                    member.getJoinDate(), member.isActive() ? "yes" : "no"});
        }
        status(currentMembers.size() + " member(s) shown");
    }

    // ==================================================================
    // Loans tab
    // ==================================================================

    private JPanel buildLoansTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        loanMemberBox.setRenderer(new MemberRenderer());
        loanBookBox.setRenderer(new BookRenderer());
        loanMemberBox.setPreferredSize(new Dimension(230, 26));
        loanBookBox.setPreferredSize(new Dimension(330, 26));

        JPanel form = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        form.add(new JLabel("Member"));
        form.add(loanMemberBox);
        form.add(new JLabel("Book"));
        form.add(loanBookBox);
        form.add(new JLabel("Days"));
        form.add(daysField);
        JButton borrowButton = new JButton("Borrow");
        borrowButton.addActionListener(e -> borrow());
        form.add(borrowButton);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        JButton returnButton = new JButton("Return selected loan");
        returnButton.addActionListener(e -> returnLoan());
        actions.add(returnButton);
        overdueOnly.addActionListener(e -> refreshLoans());
        actions.add(overdueOnly);
        JButton refreshButton = new JButton("Refresh");
        refreshButton.addActionListener(e -> refreshAll());
        actions.add(refreshButton);

        JPanel north = new JPanel(new BorderLayout());
        north.add(form, BorderLayout.NORTH);
        north.add(actions, BorderLayout.SOUTH);

        loanTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setColumnWidths(loanTable, 50, 230, 170, 110, 130, 110, 80);

        panel.add(north, BorderLayout.NORTH);
        panel.add(new JScrollPane(loanTable), BorderLayout.CENTER);
        return panel;
    }

    private void borrow() {
        try {
            Member member = (Member) loanMemberBox.getSelectedItem();
            Book book = (Book) loanBookBox.getSelectedItem();
            if (member == null || book == null) {
                throw new IllegalStateException("Pick a member and a book first.");
            }
            Loan loan = service.borrowBook(member.getEmail(), book.getIsbn(), parseInt(daysField, "Days"));
            refreshAll();
            status("Borrowed '" + loan.getBook().getTitle() + "' to " + loan.getMember().getFullName()
                    + ", due " + loan.getDueDate() + ".");
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void returnLoan() {
        int row = loanTable.getSelectedRow();
        if (row < 0 || row >= currentLoans.size()) {
            error(new IllegalStateException("Select a loan in the table first."));
            return;
        }
        Loan selected = currentLoans.get(row);
        try {
            Loan returned = service.returnLoan(selected.getId());
            refreshAll();
            String fine = returned.getFine() > 0
                    ? " Late fee: " + String.format("%.2f", returned.getFine()) + " EGP."
                    : " Returned on time.";
            status("Took back '" + returned.getBook().getTitle() + "'." + fine);
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    private void refreshLoans() {
        currentLoans = overdueOnly.isSelected() ? service.overdueLoans() : service.listLoans();
        loanModel.setRowCount(0);
        LocalDate today = LocalDate.now();
        for (Loan loan : currentLoans) {
            String due = loan.getDueDate() + (loan.isOverdue(today) ? " (late)" : "");
            loanModel.addRow(new Object[] {
                    loan.getId(),
                    loan.getBook() == null ? "" : loan.getBook().getTitle(),
                    loan.getMember() == null ? "" : loan.getMember().getFullName(),
                    loan.getBorrowDate(), due,
                    loan.getReturnDate() == null ? "-" : loan.getReturnDate().toString(),
                    loan.getFine() == 0 ? "-" : String.format("%.2f", loan.getFine())});
        }
        status(currentLoans.size() + " loan(s) shown");
    }

    private void refreshLoanCombos() {
        Object selectedMember = loanMemberBox.getSelectedItem();
        Object selectedBook = loanBookBox.getSelectedItem();
        loanMemberBox.removeAllItems();
        for (Member member : service.activeMembers()) {
            loanMemberBox.addItem(member);
        }
        loanBookBox.removeAllItems();
        for (Book book : service.availableBooks()) {
            loanBookBox.addItem(book);
        }
        if (selectedMember != null) {
            loanMemberBox.setSelectedItem(selectedMember);
        }
        if (selectedBook != null) {
            loanBookBox.setSelectedItem(selectedBook);
        }
    }

    // ==================================================================
    // Reports tab
    // ==================================================================

    private JPanel buildReportsTab() {
        JPanel panel = new JPanel(new BorderLayout(8, 8));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        top.add(new JLabel("Report"));
        reportBox.setPreferredSize(new Dimension(430, 26));
        top.add(reportBox);
        JButton runButton = new JButton("Run");
        runButton.addActionListener(e -> runReport());
        top.add(runButton);

        reportArea.setEditable(false);
        reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 13));
        reportArea.setText("Pick a report and press Run.\n");

        panel.add(top, BorderLayout.NORTH);
        panel.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        return panel;
    }

    private void runReport() {
        int index = reportBox.getSelectedIndex();
        if (index < 0) {
            return;
        }
        String key = new ArrayList<>(reportCatalog.keySet()).get(index);
        try {
            reportArea.setText(reports.run(key));
            reportArea.setCaretPosition(0);
            status("Ran report: " + reportCatalog.get(key));
        } catch (RuntimeException ex) {
            error(ex);
        }
    }

    // ==================================================================
    // Shared helpers
    // ==================================================================

    private void refreshAll() {
        categoryBox.removeAllItems();
        for (Category category : service.listCategories()) {
            categoryBox.addItem(category);
        }
        refreshBooks("");
        refreshMembers("");
        refreshLoans();
        refreshLoanCombos();
        status(bookModel.getRowCount() + " books, " + memberModel.getRowCount() + " members, "
                + loanModel.getRowCount() + " loans");
    }

    private static void setColumnWidths(JTable table, int... widths) {
        for (int i = 0; i < widths.length && i < table.getColumnModel().getColumnCount(); i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }

    private void status(String message) {
        statusBar.setText(message);
    }

    private void error(RuntimeException ex) {
        String message = ex.getMessage() == null ? ex.toString() : ex.getMessage();
        JOptionPane.showMessageDialog(this, message, "Cannot do that", JOptionPane.WARNING_MESSAGE);
        status(message);
    }

    private static int parseInt(JTextField field, String label) {
        try {
            return Integer.parseInt(field.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " must be a whole number.");
        }
    }

    private static double parseDouble(JTextField field, String label) {
        try {
            return Double.parseDouble(field.getText().trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(label + " must be a number.");
        }
    }

    private static DefaultTableModel readOnlyModel(String[] columns) {
        return new DefaultTableModel(columns, 0) {
            private static final long serialVersionUID = 1L;

            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
    }

    /** Shows a book in the borrow combo as "Title (ISBN) - n available". */
    private static class BookRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof Book) {
                Book book = (Book) value;
                setText(book.getTitle() + " (" + book.getIsbn() + ") - " + book.getAvailableCopies() + " available");
            }
            return this;
        }
    }

    /** Shows a member in the borrow combo as "Name <email>". */
    private static class MemberRenderer extends DefaultListCellRenderer {
        private static final long serialVersionUID = 1L;

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                      boolean isSelected, boolean cellHasFocus) {
            super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
            if (value instanceof Member) {
                Member member = (Member) value;
                setText(member.getFullName() + " <" + member.getEmail() + ">");
            }
            return this;
        }
    }

    /** Small helper so the entry point can install a look and feel before showing the window. */
    public static void useSystemLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // the cross-platform look and feel is fine too
        }
    }
}
