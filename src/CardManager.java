import java.io.*;
import java.util.*;
import java.sql.SQLException;

/**
 * Manages the Pokemon card collection for the Data Management
 * System (DMS).
 *
 * <p>Handles adding, importing, removing, updating, searching,
 * and retrieving cards, as well as calculating collection values.
 * Connects to MySQL to permanently store inventory records.</p>
 *
 * Course: CEN 3024
 * Date: November 17, 2026
 *
 * @author Jacob Kohler
 * @version 1.0
 */
public class CardManager {

    /** The in-memory collection of Pokemon card inventory records. */
    private ArrayList<PokemonCard> cards;

    /** The next numerical identifier used to generate a card ID. */
    private int nextID;

    /** The database manager responsible for MySQL inventory operations. */
    private DatabaseManager databaseManager;

    /**
     * Constructs a CardManager and initializes the card collection,
     * database manager, and card ID counter.
     *
     * <p>Loads existing inventory records from MySQL and determines
     * the next available numerical card ID based on the stored
     * records.</p>
     *
     * @throws IllegalStateException if the inventory cannot be
     *         loaded from the MySQL database
     */
    public CardManager() {
        cards = new ArrayList<>();
        nextID = 1;
        databaseManager = new DatabaseManager();

        try {
            cards = databaseManager.loadCards();

            // Finds the next available generated card ID.
            for (PokemonCard card : cards) {
                String cardID = card.getCardID();

                if (cardID != null && cardID.matches("CARD\\d+")) {
                    try {
                        int currentID = Integer.parseInt(
                                cardID.substring(4));

                        if (currentID >= nextID) {
                            nextID = currentID + 1;
                        }
                    } catch (NumberFormatException exception) {
                        // Ignore IDs that exceed the supported integer range.
                    }
                }
            }

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Unable to load inventory from MySQL. "
                            + "Check your database connection and password.",
                    exception);
        }
    }

    /**
     * Adds a Pokemon card to the collection after validating
     * the supplied card information.
     *
     * <p>If a matching card is found with the same individual
     * monetary value, its quantity is increased. Otherwise,
     * a new card is created with an automatically generated ID.</p>
     *
     * <p>Database operations are performed before modifying
     * the corresponding in-memory inventory records.</p>
     *
     * @param cardName the name of the Pokemon card
     * @param setName the name of the set containing the card
     * @param cardNumber the identifying number within the set
     * @param rarity the rarity classification of the card
     * @param quality the physical condition of the card
     * @param cardValue the monetary value of an individual card
     * @param quantity the number of copies being added
     * @return the existing matching card with its updated quantity,
     *         or the newly created PokemonCard object
     * @throws IllegalArgumentException if the card information
     *         is invalid or the combined quantity exceeds the
     *         supported integer range
     * @throws IllegalStateException if the card cannot be inserted
     *         or updated in MySQL
     */
    public PokemonCard addCard(String cardName, String setName,
                               String cardNumber, String rarity,
                               String quality, double cardValue,
                               int quantity) {

        if (cardName == null || cardName.trim().isEmpty()
                || setName == null || setName.trim().isEmpty()
                || cardNumber == null || cardNumber.trim().isEmpty()
                || !Double.isFinite(cardValue) || cardValue < 0
                || quantity <= 0) {
            throw new IllegalArgumentException("Invalid card information.");
        }

        PokemonCard matchingCard = findMatchingCard(
                cardName, setName, cardNumber, rarity, quality);

        if (matchingCard != null
                && Double.compare(matchingCard.getCardValue(), cardValue) == 0) {

            long combinedQuantity =
                    (long) matchingCard.getQuantity() + quantity;

            if (combinedQuantity > Integer.MAX_VALUE) {
                throw new IllegalArgumentException(
                        "Combined quantity exceeds Java's supported integer range.");
            }

            // Creates an updated record before changing the existing card.
            PokemonCard updatedCard = new PokemonCard(
                    matchingCard.getCardID(),
                    matchingCard.getCardName(),
                    matchingCard.getSetName(),
                    matchingCard.getCardNumber(),
                    matchingCard.getRarity(),
                    matchingCard.getQuality(),
                    matchingCard.getCardValue(),
                    (int) combinedQuantity);

            try {
                databaseManager.updateCard(updatedCard);
            } catch (SQLException exception) {
                throw new IllegalStateException(
                        "Unable to update card in MySQL.", exception);
            }

            matchingCard.setQuantity((int) combinedQuantity);
            return matchingCard;
        }

        PokemonCard newCard = new PokemonCard(
                generateCardID(), cardName, setName, cardNumber,
                rarity, quality, cardValue, quantity);

        try {
            databaseManager.insertCard(newCard);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Unable to save new card to MySQL.", exception);
        }

        cards.add(newCard);
        return newCard;
    }

    /**
     * Imports Pokemon card records from a text file into the
     * collection and MySQL database.
     *
     * <p>The file path is obtained from the system property
     * {@code dms.importFile}.</p>
     *
     * <p>Each record is expected to contain the following
     * dash-separated fields:</p>
     *
     * <pre>
     * cardName-setName-cardNumber-rarity-quality-value-quantity
     * </pre>
     *
     * <p>Records containing eight fields are also supported,
     * with the first field ignored. Empty lines and invalid
     * records are skipped. Valid records are processed using
     * the addCard method.</p>
     *
     * <p>If the file cannot be opened or no file path is
     * provided, an appropriate message is displayed.</p>
     *
     * @return an ArrayList containing the successfully imported
     *         card objects without repeated references to the
     *         same card object
     * @throws IllegalStateException if a database operation
     *         fails during the import process
     * @see #addCard(String, String, String, String, String, double, int)
     */
    public ArrayList<PokemonCard> importCards() {

        ArrayList<PokemonCard> importedCards = new ArrayList<>();
        String fileName = System.getProperty("dms.importFile");

        if (fileName == null || fileName.trim().isEmpty()) {
            System.out.println("No file path was provided.");
            return importedCards;
        }

        try (BufferedReader reader =
                     new BufferedReader(new FileReader(fileName))) {

            String line;
            int lineNumber = 0;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                if (line.trim().isEmpty()) {
                    continue;
                }

                try {
                    String[] data = line.split("-", -1);
                    int start = data.length == 8 ? 1 : 0;

                    if (data.length - start != 7) {
                        System.out.println(
                                "Skipped invalid record on line " + lineNumber);
                        continue;
                    }

                    PokemonCard card = addCard(
                            data[start].trim(),
                            data[start + 1].trim(),
                            data[start + 2].trim(),
                            data[start + 3].trim(),
                            data[start + 4].trim(),
                            Double.parseDouble(data[start + 5].trim()),
                            Integer.parseInt(data[start + 6].trim()));

                    if (!importedCards.contains(card)) {
                        importedCards.add(card);
                    }

                } catch (IllegalArgumentException exception) {
                    System.out.println(
                            "Skipped invalid record on line " + lineNumber
                                    + ". Check the rarity, quality, value, and quantity.");
                }
            }

        } catch (IOException exception) {
            System.out.println(
                    "Could not open file. Check the file path and try again.");
        }

        return importedCards;
    }

    /**
     * Removes a specified quantity of a Pokemon card from
     * the collection and MySQL database.
     *
     * <p>If the requested removal quantity equals the card's
     * current quantity, the entire inventory record is deleted.
     * Otherwise, the existing record is updated with the
     * remaining quantity.</p>
     *
     * @param cardID the unique identifier of the card to remove
     * @param quantity the number of copies to remove
     * @return the affected PokemonCard object, or {@code null}
     *         if the card does not exist or the requested
     *         quantity is invalid
     * @throws IllegalStateException if the card cannot be
     *         removed or updated in MySQL
     * @see #findCard(String)
     */
    public PokemonCard removeCard(String cardID, int quantity) {

        PokemonCard card = findCard(cardID);

        if (card == null || quantity <= 0
                || quantity > card.getQuantity()) {
            return null;
        }

        try {
            if (quantity == card.getQuantity()) {

                databaseManager.deleteCard(card.getCardID());
                cards.remove(card);

            } else {

                int newQuantity = card.getQuantity() - quantity;

                PokemonCard updatedCard = new PokemonCard(
                        card.getCardID(),
                        card.getCardName(),
                        card.getSetName(),
                        card.getCardNumber(),
                        card.getRarity(),
                        card.getQuality(),
                        card.getCardValue(),
                        newQuantity);

                databaseManager.updateCard(updatedCard);
                card.setQuantity(newQuantity);
            }

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Unable to remove card from MySQL.", exception);
        }

        return card;
    }

    /**
     * Updates the quality, individual monetary value, and
     * quantity of an existing Pokemon card.
     *
     * <p>The card's ID, name, set, card number, and rarity
     * remain unchanged.</p>
     *
     * <p>If the supplied quantity is zero, the entire card
     * record is removed from the collection and MySQL database.</p>
     *
     * <p>The updated card information is validated before
     * being saved to MySQL and applied to the in-memory record.</p>
     *
     * @param cardID the unique identifier of the card to update
     * @param quality the updated physical condition of the card
     * @param cardValue the updated monetary value of one card
     * @param quantity the updated number of copies in inventory
     * @return the updated or removed PokemonCard object,
     *         or {@code null} if the card cannot be found
     *         or the supplied information is invalid
     * @throws IllegalStateException if the database update
     *         or deletion operation fails
     * @see #findCard(String)
     */
    public PokemonCard updateCard(String cardID, String quality,
                                  double cardValue, int quantity) {

        PokemonCard card = findCard(cardID);

        if (card == null || !Double.isFinite(cardValue) || cardValue < 0
                || quantity < 0) {
            return null;
        }

        try {
            if (quantity == 0) {
                databaseManager.deleteCard(card.getCardID());
                cards.remove(card);
                return card;
            }

            // Validates the updated information before saving it.
            PokemonCard updatedCard = new PokemonCard(
                    card.getCardID(),
                    card.getCardName(),
                    card.getSetName(),
                    card.getCardNumber(),
                    card.getRarity(),
                    quality,
                    cardValue,
                    quantity);

            databaseManager.updateCard(updatedCard);

            // Changes the in-memory record after MySQL succeeds.
            card.setQuality(updatedCard.getQuality());
            card.setCardValue(updatedCard.getCardValue());
            card.setQuantity(updatedCard.getQuantity());

            return card;

        } catch (IllegalArgumentException exception) {
            return null;

        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Unable to update card in MySQL.", exception);
        }
    }

    /**
     * Searches the current card collection for a Pokemon card
     * with the specified unique identifier.
     *
     * <p>The comparison is case-insensitive and ignores
     * leading and trailing whitespace.</p>
     *
     * @param cardID the unique identifier to search for
     * @return the matching PokemonCard object, or {@code null}
     *         if the ID is null, empty, or not found
     */
    public PokemonCard findCard(String cardID) {

        if (cardID == null || cardID.trim().isEmpty()) {
            return null;
        }

        for (PokemonCard card : cards) {
            if (card.getCardID().equalsIgnoreCase(cardID.trim())) {
                return card;
            }
        }

        return null;
    }

    /**
     * Searches the current collection for all Pokemon cards
     * belonging to the specified set.
     *
     * <p>The comparison is case-insensitive and ignores
     * leading and trailing whitespace.</p>
     *
     * @param setName the name of the set to search for
     * @return an ArrayList containing all matching cards,
     *         or an empty list if no matches are found
     *         or the supplied set name is null
     */
    public ArrayList<PokemonCard> findBySet(String setName) {

        ArrayList<PokemonCard> results = new ArrayList<>();

        if (setName == null) {
            return results;
        }

        for (PokemonCard card : cards) {
            if (card.getSetName().equalsIgnoreCase(setName.trim())) {
                results.add(card);
            }
        }

        return results;
    }

    /**
     * Searches the current collection for all Pokemon cards
     * whose names match the supplied card name.
     *
     * <p>The comparison is case-insensitive and ignores
     * leading and trailing whitespace.</p>
     *
     * @param cardName the name of the Pokemon card to search for
     * @return an ArrayList containing all matching cards,
     *         or an empty list if no matches are found
     *         or the supplied card name is null
     */
    public ArrayList<PokemonCard> findByName(String cardName) {

        ArrayList<PokemonCard> results = new ArrayList<>();

        if (cardName == null) {
            return results;
        }

        for (PokemonCard card : cards) {
            if (card.getCardName().equalsIgnoreCase(cardName.trim())) {
                results.add(card);
            }
        }

        return results;
    }

    /**
     * Searches the current collection for all Pokemon cards
     * with the specified rarity classification.
     *
     * <p>The comparison is case-insensitive and ignores
     * leading and trailing whitespace.</p>
     *
     * @param rarity the rarity classification to search for
     * @return an ArrayList containing all matching cards,
     *         or an empty list if no matches are found
     *         or the supplied rarity is null
     */
    public ArrayList<PokemonCard> findByRarity(String rarity) {

        ArrayList<PokemonCard> results = new ArrayList<>();

        if (rarity == null) {
            return results;
        }

        for (PokemonCard card : cards) {
            if (card.getRarity().equalsIgnoreCase(rarity.trim())) {
                results.add(card);
            }
        }

        return results;
    }

    /**
     * Searches the current collection for all Pokemon cards
     * with the specified physical condition or quality.
     *
     * <p>The comparison is case-insensitive and ignores
     * leading and trailing whitespace.</p>
     *
     * @param quality the card quality classification to search for
     * @return an ArrayList containing all matching cards,
     *         or an empty list if no matches are found
     *         or the supplied quality is null
     */
    public ArrayList<PokemonCard> findByQuality(String quality) {

        ArrayList<PokemonCard> results = new ArrayList<>();

        if (quality == null) {
            return results;
        }

        for (PokemonCard card : cards) {
            if (card.getQuality().equalsIgnoreCase(quality.trim())) {
                results.add(card);
            }
        }

        return results;
    }

    /**
     * Searches the current collection for Pokemon cards whose
     * individual monetary values satisfy the selected comparison.
     *
     * <p>The supported comparison types are:</p>
     *
     * <ul>
     *     <li>{@code greater} - values greater than the supplied value</li>
     *     <li>{@code less} - values less than the supplied value</li>
     *     <li>{@code equal} - values equal to the supplied value</li>
     * </ul>
     *
     * <p>Comparison names are case-insensitive. The supplied
     * monetary value must be finite and non-negative.</p>
     *
     * @param cardValue the individual monetary value to compare against
     * @param comparison the comparison operation to perform
     * @return an ArrayList containing all matching cards,
     *         or an empty list if the input is invalid
     *         or no cards satisfy the comparison
     */
    public ArrayList<PokemonCard> findByValue(
            double cardValue, String comparison) {

        ArrayList<PokemonCard> results = new ArrayList<>();

        if (!Double.isFinite(cardValue) || cardValue < 0
                || comparison == null) {
            return results;
        }

        for (PokemonCard card : cards) {
            if (comparison.equalsIgnoreCase("greater")
                    && card.getCardValue() > cardValue) {
                results.add(card);

            } else if (comparison.equalsIgnoreCase("less")
                    && card.getCardValue() < cardValue) {
                results.add(card);

            } else if (comparison.equalsIgnoreCase("equal")
                    && Double.compare(card.getCardValue(), cardValue) == 0) {
                results.add(card);
            }
        }

        return results;
    }

    /**
     * Retrieves all Pokemon cards currently stored in the
     * in-memory collection.
     *
     * <p>A new ArrayList is returned so that adding or removing
     * elements from the returned list does not directly modify
     * the original collection structure. The card objects
     * themselves are not copied.</p>
     *
     * @return a shallow copy of the current card collection
     */
    public ArrayList<PokemonCard> getAllCards() {
        return new ArrayList<>(cards);
    }

    /**
     * Calculates the total monetary value of the entire
     * Pokemon card collection.
     *
     * <p>The total is calculated by multiplying each card's
     * individual monetary value by its quantity and adding
     * the results together.</p>
     *
     * @return the combined monetary value of all cards
     *         in the collection, or zero if the collection
     *         is empty
     */
    public double calculateCollectionValue() {

        double total = 0;

        for (PokemonCard card : cards) {
            total += card.getCardValue() * card.getQuantity();
        }

        return total;
    }

    /**
     * Calculates the combined monetary value of all Pokemon
     * cards belonging to the specified set.
     *
     * <p>Each matching card's individual monetary value is
     * multiplied by its quantity and added to the total.
     * Set names are compared without regard to case.</p>
     *
     * @param setName the name of the set whose value is calculated
     * @return the combined monetary value of all matching cards,
     *         or zero if the set name is null or no cards match
     */
    public double calculateValueBySet(String setName) {

        double total = 0;

        for (PokemonCard card : cards) {
            if (setName != null
                    && card.getSetName().equalsIgnoreCase(setName.trim())) {
                total += card.getCardValue() * card.getQuantity();
            }
        }

        return total;
    }

    /**
     * Calculates the combined monetary value of all Pokemon
     * cards with the specified card name.
     *
     * <p>Each matching card's individual monetary value is
     * multiplied by its quantity and added to the total.
     * Card names are compared without regard to case.</p>
     *
     * @param cardName the name of the cards whose value is calculated
     * @return the combined monetary value of all matching cards,
     *         or zero if the card name is null or no cards match
     */
    public double calculateValueByName(String cardName) {

        double total = 0;

        for (PokemonCard card : cards) {
            if (cardName != null
                    && card.getCardName().equalsIgnoreCase(cardName.trim())) {
                total += card.getCardValue() * card.getQuantity();
            }
        }

        return total;
    }

    /**
     * Calculates the combined monetary value of all Pokemon
     * cards with the specified rarity classification.
     *
     * <p>Each matching card's individual monetary value is
     * multiplied by its quantity and added to the total.
     * Rarity classifications are compared without regard
     * to case.</p>
     *
     * @param rarity the rarity classification whose value is calculated
     * @return the combined monetary value of all matching cards,
     *         or zero if the rarity is null or no cards match
     */
    public double calculateValueByRarity(String rarity) {

        double total = 0;

        for (PokemonCard card : cards) {
            if (rarity != null
                    && card.getRarity().equalsIgnoreCase(rarity.trim())) {
                total += card.getCardValue() * card.getQuantity();
            }
        }

        return total;
    }

    /**
     * Searches the current collection for the first Pokemon
     * card with matching identifying attributes.
     *
     * <p>The card name, set name, card number, rarity, and
     * quality must all match. Comparisons are case-insensitive
     * and ignore leading and trailing whitespace.</p>
     *
     * <p>This method assists the addCard method in determining
     * whether an existing inventory record can be combined
     * with a newly supplied card. Card value is checked
     * separately by the addCard method.</p>
     *
     * @param cardName the name of the card to match
     * @param setName the name of the card's set
     * @param cardNumber the identifying number within the set
     * @param rarity the rarity classification of the card
     * @param quality the physical condition of the card
     * @return the first matching PokemonCard object,
     *         or {@code null} if no matching card exists
     *         or any supplied attribute is null
     * @see #addCard(String, String, String, String, String, double, int)
     */
    private PokemonCard findMatchingCard(
            String cardName, String setName, String cardNumber,
            String rarity, String quality) {

        if (cardName == null || setName == null || cardNumber == null
                || rarity == null || quality == null) {
            return null;
        }

        for (PokemonCard card : cards) {
            if (card.getCardName().equalsIgnoreCase(cardName.trim())
                    && card.getSetName().equalsIgnoreCase(setName.trim())
                    && card.getCardNumber().equalsIgnoreCase(cardNumber.trim())
                    && card.getRarity().equalsIgnoreCase(rarity.trim())
                    && card.getQuality().equalsIgnoreCase(quality.trim())) {
                return card;
            }
        }

        return null;
    }

    /**
     * Generates the next available unique card identifier
     * within the current in-memory collection.
     *
     * <p>Card IDs consist of the prefix {@code CARD} followed
     * by a numerical identifier padded to at least four digits.
     * Example identifiers include {@code CARD0001},
     * {@code CARD0002}, and {@code CARD0003}.</p>
     *
     * <p>The numerical counter is incremented after each
     * generated ID. If an ID already exists in the collection,
     * another ID is generated until an unused ID is found.</p>
     *
     * @return a generated card ID that is not currently
     *         used in the in-memory collection
     * @see #findCard(String)
     */
    private String generateCardID() {

        String cardID;

        do {
            cardID = String.format("CARD%04d", nextID);
            nextID++;
        } while (findCard(cardID) != null);

        return cardID;
    }
}