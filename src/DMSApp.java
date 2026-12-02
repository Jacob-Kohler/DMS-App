import java.util.*;

/**
 * Provides the command-line user interface for the Card Vendor
 * Data Management System (DMS).
 *
 * <p>Allows users to add, import, display, update, remove,
 * and search Pokemon cards, as well as calculate the
 * monetary value of their inventory.</p>
 *
 * <p>Uses the CardManager class to perform inventory
 * management operations and the Scanner class to collect
 * and validate user input.</p>
 *
 * Course: CEN 3024
 * Date: November 2, 2026
 *
 * @author Jacob Kohler
 * @version 1.0
 */
public class DMSApp {

    /** The manager responsible for inventory management operations. */
    private CardManager cardManager;

    /** The scanner used to read keyboard input from the console. */
    private Scanner scanner;

    /**
     * Constructs a DMSApp object and initializes the card
     * manager and keyboard input scanner.
     *
     * @throws IllegalStateException if the inventory cannot
     *         be loaded from MySQL
     */
    public DMSApp() {
        cardManager = new CardManager();
        scanner = new Scanner(System.in);
    }

    /**
     * Serves as the entry point for the command-line
     * Data Management System application.
     *
     * <p>Creates a DMSApp object and starts the main
     * application menu loop.</p>
     *
     * @param args command-line arguments, which are not used
     * @throws IllegalStateException if the inventory cannot
     *         be loaded or a database operation fails
     */
    public static void main(String[] args) {
        DMSApp app = new DMSApp();
        app.run();
    }

    /**
     * Runs the main application menu until the user
     * selects the Exit option.
     *
     * <p>Displays the available inventory operations,
     * retrieves the user's menu selection, and invokes
     * the corresponding method.</p>
     *
     * <p>Invalid input exceptions are handled by displaying
     * an error message and returning the user to the
     * main menu.</p>
     *
     * <p>The keyboard input scanner is closed when the
     * menu loop finishes normally.</p>
     *
     * @throws IllegalStateException if a database operation fails
     * @see #displayMenu()
     */
    public void run() {
        boolean running = true;

        while (running) {
            int choice = displayMenu();

            try {
                switch (choice) {
                    case 1:
                        addCard();
                        break;
                    case 2:
                        displayCards();
                        break;
                    case 3:
                        updateCard();
                        break;
                    case 4:
                        removeCard();
                        break;
                    case 5:
                        calculateCollectionValue();
                        break;
                    case 6:
                        importCards();
                        break;
                    case 7:
                        searchCards();
                        break;
                    case 8:
                        running = false;
                        System.out.println("Exiting DMS.");
                        break;
                    default:
                        System.out.println("Invalid menu option. Enter a number from 1 to 8.");
                }
            } catch (IllegalArgumentException exception) {
                System.out.println("Invalid input: " + exception.getMessage());
            }
        }

        scanner.close();
    }

    /**
     * Displays the main menu containing all available
     * Data Management System operations.
     *
     * <p>The available operations include adding cards,
     * displaying inventory, updating cards, removing cards,
     * calculating collection value, importing cards,
     * searching inventory, and exiting the application.</p>
     *
     * <p>The user's selection is validated to ensure
     * that it is an integer between one and eight.</p>
     *
     * @return the validated menu option from 1 through 8
     * @see #readInt(String, int, int)
     */
    public int displayMenu() {
        System.out.println("\nCard Vendor DMS");
        System.out.println("1. Add Card");
        System.out.println("2. Display All Cards");
        System.out.println("3. Update Card");
        System.out.println("4. Remove Card");
        System.out.println("5. Calculate Collection Value");
        System.out.println("6. Import Cards from File");
        System.out.println("7. Search Cards");
        System.out.println("8. Exit");

        return readInt("Choose an option (1-8): ", 1, 8);
    }

    /**
     * Prompts the user to enter the information required
     * to add a Pokemon card to the inventory.
     *
     * <p>Collects the card name, set name, card number,
     * rarity, quality, individual monetary value, and
     * quantity.</p>
     *
     * <p>Rarity and quality are selected from predefined
     * menus. Text and numerical inputs are validated
     * before being passed to the card manager.</p>
     *
     * <p>The card manager generates the card identifier
     * and determines whether to create a new inventory
     * record or combine the quantity with an existing
     * matching record.</p>
     *
     * <p>The resulting card information is displayed
     * to the user after the operation is completed.</p>
     *
     * @return the newly added or updated PokemonCard object
     * @throws IllegalArgumentException if the supplied
     *         card information is invalid
     * @throws IllegalStateException if a database operation fails
     * @see #readRarity()
     * @see #readQuality()
     * @see #readRequired(String)
     * @see #readDouble(String)
     * @see #readInt(String, int)
     */
    public PokemonCard addCard() {
        System.out.println("\nAdd Card");

        String cardName = readRequired("Enter card name: ");
        String setName = readRequired("Enter set name: ");
        String cardNumber = readRequired("Enter card number: ");
        String rarity = readRarity();
        String quality = readQuality();
        double cardValue = readDouble("Enter value per card: ");
        int quantity = readInt("Enter quantity: ", 1);

        PokemonCard card = cardManager.addCard(
                cardName, setName, cardNumber, rarity,
                quality, cardValue, quantity);

        System.out.println("Card added");
        System.out.println(card);

        return card;
    }

    /**
     * Prompts the user to enter the location of a text
     * file containing Pokemon card inventory records.
     *
     * <p>The expected file format contains one card
     * record per line with dash-separated attributes
     * in the following order:</p>
     *
     * <pre>
     * cardName-setName-cardNumber-rarity-quality-value-quantity
     * </pre>
     *
     * <p>The supplied file path is temporarily stored
     * in the {@code dms.importFile} system property.
     * The card manager uses this property to locate
     * and import the file.</p>
     *
     * <p>The system property is cleared after the import
     * operation, including when an exception occurs.</p>
     *
     * <p>The number of successfully imported card
     * records returned by the card manager is displayed
     * to the user.</p>
     *
     * @return an ArrayList containing the successfully
     *         imported PokemonCard objects
     * @throws IllegalStateException if a database operation fails
     * @see CardManager#importCards()
     */
    public ArrayList<PokemonCard> importCards() {
        System.out.println("\nImport Cards");
        System.out.println("File format: cardName-setName-cardNumber-rarity-quality-value-quantity");
        String fileName = readRequired("File path (example: C:\\Cards\\cards.txt): ");

        System.setProperty("dms.importFile", fileName);

        try {
            ArrayList<PokemonCard> importedCards = cardManager.importCards();

            System.out.println("Imported " + importedCards.size() + " card records.");
            return importedCards;
        } finally {
            System.clearProperty("dms.importFile");
        }
    }

    /**
     * Removes a specified quantity of a Pokemon card
     * from the inventory.
     *
     * <p>Prompts the user to enter the unique card ID
     * and searches for the corresponding inventory record.</p>
     *
     * <p>If the card exists, its current information is
     * displayed and the user is prompted to enter the
     * quantity to remove.</p>
     *
     * <p>The removal quantity must be at least one and
     * cannot exceed the current inventory quantity.</p>
     *
     * <p>The card manager performs the removal operation.
     * If the entire quantity is removed, the inventory
     * record is deleted. Otherwise, the remaining
     * quantity is retained.</p>
     *
     * @return the affected PokemonCard object, or
     *         {@code null} if the card cannot be found
     *         or the removal is unsuccessful
     * @throws IllegalStateException if a database operation fails
     * @see CardManager#findCard(String)
     * @see CardManager#removeCard(String, int)
     */
    public PokemonCard removeCard() {
        String cardID = readRequired("Enter card ID: ");
        PokemonCard card = cardManager.findCard(cardID);

        if (card == null) {
            System.out.println("Card ID not found. Check the ID and try again.");
            return null;
        }

        System.out.println(card);
        int quantity = readInt(
                "Enter quantity to remove (1-" + card.getQuantity() + "): ",
                1, card.getQuantity());

        PokemonCard removedCard = cardManager.removeCard(cardID, quantity);

        if (removedCard == null) {
            System.out.println("Unable to remove the requested quantity.");
        } else {
            System.out.println("Card quantity updated");
        }

        return removedCard;
    }

    /**
     * Updates selected attributes of an existing
     * Pokemon card inventory record.
     *
     * <p>Prompts the user to enter a card ID and
     * displays the current card information if the
     * corresponding record exists.</p>
     *
     * <p>The following update options are available:</p>
     *
     * <ul>
     *     <li>Update Quality</li>
     *     <li>Update Card Value</li>
     *     <li>Update Quantity</li>
     *     <li>Update All Fields</li>
     *     <li>Return to Main Menu</li>
     * </ul>
     *
     * <p>Existing attribute values are preserved for
     * fields that the user does not select for updating.</p>
     *
     * <p>If the updated quantity is zero, the card
     * manager removes the entire inventory record.</p>
     *
     * <p>The updated card information or an appropriate
     * operation result message is displayed to the user.</p>
     *
     * @return the updated or removed PokemonCard object,
     *         or {@code null} if the card cannot be found,
     *         the operation is cancelled, or the update
     *         is unsuccessful
     * @throws IllegalStateException if a database operation fails
     * @see CardManager#findCard(String)
     * @see CardManager#updateCard(String, String, double, int)
     */
    public PokemonCard updateCard() {
        String cardID = readRequired("Enter card ID to update: ");
        PokemonCard card = cardManager.findCard(cardID);

        if (card == null) {
            System.out.println("Card ID not found. Check the ID and try again.");
            return null;
        }

        System.out.println("\nCurrent Card Details");
        System.out.println(card);
        System.out.println("\nWhat would you like to update?");
        System.out.println("1. Update Quality");
        System.out.println("2. Update Card Value");
        System.out.println("3. Update Quantity");
        System.out.println("4. Update All Fields");
        System.out.println("5. Return to Main Menu");

        int choice = readInt("Choose an option (1-5): ", 1, 5);

        if (choice == 5) {
            System.out.println("Update cancelled.");
            return null;
        }

        String quality = card.getQuality();
        double cardValue = card.getCardValue();
        int quantity = card.getQuantity();

        if (choice == 1) {
            quality = readQuality();
        } else if (choice == 2) {
            cardValue = readDouble("Enter new value: ");
        } else if (choice == 3) {
            quantity = readInt("Enter new quantity: ", 0);
        } else if (choice == 4) {
            quality = readQuality();
            cardValue = readDouble("Enter new value: ");
            quantity = readInt("Enter new quantity: ", 0);
        }

        PokemonCard updatedCard = cardManager.updateCard(
                cardID, quality, cardValue, quantity);

        if (updatedCard == null) {
            System.out.println("Card could not be updated. Check the entered values.");
        } else if (quantity == 0) {
            System.out.println("Card deleted.");
        } else {
            System.out.println("Card updated successfully.");
            System.out.println(updatedCard);
        }

        return updatedCard;
    }

    /**
     * Retrieves and displays all Pokemon card records
     * currently stored in the inventory.
     *
     * <p>Obtains the current collection from the card
     * manager and displays each PokemonCard object
     * using its string representation.</p>
     *
     * <p>If the collection is empty, an appropriate
     * message is displayed instead.</p>
     *
     * @return an ArrayList containing all current
     *         Pokemon card inventory records
     * @see CardManager#getAllCards()
     * @see PokemonCard#toString()
     */
    public ArrayList<PokemonCard> displayCards() {
        ArrayList<PokemonCard> allCards = cardManager.getAllCards();

        if (allCards.isEmpty()) {
            System.out.println("No cards are currently stored.");
        } else {
            for (PokemonCard card : allCards) {
                System.out.println("\n" + card);
            }
        }

        return allCards;
    }

    /**
     * Provides a menu for searching Pokemon card
     * inventory records using different attributes.
     *
     * <p>The following search options are supported:</p>
     *
     * <ul>
     *     <li>Card ID</li>
     *     <li>Set Name</li>
     *     <li>Card Name</li>
     *     <li>Rarity</li>
     *     <li>Quality</li>
     *     <li>Card Value</li>
     *     <li>Return to Main Menu</li>
     * </ul>
     *
     * <p>When searching by monetary value, the user
     * may select greater than, less than, or equal
     * to the supplied value.</p>
     *
     * <p>The card manager performs the selected search
     * and returns matching inventory records. All
     * matching records are displayed to the user.</p>
     *
     * <p>If no matching records are found, an
     * appropriate message is displayed.</p>
     *
     * @return an ArrayList containing matching PokemonCard
     *         objects, or an empty list if the search
     *         is cancelled or no matches are found
     * @see CardManager#findCard(String)
     * @see CardManager#findBySet(String)
     * @see CardManager#findByName(String)
     * @see CardManager#findByRarity(String)
     * @see CardManager#findByQuality(String)
     * @see CardManager#findByValue(double, String)
     */
    public ArrayList<PokemonCard> searchCards() {
        System.out.println("\nSearch Cards");
        System.out.println("1. Card ID");
        System.out.println("2. Set");
        System.out.println("3. Name");
        System.out.println("4. Rarity");
        System.out.println("5. Quality");
        System.out.println("6. Value");
        System.out.println("0. Return to Main Menu");

        int choice = readInt("Choose search type (0-6): ", 0, 6);
        ArrayList<PokemonCard> results = new ArrayList<>();

        switch (choice) {
            case 0:
                return results;

            case 1:
                PokemonCard card = cardManager.findCard(
                        readRequired("Enter card ID: "));

                if (card != null) {
                    results.add(card);
                }

                break;

            case 2:
                results = cardManager.findBySet(
                        readRequired("Enter set name: "));
                break;

            case 3:
                results = cardManager.findByName(
                        readRequired("Enter card name: "));
                break;

            case 4:
                results = cardManager.findByRarity(readRarity());
                break;

            case 5:
                results = cardManager.findByQuality(readQuality());
                break;

            case 6:
                double value = readDouble("Enter card value: ");
                System.out.println("1. Greater than");
                System.out.println("2. Less than");
                System.out.println("3. Equal to");

                int comparisonChoice = readInt("Choose option (1-3): ", 1, 3);
                String comparison = "greater";

                if (comparisonChoice == 2) {
                    comparison = "less";
                } else if (comparisonChoice == 3) {
                    comparison = "equal";
                }

                results = cardManager.findByValue(value, comparison);
                break;

            default:
                System.out.println("Invalid search option.");
        }

        if (results.isEmpty()) {
            System.out.println("No matching cards found.");
        } else {
            for (PokemonCard result : results) {
                System.out.println("\n" + result);
            }
        }

        return results;
    }

    /**
     * Provides the custom collection value calculation
     * feature of the Data Management System.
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
     * <p>The card manager calculates the combined
     * monetary value by multiplying each matching
     * card's individual value by its quantity and
     * adding the results together.</p>
     *
     * <p>The calculated collection value is displayed
     * in currency format with two decimal places.</p>
     *
     * @return the calculated total monetary value
     * @see CardManager#calculateCollectionValue()
     * @see CardManager#calculateValueBySet(String)
     * @see CardManager#calculateValueByName(String)
     * @see CardManager#calculateValueByRarity(String)
     */
    public double calculateCollectionValue() {
        System.out.println("\nCollection Value");
        System.out.println("1. Entire Collection");
        System.out.println("2. By Set");
        System.out.println("3. By Card Name");
        System.out.println("4. By Rarity");

        int choice = readInt("Choose an option (1-4): ", 1, 4);
        double total;

        switch (choice) {
            case 1:
                total = cardManager.calculateCollectionValue();
                break;

            case 2:
                total = cardManager.calculateValueBySet(
                        readRequired("Enter set name: "));
                break;

            case 3:
                total = cardManager.calculateValueByName(
                        readRequired("Enter card name: "));
                break;

            case 4:
                total = cardManager.calculateValueByRarity(readRarity());
                break;

            default:
                total = 0;
        }

        System.out.printf("Total collection value: $%.2f%n", total);
        return total;
    }

    /**
     * Displays the supported Pokemon card rarity
     * classifications and prompts the user to select one.
     *
     * <p>Each supported rarity is assigned a numbered
     * menu option. The user's selection is validated
     * to ensure that it corresponds to an available
     * rarity classification.</p>
     *
     * <p>This method prevents users from entering
     * unsupported or arbitrary rarity values.</p>
     *
     * @return the standardized rarity name corresponding
     *         to the user's validated menu selection
     * @see #readInt(String, int, int)
     */
    private String readRarity() {
        String[] rarities = {
                "Common",
                "Uncommon",
                "Rare",
                "Holo Rare",
                "Double Rare",
                "Ultra Rare",
                "Illustration Rare",
                "Special Illustration Rare",
                "Hyper Rare",
                "ACE SPEC Rare",
                "Amazing Rare",
                "Radiant Rare",
                "Shiny Rare",
                "Shiny Ultra Rare",
                "Black White Rare",
                "Mega Attack Rare",
                "Mega Hyper Rare",
                "Promo"
        };

        System.out.println("\nSelect Card Rarity:");

        for (int i = 0; i < rarities.length; i++) {
            System.out.println((i + 1) + ". " + rarities[i]);
        }

        int choice = readInt("Enter rarity choice: ", 1, rarities.length);

        return rarities[choice - 1];
    }

    /**
     * Displays the supported Pokemon card quality
     * classifications and prompts the user to select one.
     *
     * <p>The supported physical condition classifications
     * are:</p>
     *
     * <ul>
     *     <li>Near Mint (NM)</li>
     *     <li>Lightly Played (LP)</li>
     *     <li>Moderately Played (MP)</li>
     *     <li>Heavily Played (HP)</li>
     *     <li>Damaged (DMG)</li>
     * </ul>
     *
     * <p>The user's selection is validated to ensure
     * that it corresponds to one of the five supported
     * quality classifications.</p>
     *
     * @return the standardized quality name corresponding
     *         to the user's validated menu selection
     * @see #readInt(String, int, int)
     */
    private String readQuality() {
        System.out.println("\nSelect Card Quality:");
        System.out.println("1. Near Mint (NM)");
        System.out.println("2. Lightly Played (LP)");
        System.out.println("3. Moderately Played (MP)");
        System.out.println("4. Heavily Played (HP)");
        System.out.println("5. Damaged (DMG)");

        int choice = readInt("Choose quality (1-5): ", 1, 5);

        String[] qualities = {
                "Near Mint (NM)", "Lightly Played (LP)",
                "Moderately Played (MP)", "Heavily Played (HP)",
                "Damaged (DMG)"
        };

        return qualities[choice - 1];
    }

    /**
     * Prompts the user to enter a required text value.
     *
     * <p>Leading and trailing whitespace is removed
     * from the supplied input before validation.</p>
     *
     * <p>If the entered value is empty, an error
     * message is displayed and the user is prompted
     * to enter another value.</p>
     *
     * <p>The method continues prompting until a
     * non-empty text value is supplied.</p>
     *
     * @param prompt the message displayed to the user
     *               before requesting input
     * @return the validated, trimmed, non-empty text value
     */
    private String readRequired(String prompt) {
        while (true) {
            System.out.print(prompt);
            String value = scanner.nextLine().trim();

            if (!value.isEmpty()) {
                return value;
            }

            System.out.println("Input cannot be empty.");
        }
    }

    /**
     * Prompts the user to enter an integer that is
     * greater than or equal to a specified minimum.
     *
     * <p>The entered text is converted into an integer
     * and checked against the supplied minimum value.</p>
     *
     * <p>If the input cannot be converted into an
     * integer or is below the minimum, an error
     * message is displayed and the user is prompted
     * to enter another value.</p>
     *
     * <p>No additional maximum value is imposed beyond
     * the supported Java integer range.</p>
     *
     * @param prompt the message displayed to the user
     *               before requesting input
     * @param minimum the lowest acceptable integer value
     * @return the validated integer entered by the user
     */
    private int readInt(String prompt, int minimum) {
        while (true) {
            System.out.print(prompt);

            try {
                int value = Integer.parseInt(scanner.nextLine().trim());

                if (value >= minimum) {
                    return value;
                }
            } catch (NumberFormatException exception) {
                // Display guidance and ask again for invalid input.
            }

            System.out.println("Enter a valid option");
        }
    }

    /**
     * Prompts the user to enter an integer within
     * a specified inclusive numerical range.
     *
     * <p>The entered text is converted into an integer
     * and checked against the supplied minimum and
     * maximum values.</p>
     *
     * <p>If the input cannot be converted into an
     * integer or falls outside the permitted range,
     * an error message is displayed and the user
     * is prompted to enter another value.</p>
     *
     * <p>This overloaded method is used to validate
     * menu selections and quantities that have a
     * defined upper limit.</p>
     *
     * @param prompt the message displayed to the user
     *               before requesting input
     * @param minimum the lowest acceptable integer value
     * @param maximum the highest acceptable integer value
     * @return the validated integer within the
     *         specified inclusive range
     */
    private int readInt(String prompt, int minimum, int maximum) {
        while (true) {
            System.out.print(prompt);

            try {
                int value = Integer.parseInt(scanner.nextLine().trim());

                if (value >= minimum && value <= maximum) {
                    return value;
                }
            } catch (NumberFormatException exception) {
                // Display guidance and ask again for invalid input.
            }

            System.out.println("Enter a valid option");
        }
    }

    /**
     * Prompts the user to enter a valid non-negative
     * double-precision numerical value.
     *
     * <p>The entered text is converted into a double
     * and validated to ensure that it is finite
     * and greater than or equal to zero.</p>
     *
     * <p>Negative values, infinite values, NaN values,
     * and non-numerical input are rejected.</p>
     *
     * <p>If the supplied input is invalid, an error
     * message is displayed and the user is prompted
     * to enter another value.</p>
     *
     * <p>This method is primarily used to validate
     * individual Pokemon card monetary values.</p>
     *
     * @param prompt the message displayed to the user
     *               before requesting input
     * @return the validated finite, non-negative double value
     */
    private double readDouble(String prompt) {
        while (true) {
            System.out.print(prompt);

            try {
                double value = Double.parseDouble(scanner.nextLine().trim());

                if (Double.isFinite(value) && value >= 0) {
                    return value;
                }
            } catch (NumberFormatException exception) {
                // Display guidance and ask again for invalid input.
            }

            System.out.println("Value cannot be less than 0");
        }
    }
}