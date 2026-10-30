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

    private static Map<String, Object> flags = new HashMap<>();

    /**
     * Returns the value (object) associated with a flag
     * @param flag What flag to check
     * @return What the flag is set to, null if it's unset
     */
    public static Object getFlag(String flag) {
        return flags.getOrDefault(flag, null);
    }

    /**
     * Sets a gamestate flag and returns its previous value (null if there wasn't one)
     * @param flag What flag to set
     * @param value WHat to set it to
     * @return Previous flag state, or null if it was unset
     */
    public static Object setFlag(String flag, Object value) {
        return flags.put(flag, value);
    }

    /**
     * Coerces an object into true/false based on presence and/or boolean value
     * @param obj
     * @return
     */
    private static Boolean isTruthlike(Object obj) {
        if (obj == null) { // if null, not truthlike
            return false;
        } else if ((obj instanceof Boolean) && !((Boolean) obj)) { // if false, false
            return false;
        }

        return true; // otherwise true
    }

    /**
     * Returns whether a flag is truth-like (exists, not false, not null)
     * @param flag The flag to check
     * @return Whether the associated value is truth-like
     */
    public static Boolean getFlagBool(String flag) {
        return isTruthlike(getFlag(flag));
    }

    /**
     * Sets the specified gamestate flag to true
     * @param flag Which flag to set
     * @return If flag was previously set to a non-false/null value, returns true. Otherwise returns false
     */
    public static Boolean setFlag(String flag) {
        return isTruthlike(setFlag(flag, true)); // otherwise true
    }

    /**
     * Verifies that a list of flags all hold truth-like values, returning true if they do
     *   Truthfulness values can be negated by prefixing the flag with "!"
     * @param flags A list of string flags to check
     * @return True if all flags hold truth-like values, false if not
     */
    public static Boolean checkBoolFlags(List<String> flags) {
        if (flags == null) {
            return true;
        }

        for (String flag: flags) {
            boolean negate = flag.startsWith("!");
            
            // remove !
            if (negate) {
                flag = flag.substring(1);
            }

            boolean flagValue = getFlagBool(flag);

            if ((getFlagBool(flag) && negate) || (!getFlagBool(flag) && !negate)) {
                return false;
            }
        }

        return true;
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
