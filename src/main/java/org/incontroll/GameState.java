package org.incontroll;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.incontroll.addressables.Addressable;
import org.incontroll.addressables.items.Item;
import org.incontroll.addressables.rooms.Room;

public class GameState {
    // potentially required for reflection; all methods and members should be static
    private static GameState singleton = null;

    public static GameState getSingleton() {
        if (singleton == null) {
            singleton = new GameState();
        }

        return singleton;
    }

    // the actual class begins now
    public static int turn = 0;
    public static double catchChance = 0.00;

    public static Room currentRoom = null;
    public static List<Item> inventory = new LinkedList<>();

    private static Map<String, Boolean> flags = new HashMap<>();

    /**
     * Returns whether a flag is true or false; unset flags default to false
     * @param flag What flag to check
     * @return Whether the flag is set or not
     */
    public static Boolean getFlag(String flag) {
        return flags.getOrDefault(flag, false);
    }

    /**
     * Sets a gamestate flag and returns its previous value (false if there wasn't one)
     * @param flag What flag to set
     * @param value WHat to set it to
     * @return Previous flag state, or false if previously unset
     */
    public static Boolean setFlag(String flag, Boolean value) {
        Boolean previous = flags.put(flag, value);

        if (previous == null) {
            return false;
        } else {
            return previous;
        }
    }

    /**
     * Sets the specified gamestate flag to true
     * @param flag Which flag to set
     * @return Previous value or false if previously unset
     */
    public static Boolean setFlag(String flag) {
        return setFlag(flag, true);
    }
    
    /**
     * Returns a list of items in the player's inventory that match a given string
     * @param toMatch The matching string to test
     * @return A list of all items that match
     */
    public static List<Item> matchInventoryItems(String toMatch) {
        List<Item> matches = new LinkedList<>();

        inventory.forEach(item -> {
            if (item.matches(toMatch)) {
                matches.add(item);
            }
        });

        return matches;
    }

    /**
     * Returns a set of all the currently accessible Addressables matching toMatch
     * @param toMatch String to match to accessibles
     * @return A set of all the addressables that match
     */
    public static Set<Addressable> queryAccessableObjects(String toMatch) {
        Set<Addressable> matches = new HashSet<>();

        // match any items in the inventory
        matchInventoryItems(toMatch).forEach(item -> {
            matches.add(item);
        });

        // match anything in the current room
        if (currentRoom != null) {
            currentRoom.query(toMatch).forEach(obj -> {
                matches.add(obj);
            });
        }

        return matches;
    }
}
