import java.sql.*;
import java.util.ArrayList;

/*
 * Name: Jacob Kohler
 * Course: CEN 3024
 * Date: November 17, 2026
 *
 * Class: DatabaseManager
 * Description: Manages MySQL connections and database operations
 * for the Pokemon Card Data Management System.
 */
public class DatabaseManager {

    private String url;
    private String username;
    private String password;

    // Initializes the default MySQL connection.
    public DatabaseManager() {
        this(
                "localhost",
                "3306",
                "pokemon_dms",
                "root",
                "YOUR_MYSQL_PASSWORD"
        );
    }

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

    /*
     * Method: getConnection
     * Purpose: Loads the MySQL driver and establishes a database connection.
     * Arguments: None.
     * Return: An active database connection.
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

    /*
     * Method: testConnection
     * Purpose: Tests the connection and verifies the inventory table exists.
     * Arguments: None.
     * Return: True when the database and inventory table are accessible.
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

    /*
     * Method: loadCards
     * Purpose: Retrieves all cards from the database.
     * Arguments: None.
     * Return: An ArrayList containing the database records.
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

    /*
     * Method: findCard
     * Purpose: Finds a card using its database ID.
     * Arguments: cardID - the ID to search for.
     * Return: The matching card or null if it is not found.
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

    /*
     * Method: searchCards
     * Purpose: Searches card names, sets, IDs, and rarities.
     * Arguments: search - the text entered by the user.
     * Return: Matching database records.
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

    /*
     * Method: addCard
     * Purpose: Adds a new card or increases the quantity of a matching card.
     * Arguments: Card information entered by the user.
     * Return: The inserted or updated card.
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

    /*
     * Method: insertCard
     * Purpose: Inserts a new card into the database.
     * Arguments: card - the card to insert.
     * Return: None.
     */
    public void insertCard(PokemonCard card) throws SQLException {

        if (card == null) {
            throw new IllegalArgumentException("Card cannot be null.");
        }

        try (Connection connection = getConnection()) {
            insertCard(connection, card);
        }
    }

    /*
     * Method: updateCard
     * Purpose: Updates the quality, value, and quantity of a card.
     * Arguments: card - the card containing the updated information.
     * Return: True if a database record was updated.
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

    /*
     * Method: deleteCard
     * Purpose: Deletes an entire card record from the database.
     * Arguments: cardID - the ID of the card to delete.
     * Return: True if the card was deleted.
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

    /*
     * Method: removeCard
     * Purpose: Removes a quantity of a card or deletes its record.
     * Arguments: cardID - the card ID; quantity - amount to remove.
     * Return: True if the database was updated.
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

    /*
     * Method: calculateCollectionValue
     * Purpose: Calculates the total value of all inventory.
     * Arguments: None.
     * Return: The total collection value.
     */
    public double calculateCollectionValue() throws SQLException {

        return calculateValue(
                "SELECT SUM(cardValue * quantity) FROM pokemon_cards",
                null);
    }

    /*
     * Method: calculateValueBySet
     * Purpose: Calculates inventory value for a specific set.
     * Arguments: setName - the set to calculate.
     * Return: The total value for that set.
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

    /*
     * Method: calculateValueByName
     * Purpose: Calculates inventory value for a card name.
     * Arguments: cardName - the card name to calculate.
     * Return: The total value for that card name.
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

    /*
     * Method: calculateValueByRarity
     * Purpose: Calculates inventory value for a rarity.
     * Arguments: rarity - the rarity to calculate.
     * Return: The total value for that rarity.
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

    /*
     * Method: calculateValue
     * Purpose: Executes a collection value calculation query.
     * Arguments: sql - the SQL query; filter - an optional search value.
     * Return: The calculated value.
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

    /*
     * Method: insertCard
     * Purpose: Inserts a card using an existing database connection.
     * Arguments: connection - the active connection; card - the card to insert.
     * Return: None.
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

    /*
     * Method: updateQuantity
     * Purpose: Updates a card quantity using an existing connection.
     * Arguments: connection - the active connection; cardID - the card ID;
     * quantity - the new quantity.
     * Return: None.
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

    /*
     * Method: generateCardID
     * Purpose: Generates the next CARD-style inventory ID.
     * Arguments: connection - the active database connection.
     * Return: A new card ID.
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

    /*
     * Method: createCard
     * Purpose: Creates a PokemonCard from a database result.
     * Arguments: results - the database query result.
     * Return: A PokemonCard containing the database record.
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

    /*
     * Method: rollback
     * Purpose: Rolls back a failed database transaction.
     * Arguments: connection - the active connection; originalException -
     * the exception that caused the transaction to fail.
     * Return: None.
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
