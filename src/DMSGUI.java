import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;

/**
 * Provides a graphical interface for the Card Vendor
 * Data Management System (DMS).
 *
 * <p>Uses MySQL to manage, search, import, and calculate
 * Pokemon card inventory values. Provides graphical controls
 * for all inventory management operations and displays
 * results through Swing components.</p>
 *
 * Course: CEN 3024
 * Date: November 17, 2026
 *
 * @author Jacob Kohler
 * @version 1.0
 */
public class DMSGUI extends JFrame {

    /** The manager responsible for MySQL inventory operations. */
    private DatabaseManager databaseManager;

    /** The table displaying inventory records. */
    private JTable cardTable;

    /** The read-only inventory table data model. */
    private DefaultTableModel tableModel;

    /** The sorter associated with the inventory table. */
    private TableRowSorter<DefaultTableModel> sorter;

    /** The label displaying the number of inventory records. */
    private JLabel totalCardsLabel;

    /** The label displaying the total inventory value. */
    private JLabel collectionValueLabel;

    /** The text field used in the inventory search dialog. */
    private JTextField searchField;

    /**
     * Constructs the main inventory window, builds its
     * graphical components, and loads the inventory.
     *
     * <p>Configures the window title, initial dimensions,
     * minimum dimensions, close operation, and screen position.</p>
     *
     * @param databaseManager the database manager used
     *                        for inventory operations
     */
    public DMSGUI(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;

        setTitle("Pokemon Card DMS");
        setSize(1100, 650);
        setMinimumSize(new Dimension(950, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        buildGUI();
        refreshTable();
    }

    /**
     * Starts the application by displaying the database
     * connection dialog on the Swing event dispatch thread.
     *
     * @param args command-line arguments, which are not used
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> connectToDatabase());
    }

    /**
     * Prompts the user for MySQL database connection information
     * and tests the supplied connection.
     *
     * <p>The user must provide the server hostname, port,
     * database name, username, and password.</p>
     *
     * <p>If the connection succeeds, the main inventory window
     * is created and displayed. Invalid connection information
     * and SQL errors are displayed through graphical error
     * dialogs, allowing the user to try again.</p>
     *
     * <p>The user may cancel the connection process without
     * opening the main application window.</p>
     */
    private static void connectToDatabase() {

        JTextField hostField = new JTextField(20);
        JTextField portField = new JTextField(20);
        JTextField databaseField = new JTextField(20);
        JTextField usernameField = new JTextField(20);
        JPasswordField passwordField = new JPasswordField(20);

        JPanel panel = new JPanel(new GridLayout(5, 2, 8, 8));

        panel.add(new JLabel("MySQL Server / Host:"));
        panel.add(hostField);

        panel.add(new JLabel("MySQL Port:"));
        panel.add(portField);

        panel.add(new JLabel("Database Name:"));
        panel.add(databaseField);

        panel.add(new JLabel("Username:"));
        panel.add(usernameField);

        panel.add(new JLabel("Password:"));
        panel.add(passwordField);

        while (true) {

            int result = JOptionPane.showConfirmDialog(
                    null,
                    panel,
                    "MySQL Database Connection",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);

            if (result != JOptionPane.OK_OPTION) {
                return;
            }

            try {
                DatabaseManager manager = new DatabaseManager(
                        hostField.getText(),
                        portField.getText(),
                        databaseField.getText(),
                        usernameField.getText(),
                        new String(passwordField.getPassword()));

                manager.testConnection();

                DMSGUI gui = new DMSGUI(manager);
                gui.setVisible(true);
                return;

            } catch (IllegalArgumentException exception) {
                JOptionPane.showMessageDialog(
                        null,
                        exception.getMessage(),
                        "Invalid Connection Information",
                        JOptionPane.ERROR_MESSAGE);

            } catch (SQLException exception) {
                JOptionPane.showMessageDialog(
                        null,
                        "Unable to connect to the database.\n\n"
                                + exception.getMessage()
                                + "\n\nCheck the server, port, database name, "
                                + "username, password, and database setup.",
                        "Database Connection Failed",
                        JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    /**
     * Builds and configures the main graphical user interface.
     *
     * <p>Creates the Pokemon-themed header, custom Pokeball
     * logo, inventory summary panels, sortable inventory
     * table, and operation buttons.</p>
     *
     * <p>Applies the application's color scheme, fonts,
     * borders, spacing, alternating table row colors,
     * and graphical layout.</p>
     *
     * <p>Registers action listeners for adding, updating,
     * removing, importing, searching, calculating inventory
     * values, clearing searches, and exiting the application.</p>
     */
    private void buildGUI() {

        setLayout(new BorderLayout(10, 10));

        Color darkNavy = new Color(35, 45, 65);
        Color lightBackground = new Color(245, 247, 250);
        Color accentBlue = new Color(55, 115, 190);

        getContentPane().setBackground(lightBackground);

        // Header
        JPanel header = new JPanel(new BorderLayout(15, 10));
        header.setBackground(darkNavy);
        header.setBorder(
                BorderFactory.createEmptyBorder(20, 25, 20, 25));

        // Creates the Pokeball logo.
        JPanel pokeballIcon = new JPanel() {

            /**
             * Draws the custom Pokeball logo using antialiased
             * two-dimensional graphics.
             *
             * <p>The logo consists of red and white sections,
             * a black outline, a horizontal dividing line,
             * and a circular center button.</p>
             *
             * @param graphics the graphics context used
             *                 for painting the component
             */
            @Override
            protected void paintComponent(Graphics graphics) {
                super.paintComponent(graphics);

                Graphics2D g2 = (Graphics2D) graphics.create();
                g2.setRenderingHint(
                        RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                int size = 42;

                g2.setColor(Color.WHITE);
                g2.fillOval(1, 1, size - 2, size - 2);

                g2.setColor(new Color(220, 55, 55));
                g2.fillArc(1, 1, size - 2, size - 2, 0, 180);

                g2.setColor(Color.BLACK);
                g2.setStroke(new BasicStroke(3));
                g2.drawOval(1, 1, size - 2, size - 2);
                g2.drawLine(1, size / 2, size - 1, size / 2);
                g2.fillOval(size / 2 - 8, size / 2 - 8, 16, 16);

                g2.setColor(Color.WHITE);
                g2.fillOval(size / 2 - 5, size / 2 - 5, 10, 10);

                g2.dispose();
            }
        };

        pokeballIcon.setOpaque(false);
        pokeballIcon.setPreferredSize(new Dimension(42, 42));

        JLabel title = new JLabel("POKÉMON CARD DMS");
        title.setFont(new Font("Arial", Font.BOLD, 26));
        title.setForeground(Color.WHITE);

        JPanel branding = new JPanel(
                new FlowLayout(FlowLayout.LEFT, 12, 0));
        branding.setBackground(darkNavy);
        branding.add(pokeballIcon);
        branding.add(title);

        header.add(branding, BorderLayout.WEST);

        // Summary panels
        JPanel summary = new JPanel(
                new FlowLayout(FlowLayout.RIGHT, 12, 0));
        summary.setBackground(darkNavy);

        JPanel cardCountPanel = new JPanel(new BorderLayout());
        cardCountPanel.setBackground(new Color(55, 70, 95));
        cardCountPanel.setBorder(
                BorderFactory.createEmptyBorder(8, 15, 8, 15));

        totalCardsLabel = new JLabel("Total Cards: 0");
        totalCardsLabel.setFont(new Font("Arial", Font.BOLD, 13));
        totalCardsLabel.setForeground(Color.WHITE);

        cardCountPanel.add(totalCardsLabel, BorderLayout.CENTER);

        JPanel valuePanel = new JPanel(new BorderLayout());
        valuePanel.setBackground(new Color(55, 70, 95));
        valuePanel.setBorder(
                BorderFactory.createEmptyBorder(8, 15, 8, 15));

        collectionValueLabel = new JLabel("Collection Value: $0.00");
        collectionValueLabel.setFont(new Font("Arial", Font.BOLD, 13));
        collectionValueLabel.setForeground(Color.WHITE);

        valuePanel.add(collectionValueLabel, BorderLayout.CENTER);

        summary.add(cardCountPanel);
        summary.add(valuePanel);

        header.add(summary, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // Inventory table
        String[] columns = {
                "Card ID", "Card Name", "Set Name",
                "Card Number", "Rarity", "Quality",
                "Card Value", "Quantity", "Total Value"
        };

        tableModel = new DefaultTableModel(columns, 0) {

            /**
             * Determines whether an inventory table cell
             * can be edited directly by the user.
             *
             * <p>All inventory table cells are read-only.
             * Inventory changes must be performed through
             * the designated operation buttons.</p>
             *
             * @param row the model row index
             * @param column the model column index
             * @return false because all cells are read-only
             */
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        cardTable = new JTable(tableModel);
        cardTable.setRowHeight(34);
        cardTable.setFont(new Font("Arial", Font.PLAIN, 13));
        cardTable.setForeground(new Color(45, 50, 60));
        cardTable.setBackground(Color.WHITE);
        cardTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);
        cardTable.setSelectionBackground(new Color(205, 225, 245));
        cardTable.setSelectionForeground(Color.BLACK);
        cardTable.setShowGrid(true);
        cardTable.setGridColor(new Color(225, 230, 237));
        cardTable.setIntercellSpacing(new Dimension(1, 1));
        cardTable.setFillsViewportHeight(true);

        // Alternating inventory row colors
        cardTable.setDefaultRenderer(Object.class,
                new DefaultTableCellRenderer() {

                    /**
                     * Configures the visual appearance of
                     * individual inventory table cells.
                     *
                     * <p>Alternates the background colors of
                     * unselected rows and applies a highlighted
                     * background to selected rows.</p>
                     *
                     * @param table the table being rendered
                     * @param value the value displayed in the cell
                     * @param isSelected whether the cell is selected
                     * @param hasFocus whether the cell has focus
                     * @param row the displayed row index
                     * @param column the displayed column index
                     * @return the configured rendering component
                     */
                    @Override
                    public Component getTableCellRendererComponent(
                            JTable table, Object value, boolean isSelected,
                            boolean hasFocus, int row, int column) {

                        Component component =
                                super.getTableCellRendererComponent(
                                        table, value, isSelected,
                                        hasFocus, row, column);

                        if (isSelected) {
                            component.setBackground(
                                    new Color(205, 225, 245));
                        } else if (row % 2 == 0) {
                            component.setBackground(Color.WHITE);
                        } else {
                            component.setBackground(
                                    new Color(242, 246, 250));
                        }

                        return component;
                    }
                });

        // Table header
        cardTable.getTableHeader().setFont(
                new Font("Arial", Font.BOLD, 13));
        cardTable.getTableHeader().setBackground(darkNavy);
        cardTable.getTableHeader().setForeground(Color.WHITE);
        cardTable.getTableHeader().setPreferredSize(
                new Dimension(0, 38));
        cardTable.getTableHeader().setReorderingAllowed(false);

        sorter = new TableRowSorter<>(tableModel);
        cardTable.setRowSorter(sorter);

        JScrollPane scrollPane = new JScrollPane(cardTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder());

        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setBackground(Color.WHITE);
        tablePanel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(10, 15, 5, 15),
                BorderFactory.createTitledBorder("Card Inventory")
        ));

        tablePanel.add(scrollPane, BorderLayout.CENTER);
        add(tablePanel, BorderLayout.CENTER);

        // Controls
        JPanel controls = new JPanel(
                new GridLayout(2, 4, 12, 12));

        controls.setBackground(lightBackground);
        controls.setBorder(
                BorderFactory.createEmptyBorder(10, 15, 18, 15));

        addButton(controls, "Add Card", e -> addCard());
        addButton(controls, "Update Card", e -> updateCard());
        addButton(controls, "Remove Card", e -> removeCard());
        addButton(controls, "Import Cards", e -> importCards());

        addButton(controls, "Calculate Value",
                e -> calculateCollectionValue());

        addButton(controls, "Exit", e -> {
            int confirm = JOptionPane.showConfirmDialog(
                    this,
                    "Are you sure you want to exit?",
                    "Exit DMS",
                    JOptionPane.YES_NO_OPTION);

            if (confirm == JOptionPane.YES_OPTION) {
                dispose();
            }
        });

        addButton(controls, "Clear Search", e -> clearSearch());

        // Search Inventory button
        JButton searchButton = new JButton("Search Inventory");
        searchButton.setFont(new Font("Arial", Font.BOLD, 14));
        searchButton.setForeground(Color.WHITE);
        searchButton.setBackground(accentBlue);
        searchButton.setFocusPainted(false);
        searchButton.setOpaque(true);
        searchButton.setCursor(new Cursor(Cursor.HAND_CURSOR));
        searchButton.setBorder(
                BorderFactory.createEmptyBorder(12, 15, 12, 15));

        searchButton.addActionListener(e -> {
            searchField = new JTextField(20);

            JPanel searchPanel = new JPanel(new BorderLayout(8, 8));
            searchPanel.add(
                    new JLabel("Enter card name, set, ID, or rarity:"),
                    BorderLayout.NORTH);
            searchPanel.add(searchField, BorderLayout.CENTER);

            int result = JOptionPane.showConfirmDialog(
                    this,
                    searchPanel,
                    "Search Inventory",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE);

            if (result == JOptionPane.OK_OPTION) {
                searchCards();
            }
        });

        controls.add(searchButton);
        add(controls, BorderLayout.SOUTH);
    }

    /**
     * Creates a styled operation button and adds it to
     * the supplied graphical panel.
     *
     * <p>Configures the button's font, text color, background
     * color, border, cursor, and action listener. The background
     * color is determined by the operation's name.</p>
     *
     * @param panel the panel receiving the button
     * @param name the button label and color selection key
     * @param action the action listener invoked when
     *               the button is clicked
     */
    private void addButton(JPanel panel, String name,
                           java.awt.event.ActionListener action) {

        JButton button = new JButton(name);

        button.setFont(new Font("Arial", Font.BOLD, 14));
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setBorder(
                BorderFactory.createEmptyBorder(12, 15, 12, 15));
        button.setCursor(new Cursor(Cursor.HAND_CURSOR));
        button.setOpaque(true);

        switch (name) {
            case "Add Card":
                button.setBackground(new Color(45, 145, 95));
                break;
            case "Update Card":
                button.setBackground(new Color(55, 115, 190));
                break;
            case "Remove Card":
                button.setBackground(new Color(195, 65, 65));
                break;
            case "Import Cards":
                button.setBackground(new Color(125, 85, 170));
                break;
            case "Calculate Value":
                button.setBackground(new Color(190, 140, 45));
                break;
            case "Clear Search":
                button.setBackground(new Color(105, 115, 130));
                break;
            case "Exit":
                button.setBackground(new Color(145, 45, 45));
                break;
            default:
                button.setBackground(new Color(80, 100, 125));
                break;
        }

        button.addActionListener(action);
        panel.add(button);
    }

    /**
     * Reloads the current Pokemon card inventory from MySQL
     * and updates the graphical inventory display.
     *
     * <p>Refreshes the inventory table, the total number
     * of distinct inventory records, and the combined
     * monetary value of the entire collection.</p>
     *
     * <p>If a database query fails, an error dialog
     * is displayed to the user.</p>
     *
     * @see #displayCards(ArrayList)
     * @see #showDatabaseError(SQLException)
     */
    private void refreshTable() {

        try {
            displayCards(databaseManager.loadCards());

            totalCardsLabel.setText(
                    "Total Cards: " + databaseManager.loadCards().size());

            collectionValueLabel.setText(
                    String.format("Collection Value: $%.2f",
                            databaseManager.calculateCollectionValue()));

        } catch (SQLException exception) {
            showDatabaseError(exception);
        }
    }

    /**
     * Displays the supplied Pokemon card records in the
     * graphical inventory table.
     *
     * <p>Removes all existing table rows before inserting
     * the supplied inventory records.</p>
     *
     * <p>Displays the card ID, name, set name, card number,
     * rarity, quality, individual value, quantity, and
     * combined monetary value of each record.</p>
     *
     * <p>The total value of each record is calculated by
     * multiplying its individual card value by its quantity.
     * Monetary values are formatted to two decimal places.</p>
     *
     * @param cards the collection of Pokemon card records
     *              to display in the inventory table
     */
    private void displayCards(ArrayList<PokemonCard> cards) {

        tableModel.setRowCount(0);

        for (PokemonCard card : cards) {
            double total = card.getCardValue() * card.getQuantity();

            tableModel.addRow(new Object[]{
                    card.getCardID(),
                    card.getCardName(),
                    card.getSetName(),
                    card.getCardNumber(),
                    card.getRarity(),
                    card.getQuality(),
                    String.format("$%.2f", card.getCardValue()),
                    card.getQuantity(),
                    String.format("$%.2f", total)
            });
        }
    }

    /**
     * Prompts the user to enter the information required
     * to add a Pokemon card to the inventory.
     *
     * <p>Provides text fields for the card name, set name,
     * card number, individual value, and quantity. Provides
     * predefined dropdown selections for rarity and quality.</p>
     *
     * <p>The supplied information is passed to the database
     * manager for validation and permanent storage in MySQL.
     * Matching inventory records may have their quantities
     * combined instead of creating a separate record.</p>
     *
     * <p>After a successful operation, the inventory table
     * is refreshed and a confirmation message containing
     * the card ID is displayed.</p>
     *
     * <p>Invalid input and database errors are displayed
     * through graphical error dialogs. The user may cancel
     * the operation without modifying the inventory.</p>
     *
     * @see #refreshTable()
     * @see #showError(String)
     * @see #showDatabaseError(SQLException)
     */
    private void addCard() {

        JTextField nameField = new JTextField();
        JTextField setField = new JTextField();
        JTextField numberField = new JTextField();
        JTextField valueField = new JTextField();
        JTextField quantityField = new JTextField();

        String[] rarities = {
                "Common", "Uncommon", "Rare", "Holo Rare",
                "Double Rare", "Ultra Rare", "Illustration Rare",
                "Special Illustration Rare", "Hyper Rare",
                "ACE SPEC Rare", "Amazing Rare", "Radiant Rare",
                "Shiny Rare", "Shiny Ultra Rare", "Black White Rare",
                "Mega Attack Rare", "Mega Hyper Rare", "Promo"
        };

        String[] qualities = {
                "Near Mint (NM)", "Lightly Played (LP)",
                "Moderately Played (MP)", "Heavily Played (HP)",
                "Damaged (DMG)"
        };

        JComboBox<String> rarityBox = new JComboBox<>(rarities);
        JComboBox<String> qualityBox = new JComboBox<>(qualities);

        JPanel panel = new JPanel(new GridLayout(7, 2, 8, 8));

        panel.add(new JLabel("Card Name:"));
        panel.add(nameField);
        panel.add(new JLabel("Set Name:"));
        panel.add(setField);
        panel.add(new JLabel("Card Number:"));
        panel.add(numberField);
        panel.add(new JLabel("Rarity:"));
        panel.add(rarityBox);
        panel.add(new JLabel("Quality:"));
        panel.add(qualityBox);
        panel.add(new JLabel("Value per Card:"));
        panel.add(valueField);
        panel.add(new JLabel("Quantity:"));
        panel.add(quantityField);

        int result = JOptionPane.showConfirmDialog(
                this, panel, "Add Card",
                JOptionPane.OK_CANCEL_OPTION);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            PokemonCard card = databaseManager.addCard(
                    nameField.getText().trim(),
                    setField.getText().trim(),
                    numberField.getText().trim(),
                    (String) rarityBox.getSelectedItem(),
                    (String) qualityBox.getSelectedItem(),
                    Double.parseDouble(valueField.getText().trim()),
                    Integer.parseInt(quantityField.getText().trim()));

            refreshTable();

            JOptionPane.showMessageDialog(this,
                    "Card saved successfully!\nCard ID: "
                            + card.getCardID());

        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            showDatabaseError(exception);
        }
    }

    /**
     * Allows the user to update the selected Pokemon card's
     * quality, individual monetary value, or quantity.
     *
     * <p>Provides the following update options:</p>
     *
     * <ul>
     *     <li>Update Quality</li>
     *     <li>Update Value</li>
     *     <li>Update Quantity</li>
     *     <li>Update All</li>
     *     <li>Cancel</li>
     * </ul>
     *
     * <p>Only the fields associated with the selected
     * update option are enabled. Existing values are
     * preserved for fields that are not being updated.</p>
     *
     * <p>If the updated quantity is zero, the user is
     * prompted to confirm removal of the entire inventory
     * record.</p>
     *
     * <p>Otherwise, an updated PokemonCard object is
     * constructed and passed to the database manager
     * for permanent storage.</p>
     *
     * <p>The inventory is refreshed after the database
     * operation. Validation and database errors are
     * displayed through graphical error dialogs.</p>
     *
     * @see #getSelectedCard()
     * @see #refreshTable()
     * @see #showError(String)
     * @see #showDatabaseError(SQLException)
     */
    private void updateCard() {

        PokemonCard card = getSelectedCard();

        if (card == null) {
            return;
        }

        String[] options = {
                "Update Quality", "Update Value",
                "Update Quantity", "Update All", "Cancel"
        };

        String choice = (String) JOptionPane.showInputDialog(
                this,
                "Select an update option:",
                "Update Card",
                JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);

        if (choice == null || choice.equals("Cancel")) {
            return;
        }

        String[] qualities = {
                "Near Mint (NM)", "Lightly Played (LP)",
                "Moderately Played (MP)", "Heavily Played (HP)",
                "Damaged (DMG)"
        };

        JComboBox<String> qualityBox = new JComboBox<>(qualities);
        qualityBox.setSelectedItem(card.getQuality());

        JTextField valueField =
                new JTextField(String.valueOf(card.getCardValue()));

        JTextField quantityField =
                new JTextField(String.valueOf(card.getQuantity()));

        boolean changeQuality = choice.equals("Update Quality")
                || choice.equals("Update All");

        boolean changeValue = choice.equals("Update Value")
                || choice.equals("Update All");

        boolean changeQuantity = choice.equals("Update Quantity")
                || choice.equals("Update All");

        qualityBox.setEnabled(changeQuality);
        valueField.setEnabled(changeValue);
        quantityField.setEnabled(changeQuantity);

        JPanel panel = new JPanel(new GridLayout(3, 2, 8, 8));

        panel.add(new JLabel("Quality:"));
        panel.add(qualityBox);
        panel.add(new JLabel("Value:"));
        panel.add(valueField);
        panel.add(new JLabel("Quantity:"));
        panel.add(quantityField);

        int result = JOptionPane.showConfirmDialog(
                this, panel, "Edit Card",
                JOptionPane.OK_CANCEL_OPTION);

        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        try {
            String quality = card.getQuality();
            double value = card.getCardValue();
            int quantity = card.getQuantity();

            if (changeQuality) {
                quality = (String) qualityBox.getSelectedItem();
            }

            if (changeValue) {
                value = Double.parseDouble(valueField.getText().trim());
            }

            if (changeQuantity) {
                quantity = Integer.parseInt(
                        quantityField.getText().trim());
            }

            if (quantity == 0) {
                int confirm = JOptionPane.showConfirmDialog(
                        this,
                        "A quantity of zero will delete this card. Continue?",
                        "Confirm Removal",
                        JOptionPane.YES_NO_OPTION);

                if (confirm != JOptionPane.YES_OPTION) {
                    return;
                }

                databaseManager.removeCard(
                        card.getCardID(), card.getQuantity());

                JOptionPane.showMessageDialog(this,
                        "Card removed from inventory.");

            } else {
                PokemonCard updated = new PokemonCard(
                        card.getCardID(),
                        card.getCardName(),
                        card.getSetName(),
                        card.getCardNumber(),
                        card.getRarity(),
                        quality,
                        value,
                        quantity);

                if (databaseManager.updateCard(updated)) {
                    JOptionPane.showMessageDialog(this,
                            "Card updated successfully.");
                } else {
                    showError("Unable to update card.");
                }
            }

            refreshTable();

        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (SQLException exception) {
            showDatabaseError(exception);
        }
    }

    /**
     * Removes a specified quantity of the selected Pokemon
     * card from the inventory.
     *
     * <p>The user is prompted to enter a whole number
     * between one and the card's current inventory quantity.</p>
     *
     * <p>Invalid numerical input and quantities outside
     * the permitted range produce an error message followed
     * by another opportunity to enter a valid quantity.</p>
     *
     * <p>After a valid quantity is entered, the user must
     * confirm the removal operation. The database manager
     * then updates the quantity or removes the entire
     * inventory record when appropriate.</p>
     *
     * <p>The inventory table is refreshed after the
     * database operation. The user may cancel the
     * removal process without modifying the inventory.</p>
     *
     * @see #getSelectedCard()
     * @see #refreshTable()
     * @see #showError(String)
     * @see #showDatabaseError(SQLException)
     */
    private void removeCard() {

        PokemonCard card = getSelectedCard();

        if (card == null) {
            return;
        }

        int quantity;

        while (true) {
            String input = JOptionPane.showInputDialog(
                    this,
                    "Enter quantity to remove (1-"
                            + card.getQuantity() + "):",
                    "Remove Card",
                    JOptionPane.QUESTION_MESSAGE);

            if (input == null) {
                return;
            }

            try {
                quantity = Integer.parseInt(input.trim());

            } catch (NumberFormatException exception) {
                showError("Please enter a whole number between 1 and "
                        + card.getQuantity() + ".");
                continue;
            }

            if (quantity < 1 || quantity > card.getQuantity()) {
                showError("Quantity must be between 1 and "
                        + card.getQuantity() + ". Please try again.");
                continue;
            }

            break;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Remove " + quantity + " copies of "
                        + card.getCardName() + "?",
                "Confirm Removal",
                JOptionPane.YES_NO_OPTION);

        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            if (databaseManager.removeCard(card.getCardID(), quantity)) {
                JOptionPane.showMessageDialog(this,
                        "Inventory updated successfully.");
            } else {
                showError("Unable to remove card.");
            }

            refreshTable();

        } catch (SQLException exception) {
            showDatabaseError(exception);
        }
    }

    /**
     * Retrieves the Pokemon card associated with the
     * currently selected inventory table row.
     *
     * <p>Converts the displayed row index to the underlying
     * table model index to ensure that the correct record
     * is retrieved when the inventory table is sorted.</p>
     *
     * <p>The card ID is obtained from the table model
     * and used to retrieve the current inventory record
     * directly from MySQL.</p>
     *
     * <p>If no row is selected, the card cannot be found,
     * or a database operation fails, an appropriate
     * error message is displayed.</p>
     *
     * @return the selected PokemonCard object, or
     *         {@code null} if no card is selected,
     *         found, or successfully retrieved
     * @see #showError(String)
     * @see #showDatabaseError(SQLException)
     */
    private PokemonCard getSelectedCard() {

        int selectedRow = cardTable.getSelectedRow();

        if (selectedRow == -1) {
            showError("Please select a card from the inventory.");
            return null;
        }

        int modelRow = cardTable.convertRowIndexToModel(selectedRow);
        String cardID = (String) tableModel.getValueAt(modelRow, 0);

        try {
            PokemonCard card = databaseManager.findCard(cardID);

            if (card == null) {
                showError("Card could not be found.");
            }

            return card;

        } catch (SQLException exception) {
            showDatabaseError(exception);
            return null;
        }
    }

    /**
     * Searches the MySQL inventory using the text supplied
     * through the graphical search dialog.
     *
     * <p>The search supports matching card IDs, card names,
     * set names, and rarity classifications.</p>
     *
     * <p>Matching inventory records are displayed in the
     * inventory table. If the search text is empty,
     * the complete inventory is reloaded.</p>
     *
     * <p>Database errors are displayed through a
     * graphical error dialog.</p>
     *
     * @see #displayCards(ArrayList)
     * @see #refreshTable()
     * @see #showDatabaseError(SQLException)
     */
    private void searchCards() {

        String search = searchField.getText().trim();

        try {
            if (search.isEmpty()) {
                refreshTable();
            } else {
                displayCards(databaseManager.searchCards(search));
            }

        } catch (SQLException exception) {
            showDatabaseError(exception);
        }
    }

    /**
     * Clears the current inventory search and restores
     * the complete inventory display.
     *
     * <p>Clears the search text field if it has been
     * initialized, removes any active table row filter,
     * and reloads the inventory from MySQL.</p>
     *
     * @see #refreshTable()
     */
    private void clearSearch() {

        if (searchField != null) {
            searchField.setText("");
        }

        sorter.setRowFilter(null);
        refreshTable();
    }

    /**
     * Prompts the user to select a text file containing
     * Pokemon card inventory records and imports its
     * valid records into MySQL.
     *
     * <p>The file is selected through a graphical
     * file chooser.</p>
     *
     * <p>Each line is expected to contain the following
     * seven dash-separated fields:</p>
     *
     * <pre>
     * cardName-setName-cardNumber-rarity-quality-value-quantity
     * </pre>
     *
     * <p>Records containing eight fields are also supported,
     * with the first field ignored. Blank lines are skipped.</p>
     *
     * <p>Each valid record is processed by the database
     * manager. Invalid records are counted and skipped
     * without terminating the import process.</p>
     *
     * <p>After the import is completed, the inventory
     * table is refreshed and the number of successfully
     * imported and skipped records is displayed.</p>
     *
     * <p>If a file or database error occurs, an appropriate
     * error dialog is displayed and the import stops.
     * Records successfully saved before the error may
     * remain in the database.</p>
     *
     * <p>The user may cancel the file selection without
     * modifying the inventory.</p>
     *
     * @see #refreshTable()
     * @see #showError(String)
     * @see #showDatabaseError(SQLException)
     */
    private void importCards() {

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Select Card Data File");

        int result = chooser.showOpenDialog(this);

        if (result != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();

        int importedCount = 0;
        int skippedCount = 0;

        try (BufferedReader reader =
                     new BufferedReader(new FileReader(file))) {

            String line;

            while ((line = reader.readLine()) != null) {

                if (line.trim().isEmpty()) {
                    continue;
                }

                String[] data = line.split("-", -1);
                int start = data.length == 8 ? 1 : 0;

                if (data.length - start != 7) {
                    skippedCount++;
                    continue;
                }

                try {
                    databaseManager.addCard(
                            data[start].trim(),
                            data[start + 1].trim(),
                            data[start + 2].trim(),
                            data[start + 3].trim(),
                            data[start + 4].trim(),
                            Double.parseDouble(data[start + 5].trim()),
                            Integer.parseInt(data[start + 6].trim()));

                    importedCount++;

                } catch (IllegalArgumentException exception) {
                    skippedCount++;
                }
            }

            refreshTable();

            JOptionPane.showMessageDialog(this,
                    "Import completed.\nImported records: "
                            + importedCount
                            + "\nSkipped records: " + skippedCount);

        } catch (IOException exception) {
            showError("Unable to read the selected file: "
                    + exception.getMessage());
        } catch (SQLException exception) {
            showDatabaseError(exception);
        }
    }

    /**
     * Provides the custom collection value calculation
     * feature through the graphical user interface.
     *
     * <p>The user may select one of the following
     * calculation options:</p>
     *
     * <ul>
     *     <li>Entire Collection</li>
     *     <li>By Set</li>
     *     <li>By Card Name</li>
     *     <li>By Rarity</li>
     * </ul>
     *
     * <p>Depending on the selected option, the user
     * may be prompted to enter a set name, enter a
     * card name, or select a rarity classification.</p>
     *
     * <p>The database manager calculates the combined
     * monetary value of the matching inventory records
     * by accounting for each card's individual value
     * and quantity.</p>
     *
     * <p>The calculated monetary value is displayed
     * through a graphical message dialog and formatted
     * to two decimal places.</p>
     *
     * <p>The user may cancel the calculation at any
     * input dialog. Database errors are displayed
     * through a graphical error dialog.</p>
     *
     * @see #showDatabaseError(SQLException)
     */
    private void calculateCollectionValue() {

        String[] options = {
                "Entire Collection",
                "By Set",
                "By Card Name",
                "By Rarity"
        };

        String choice = (String) JOptionPane.showInputDialog(
                this,
                "What would you like to calculate collection value of?:",
                "Collection Value",
                JOptionPane.QUESTION_MESSAGE,
                null, options, options[0]);

        if (choice == null) {
            return;
        }

        try {
            double total;

            if (choice.equals("Entire Collection")) {
                total = databaseManager.calculateCollectionValue();

            } else if (choice.equals("By Set")) {
                String set = JOptionPane.showInputDialog(
                        this, "Enter set name:");

                if (set == null) {
                    return;
                }

                total = databaseManager.calculateValueBySet(set.trim());

            } else if (choice.equals("By Card Name")) {
                String name = JOptionPane.showInputDialog(
                        this, "Enter card name:");

                if (name == null) {
                    return;
                }

                total = databaseManager.calculateValueByName(
                        name.trim());

            } else {
                String[] rarities = {
                        "Common", "Uncommon", "Rare", "Holo Rare",
                        "Double Rare", "Ultra Rare", "Illustration Rare",
                        "Special Illustration Rare", "Hyper Rare",
                        "ACE SPEC Rare", "Amazing Rare", "Radiant Rare",
                        "Shiny Rare", "Shiny Ultra Rare", "Black White Rare",
                        "Mega Attack Rare", "Mega Hyper Rare", "Promo"
                };

                String rarity = (String) JOptionPane.showInputDialog(
                        this,
                        "Select rarity:",
                        "Calculate by Rarity",
                        JOptionPane.QUESTION_MESSAGE,
                        null, rarities, rarities[0]);

                if (rarity == null) {
                    return;
                }

                total = databaseManager.calculateValueByRarity(rarity);
            }

            JOptionPane.showMessageDialog(this,
                    String.format("Collection Value: $%.2f", total));

        } catch (SQLException exception) {
            showDatabaseError(exception);
        }
    }

    /**
     * Displays a graphical error dialog containing the
     * supplied input validation or operation error message.
     *
     * <p>The dialog is associated with the main application
     * window and uses the standard Swing error message icon.</p>
     *
     * @param message the error message to display to the user
     */
    private void showError(String message) {
        JOptionPane.showMessageDialog(
                this,
                message,
                "Invalid Input",
                JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Displays a graphical error dialog when a MySQL
     * database operation cannot be completed.
     *
     * <p>Includes the message supplied by the SQL exception
     * to provide additional information about the cause
     * of the database operation failure.</p>
     *
     * <p>The error is displayed within the graphical
     * user interface rather than through the console.</p>
     *
     * @param exception the SQLException containing
     *                  information about the database failure
     */
    private void showDatabaseError(SQLException exception) {
        JOptionPane.showMessageDialog(
                this,
                "A database operation could not be completed.\n"
                        + exception.getMessage(),
                "Database Error",
                JOptionPane.ERROR_MESSAGE);
    }
}