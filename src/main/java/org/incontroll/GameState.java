package org.incontroll;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.incontroll.addressables.Addressable;
import org.incontroll.addressables.items.Item;
import org.incontroll.addressables.rooms.Room;

public class GameState {
     // only to be used for unit testing
    @SuppressWarnings("unused")
    private static void uninitialize() {
        turn = 0;
        catchChance = 0.00;
        currentRoom = null;
        inventory = new LinkedList<>();
        flags = new HashMap<>();
        gameActive = true;
        gameOverMessage = null;
    }

    public static String gameOverMessage = null;

    // the actual class begins now
    public static int turn = 0;
    public static double catchChance = 0.00;
    public static boolean gameActive = true;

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
     *  If a flag starts with !, it's remove and the opposite truthfulness of the remaining flag is returned
     * (e.g. flag "!flag-name" returns the negation of the value in "flag-name")
     * @param flag The flag to check
     * @return Whether the associated value is truth-like
     */
    public static Boolean getFlagBool(String flag) {
        boolean negate = false;
        if (flag.startsWith("!")) {
            negate = true;
            flag = flag.substring(1);
        }

        return negate ^ isTruthlike(getFlag(flag));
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
     * Increments an integer flag by 1; sets an unset flag to 1; returns false and does nothing to a
     * pre-set non-integer flag
     * @param flag Flag to increment
     * @return True if successfully incremented, false otherwise
     */
    public static Boolean incrementFlag(String flag) {
        Object value = getFlag(flag);
        if (value == null) {
            setFlag(flag, 1);
            return true;
        } else if (value instanceof Integer) {
            setFlag(flag, (Integer) value + 1);
            return true;
        } else {
            DebugLogger.warn(String.format("IncrementFlag called on non-integer, non-null flag \"%s\"", flag));
            return false;
        }
    }

    /**
     * Checks a flag against the provided value, returning true ifi they are equal
     * Flag can be negated by prefixing with an exclamation point
     * @param flag Flag to check
     * @param value Value to check
     * @return True if flag value = provided value, false otherwise
     */
    public static Boolean flagEqualTo(String flag, Object value) {
        boolean negate = false;
        if (flag.startsWith("!")) {
            negate = true;
            flag = flag.substring(1);
        }
        return negate ^ Objects.equals(getFlag(flag), value);
    }
    /**
     * Adds a specified Double value to the value present at a flag
     *   Sets an unset flag to the provided value; only works on set flags containing doubles
     * @param flag Flag to add to
     * @param amount Amount to add (can be negative)
     * @return True on successful modification of a flag, false if flag wasn't modified (was a non-double set flag)
     */
    public static Boolean addToFlag(String flag, Double amount) {
        Object value = getFlag(flag);
        if (value == null) {
            setFlag(flag, amount);
            return true;
        } else if (value instanceof Double) {
            setFlag(flag, (Double) value + amount);
            return true;
        } else {
            DebugLogger.warn(String.format("AddToFlag called on non-double, non-null flag \"%s\"", flag));
            return false;
        }
    }

    /**
     * Verifies that a list of flags all hold truth-like values, returning true if they do
     * Each object in the flags parameter can be either a String or a list of a String and a value to check if the flag is equal to
     *   Truthfulness values can be negated by prefixing the flag with "!"
     * @param flags A list of string flags or flag+value pairs to check
     * @return True if all flags hold truth-like values, false if not
     */
    public static Boolean checkBoolFlags(List<? extends Object> flagsList) {
        if (flagsList == null) {
            return true;
        }

        for (Object flagHolder: flagsList) {
            if (flagHolder instanceof String) {
                if (!getFlagBool((String) flagHolder)) {
                    return false;
                }
            } else if (flagHolder instanceof List<?> && ((List<?>) flagHolder).size() > 1) {
                List<?> flagValuePair = (List<?>) flagHolder;

                if (flagValuePair.get(0) instanceof String && flagValuePair.get(1) instanceof Object) {
                    if (!flagEqualTo((String) flagValuePair.get(0), flagValuePair.get(1))) {
                        return false;
                    }
                }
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
