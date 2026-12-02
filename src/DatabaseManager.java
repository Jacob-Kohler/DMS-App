import java.sql.*;
import java.util.ArrayList;

/**
 * Manages MySQL connections and persistent inventory operations for the
 * Pokemon Card Data Management System (DMS).
 *
 * Course: CEN 3024
 * Date: November 17, 2026
 *
 * @author Jacob Kohler
 * @version 1.0
 */
public class DatabaseManager {

    /** The JDBC connection URL. */
    private String url;

    /** The MySQL account username. */
    private String username;

    /** The MySQL account password. */
    private String password;

    /**
     * Initializes default local MySQL connection settings
     * without opening a connection.
     */
    public DatabaseManager() {
        this(
                "localhost",
                "3306",
                "pokemon_dms",
                "root",
                "YOUR_MYSQL_PASSWORD"
        );
    }

    /**
     * Validates connection settings and constructs the JDBC URL
     * without connecting.
     *
     * @param host the MySQL server hostname or address
     * @param port the server port from 1 through 65535
     * @param databaseName the schema name containing letters,
     *                     digits, or underscores
     * @param username the MySQL account username
     * @param password the account password, which may be empty
     *                 but not null
     * @throws IllegalArgumentException if the supplied settings
     *         are invalid
     */
    public DatabaseManager(String host, String port,
                           String databaseName, String username,
                           String password) {

        if (host == null || host.trim().isEmpty()
                || port == null || port.trim().isEmpty()
                || databaseName == null || databaseName.trim().isEmpty()
                || username == null || username.trim().isEmpty()
                || password == null) {
            throw new IllegalArgumentException(
                    "Enter the required database connection information.");
        }

        if (!port.trim().matches("\\d{1,5}")) {
            throw new IllegalArgumentException(
                    "Enter a valid port number between 1 and 65535.");
        }

        int portNumber;

        try {
            portNumber = Integer.parseInt(port.trim());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException("Invalid port number.");
        }

        if (portNumber < 1 || portNumber > 65535) {
            throw new IllegalArgumentException(
                    "Enter a valid port number between 1 and 65535.");
        }

        if (!databaseName.trim().matches("[A-Za-z0-9_]+")) {
            throw new IllegalArgumentException(
                    "The database name can only contain letters, numbers, and underscores.");
        }

        this.url = "jdbc:mysql://" + host.trim() + ":"
                + portNumber + "/" + databaseName.trim();

        this.username = username.trim();
        this.password = password;
    }

    /**
     * Loads MySQL Connector/J and opens a JDBC connection.
     * The caller is responsible for closing the connection.
     *
     * @return an active database connection
     * @throws SQLException if the driver is missing or
     *         the connection fails
     */
    public Connection getConnection() throws SQLException {

        try {
            Class.forName("com.mysql.cj.jdbc.Driver");

        } catch (ClassNotFoundException exception) {
            throw new SQLException(
                    "MySQL Connector/J driver could not be found.",
                    exception
            );
        }

        return DriverManager.getConnection(url, username, password);
    }

    /**
     * Tests database and inventory table accessibility
     * using a count query.
     *
     * @return true if the count query returns a row,
     *         even for an empty table
     * @throws SQLException if the connection or query fails
     */
    public boolean testConnection() throws SQLException {

        String sql = "SELECT COUNT(*) FROM pokemon_cards";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            return results.next();
        }
    }

    /**
     * Loads all inventory records from the MySQL database,
     * ordered by card ID.
     *
     * @return an ArrayList of stored PokemonCard objects,
     *         which may be empty
     * @throws SQLException if a database operation fails
     * @throws IllegalArgumentException if stored card
     *         information is invalid
     */
    public ArrayList<PokemonCard> loadCards() throws SQLException {

        ArrayList<PokemonCard> cards = new ArrayList<>();

        String sql = "SELECT * FROM pokemon_cards ORDER BY cardID";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            while (results.next()) {
                cards.add(createCard(results));
            }
        }

        return cards;
    }

    /**
     * Retrieves a Pokemon card using its unique database ID.
     *
     * @param cardID the identifier to search for
     * @return the matching card, or {@code null} for a blank,
     *         null, or missing ID
     * @throws SQLException if a database operation fails
     * @throws IllegalArgumentException if the stored card
     *         information is invalid
     */
    public PokemonCard findCard(String cardID) throws SQLException {

        if (cardID == null || cardID.trim().isEmpty()) {
            return null;
        }

        String sql = "SELECT * FROM pokemon_cards WHERE cardID = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, cardID.trim());

            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return createCard(results);
                }
            }
        }

        return null;
    }

    /**
     * Searches card IDs, card names, set names, and rarities
     * using SQL LIKE patterns.
     *
     * <p>The supplied search text is surrounded by wildcard
     * characters to support partial matches. If the search
     * text is null or empty, all inventory records are returned.</p>
     *
     * @param search the search text entered by the user
     * @return an ArrayList of matching cards ordered by card ID
     * @throws SQLException if a database operation fails
     * @throws IllegalArgumentException if stored card
     *         information is invalid
     * @see #loadCards()
     */
    public ArrayList<PokemonCard> searchCards(String search)
            throws SQLException {

        if (search == null || search.trim().isEmpty()) {
            return loadCards();
        }

        ArrayList<PokemonCard> cards = new ArrayList<>();

        String sql = "SELECT * FROM pokemon_cards WHERE "
                + "cardID LIKE ? OR cardName LIKE ? "
                + "OR setName LIKE ? OR rarity LIKE ? "
                + "ORDER BY cardID";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            String value = "%" + search.trim() + "%";

            statement.setString(1, value);
            statement.setString(2, value);
            statement.setString(3, value);
            statement.setString(4, value);

            try (ResultSet results = statement.executeQuery()) {
                while (results.next()) {
                    cards.add(createCard(results));
                }
            }
        }

        return cards;
    }

    /**
     * Validates card information and inserts a new inventory
     * record or increases the quantity of a matching record.
     *
     * <p>A matching record must have the same card name, set
     * name, card number, rarity, quality, and individual
     * monetary value.</p>
     *
     * <p>The database operation is performed within a
     * transaction. Matching records are locked using
     * SQL FOR UPDATE while their quantities are modified.</p>
     *
     * <p>If an SQL or runtime exception occurs, a rollback
     * is attempted and the original exception is propagated.</p>
     *
     * @param cardName the name of the Pokemon card
     * @param setName the name of the set containing the card
     * @param cardNumber the identifying number within the set
     * @param rarity the rarity classification of the card
     * @param quality the physical condition of the card
     * @param cardValue the monetary value of one card
     * @param quantity the number of copies being added
     * @return the inserted or updated PokemonCard object
     * @throws SQLException if a database operation fails
     * @throws IllegalArgumentException if card information
     *         is invalid or the combined quantity exceeds
     *         the supported integer range
     */
    public PokemonCard addCard(String cardName, String setName,
                               String cardNumber, String rarity,
                               String quality, double cardValue,
                               int quantity) throws SQLException {

        PokemonCard validatedCard = new PokemonCard(
                "TEMP", cardName, setName, cardNumber,
                rarity, quality, cardValue, quantity);

        String findSql = "SELECT * FROM pokemon_cards WHERE "
                + "cardName = ? AND setName = ? AND cardNumber = ? "
                + "AND rarity = ? AND quality = ? AND cardValue = ? "
                + "FOR UPDATE";

        try (Connection connection = getConnection()) {

            connection.setAutoCommit(false);

            try {
                String existingID = null;
                int existingQuantity = 0;

                try (PreparedStatement statement =
                             connection.prepareStatement(findSql)) {

                    statement.setString(1, validatedCard.getCardName());
                    statement.setString(2, validatedCard.getSetName());
                    statement.setString(3, validatedCard.getCardNumber());
                    statement.setString(4, validatedCard.getRarity());
                    statement.setString(5, validatedCard.getQuality());
                    statement.setBigDecimal(6,
                            java.math.BigDecimal.valueOf(
                                    validatedCard.getCardValue()));

                    try (ResultSet results = statement.executeQuery()) {

                        if (results.next()) {
                            existingID = results.getString("cardID");
                            existingQuantity = results.getInt("quantity");
                        }
                    }
                }

                if (existingID != null) {

                    long combinedQuantity =
                            (long) existingQuantity + quantity;

                    if (combinedQuantity > Integer.MAX_VALUE) {
                        throw new IllegalArgumentException(
                                "Combined quantity exceeds Java's supported integer range.");
                    }

                    int newQuantity = (int) combinedQuantity;

                    updateQuantity(connection, existingID, newQuantity);
                    connection.commit();

                    return new PokemonCard(
                            existingID,
                            validatedCard.getCardName(),
                            validatedCard.getSetName(),
                            validatedCard.getCardNumber(),
                            validatedCard.getRarity(),
                            validatedCard.getQuality(),
                            validatedCard.getCardValue(),
                            newQuantity);
                }

                String cardID = generateCardID(connection);

                PokemonCard newCard = new PokemonCard(
                        cardID,
                        validatedCard.getCardName(),
                        validatedCard.getSetName(),
                        validatedCard.getCardNumber(),
                        validatedCard.getRarity(),
                        validatedCard.getQuality(),
                        validatedCard.getCardValue(),
                        validatedCard.getQuantity());

                insertCard(connection, newCard);
                connection.commit();

                return newCard;

            } catch (SQLException exception) {
                rollback(connection, exception);
                throw exception;

            } catch (RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    /**
     * Inserts a Pokemon card into the database using a
     * newly opened database connection.
     *
     * <p>The connection is automatically closed when the
     * operation is complete.</p>
     *
     * @param card the PokemonCard object to insert
     * @throws IllegalArgumentException if the supplied card
     *         is null
     * @throws SQLException if the insertion or connection fails
     * @see #insertCard(Connection, PokemonCard)
     */
    public void insertCard(PokemonCard card) throws SQLException {

        if (card == null) {
            throw new IllegalArgumentException("Card cannot be null.");
        }

        try (Connection connection = getConnection()) {
            insertCard(connection, card);
        }
    }

    /**
     * Validates a Pokemon card and updates its quality,
     * individual monetary value, and quantity in the database.
     *
     * <p>The card ID is used to identify the inventory record
     * being updated. The card name, set name, card number,
     * and rarity remain unchanged.</p>
     *
     * @param card the PokemonCard object containing the
     *             updated information
     * @return true if a database row is affected, or false
     *         if the card is null or no row is affected
     * @throws IllegalArgumentException if the card
     *         information is invalid
     * @throws SQLException if a database operation fails
     */
    public boolean updateCard(PokemonCard card) throws SQLException {

        if (card == null) {
            return false;
        }

        new PokemonCard(
                card.getCardID(),
                card.getCardName(),
                card.getSetName(),
                card.getCardNumber(),
                card.getRarity(),
                card.getQuality(),
                card.getCardValue(),
                card.getQuantity());

        String sql = "UPDATE pokemon_cards SET "
                + "quality = ?, cardValue = ?, quantity = ? "
                + "WHERE cardID = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, card.getQuality());
            statement.setBigDecimal(2,
                    java.math.BigDecimal.valueOf(card.getCardValue()));
            statement.setInt(3, card.getQuantity());
            statement.setString(4, card.getCardID());

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Permanently deletes an entire inventory record from
     * the MySQL database using its unique card ID.
     *
     * @param cardID the identifier of the card to delete
     * @return true if a database row is deleted, or false
     *         if the ID is null, empty, or not found
     * @throws SQLException if a database operation fails
     */
    public boolean deleteCard(String cardID) throws SQLException {

        if (cardID == null || cardID.trim().isEmpty()) {
            return false;
        }

        String sql = "DELETE FROM pokemon_cards WHERE cardID = ?";

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, cardID.trim());

            return statement.executeUpdate() > 0;
        }
    }

    /**
     * Removes a specified quantity of a Pokemon card
     * from the MySQL database.
     *
     * <p>The selected inventory record is locked within a
     * transaction while its current quantity is retrieved
     * and validated.</p>
     *
     * <p>If the requested quantity equals the current
     * quantity, the entire inventory record is deleted.
     * Otherwise, the record is updated with the remaining
     * quantity.</p>
     *
     * <p>Invalid removal requests are rejected. If an SQL
     * or runtime exception occurs during the transaction,
     * a rollback is attempted.</p>
     *
     * @param cardID the identifier of the card to remove
     * @param quantity the number of copies to remove
     * @return true if the transaction succeeds, or false
     *         if the request is invalid or the card is missing
     * @throws SQLException if a database operation fails
     */
    public boolean removeCard(String cardID, int quantity)
            throws SQLException {

        if (cardID == null || cardID.trim().isEmpty() || quantity < 1) {
            return false;
        }

        String sql = "SELECT quantity FROM pokemon_cards "
                + "WHERE cardID = ? FOR UPDATE";

        try (Connection connection = getConnection()) {

            connection.setAutoCommit(false);

            try {
                int currentQuantity;

                try (PreparedStatement statement =
                             connection.prepareStatement(sql)) {

                    statement.setString(1, cardID.trim());

                    try (ResultSet results = statement.executeQuery()) {

                        if (!results.next()) {
                            connection.rollback();
                            return false;
                        }

                        currentQuantity = results.getInt("quantity");
                    }
                }

                if (quantity > currentQuantity) {
                    connection.rollback();
                    return false;
                }

                if (quantity == currentQuantity) {

                    try (PreparedStatement statement =
                                 connection.prepareStatement(
                                         "DELETE FROM pokemon_cards "
                                                 + "WHERE cardID = ?")) {

                        statement.setString(1, cardID.trim());

                        if (statement.executeUpdate() == 0) {
                            connection.rollback();
                            return false;
                        }
                    }

                } else {
                    updateQuantity(connection, cardID.trim(),
                            currentQuantity - quantity);
                }

                connection.commit();
                return true;

            } catch (SQLException exception) {
                rollback(connection, exception);
                throw exception;

            } catch (RuntimeException exception) {
                rollback(connection, exception);
                throw exception;
            }
        }
    }

    /**
     * Calculates the total monetary value of the entire
     * Pokemon card inventory stored in the database.
     *
     * <p>The total is calculated using an SQL aggregate
     * function that multiplies each card's individual
     * monetary value by its quantity and sums the results.</p>
     *
     * @return the total inventory value, or zero if the
     *         inventory is empty
     * @throws SQLException if a database operation fails
     * @see #calculateValue(String, String)
     */
    public double calculateCollectionValue() throws SQLException {

        return calculateValue(
                "SELECT SUM(cardValue * quantity) FROM pokemon_cards",
                null);
    }

    /**
     * Calculates the combined monetary value of all copies
     * of Pokemon cards belonging to the specified set.
     *
     * @param setName the name of the set to include
     * @return the total matching inventory value, or zero
     *         if the set name is blank, null, or unmatched
     * @throws SQLException if a database operation fails
     * @see #calculateValue(String, String)
     */
    public double calculateValueBySet(String setName)
            throws SQLException {

        if (setName == null || setName.trim().isEmpty()) {
            return 0.0;
        }

        return calculateValue(
                "SELECT SUM(cardValue * quantity) "
                        + "FROM pokemon_cards WHERE setName = ?",
                setName.trim());
    }

    /**
     * Calculates the combined monetary value of all copies
     * of Pokemon cards matching the specified card name.
     *
     * @param cardName the name of the Pokemon card to include
     * @return the total matching inventory value, or zero
     *         if the card name is blank, null, or unmatched
     * @throws SQLException if a database operation fails
     * @see #calculateValue(String, String)
     */
    public double calculateValueByName(String cardName)
            throws SQLException {

        if (cardName == null || cardName.trim().isEmpty()) {
            return 0.0;
        }

        return calculateValue(
                "SELECT SUM(cardValue * quantity) "
                        + "FROM pokemon_cards WHERE cardName = ?",
                cardName.trim());
    }

    /**
     * Calculates the combined monetary value of all copies
     * of Pokemon cards matching the specified rarity.
     *
     * @param rarity the rarity classification to include
     * @return the total matching inventory value, or zero
     *         if the rarity is blank, null, or unmatched
     * @throws SQLException if a database operation fails
     * @see #calculateValue(String, String)
     */
    public double calculateValueByRarity(String rarity)
            throws SQLException {

        if (rarity == null || rarity.trim().isEmpty()) {
            return 0.0;
        }

        return calculateValue(
                "SELECT SUM(cardValue * quantity) "
                        + "FROM pokemon_cards WHERE rarity = ?",
                rarity.trim());
    }

    /**
     * Executes an SQL aggregate query to calculate the
     * monetary value of inventory records.
     *
     * <p>An optional filter parameter can be supplied to
     * restrict the calculation to cards with a particular
     * set name, card name, or rarity.</p>
     *
     * <p>This helper method is shared by the collection
     * value calculation methods to avoid duplicating
     * database query logic.</p>
     *
     * @param sql the SQL aggregate query to execute
     * @param filter the optional parameter value, or
     *               {@code null} if no parameter is required
     * @return the calculated monetary value, or zero if
     *         no value is returned
     * @throws SQLException if a database operation fails
     */
    private double calculateValue(String sql, String filter)
            throws SQLException {

        try (Connection connection = getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            if (filter != null) {
                statement.setString(1, filter);
            }

            try (ResultSet results = statement.executeQuery()) {
                if (results.next()) {
                    return results.getDouble(1);
                }
            }
        }

        return 0.0;
    }

    /**
     * Inserts all eight attributes of a PokemonCard object
     * into the MySQL inventory table.
     *
     * <p>The supplied database connection is used without
     * committing or closing it. This allows the method
     * to participate in an existing database transaction.</p>
     *
     * <p>A prepared statement is used to bind the card's
     * attributes to the SQL INSERT query.</p>
     *
     * @param connection the active database connection
     * @param card the PokemonCard object to insert
     * @throws SQLException if the insertion fails
     */
    private void insertCard(Connection connection, PokemonCard card)
            throws SQLException {

        String sql = "INSERT INTO pokemon_cards "
                + "(cardID, cardName, setName, cardNumber, "
                + "rarity, quality, cardValue, quantity) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, card.getCardID());
            statement.setString(2, card.getCardName());
            statement.setString(3, card.getSetName());
            statement.setString(4, card.getCardNumber());
            statement.setString(5, card.getRarity());
            statement.setString(6, card.getQuality());
            statement.setBigDecimal(7,
                    java.math.BigDecimal.valueOf(card.getCardValue()));
            statement.setInt(8, card.getQuantity());

            statement.executeUpdate();
        }
    }

    /**
     * Updates the quantity of an existing Pokemon card
     * using the supplied database connection.
     *
     * <p>The card ID identifies the record to update.
     * The connection is not committed or closed by this
     * method, allowing the operation to participate in
     * an existing database transaction.</p>
     *
     * @param connection the active database connection
     * @param cardID the unique identifier of the card
     * @param quantity the new inventory quantity
     * @throws SQLException if the update fails or
     *         affects no database rows
     */
    private void updateQuantity(Connection connection, String cardID,
                                int quantity) throws SQLException {

        String sql = "UPDATE pokemon_cards SET quantity = ? "
                + "WHERE cardID = ?";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, quantity);
            statement.setString(2, cardID);

            if (statement.executeUpdate() == 0) {
                throw new SQLException(
                        "The card quantity could not be updated.");
            }
        }
    }

    /**
     * Generates the next numerical card identifier based
     * on the existing records in the MySQL database.
     *
     * <p>The method searches for card IDs beginning with
     * the prefix {@code CARD} and determines the highest
     * existing numerical identifier. IDs containing
     * unsupported numerical suffixes are ignored.</p>
     *
     * <p>The highest numerical identifier is incremented
     * by one and formatted with at least four digits.</p>
     *
     * <p>Example generated identifiers include:</p>
     *
     * <ul>
     *     <li>CARD0001</li>
     *     <li>CARD0002</li>
     *     <li>CARD0003</li>
     * </ul>
     *
     * @param connection the active database connection
     * @return the next generated card identifier
     * @throws SQLException if the database query fails
     *         or the supported integer ID range is exhausted
     */
    private String generateCardID(Connection connection)
            throws SQLException {

        int highestID = 0;

        String sql = "SELECT cardID FROM pokemon_cards "
                + "WHERE cardID LIKE 'CARD%'";

        try (PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet results = statement.executeQuery()) {

            while (results.next()) {
                String id = results.getString("cardID");

                if (id != null && id.length() > 4) {
                    try {
                        int number = Integer.parseInt(id.substring(4));
                        highestID = Math.max(highestID, number);

                    } catch (NumberFormatException exception) {
                        // Ignore IDs that do not use the CARD number format.
                    }
                }
            }
        }

        if (highestID == Integer.MAX_VALUE) {
            throw new SQLException("No additional card IDs are available.");
        }

        return String.format("CARD%04d", highestID + 1);
    }

    /**
     * Constructs a PokemonCard object using the current
     * row of a database query result.
     *
     * <p>All eight card attributes are retrieved from the
     * ResultSet and supplied to the PokemonCard constructor.
     * The constructor validates the retrieved information
     * before creating the object.</p>
     *
     * @param results the ResultSet positioned on a
     *                Pokemon card inventory record
     * @return the reconstructed PokemonCard object
     * @throws SQLException if a database column cannot be read
     * @throws IllegalArgumentException if the stored card
     *         information is invalid
     */
    private PokemonCard createCard(ResultSet results)
            throws SQLException {

        return new PokemonCard(
                results.getString("cardID"),
                results.getString("cardName"),
                results.getString("setName"),
                results.getString("cardNumber"),
                results.getString("rarity"),
                results.getString("quality"),
                results.getDouble("cardValue"),
                results.getInt("quantity"));
    }

    /**
     * Attempts to roll back a failed database transaction.
     *
     * <p>If the rollback operation also fails, the resulting
     * SQLException is attached to the original exception
     * as a suppressed exception. This preserves the original
     * cause of the transaction failure while retaining
     * information about the rollback failure.</p>
     *
     * @param connection the active database connection
     * @param originalException the exception that caused
     *                          the transaction to fail
     */
    private void rollback(Connection connection,
                          Exception originalException) {

        try {
            connection.rollback();
        } catch (SQLException rollbackException) {
            originalException.addSuppressed(rollbackException);
        }
    }
}