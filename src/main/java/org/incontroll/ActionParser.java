package org.incontroll;

import java.lang.reflect.InvocationTargetException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.incontroll.addressables.Addressable;
import org.incontroll.addressables.items.Item;
import org.incontroll.exceptions.DuplicateInitException;
import org.incontroll.interfaces.Enterable;
import org.incontroll.interfaces.Pickupable;
import org.incontroll.interfaces.Talkable;
import org.incontroll.interfaces.Usable;

import com.fasterxml.jackson.annotation.JsonAnySetter;

/**
 * This class takes the user's input, parses it, and executes it.
 * ActionParser
 */
public class ActionParser {
    // aliases for different verb actions used in parsing user input
    //   keys are various words that map to the internal action name (which maps to itself)
    private static Map<String, String> aliases = new HashMap<>();

    private static final String ITEM_COLOR = "\u001B[31m"; // red
    private static final String INTERACTABLE_COLOR = "\u001B[32m"; // green
    private static final String ROOM_COLOR = "\u001B[34m"; // blue
    private static final String MONSTER_COLOR = "\u001B[35m"; // purple
    private static final String ACTION_COLOR = "\u001B[33m"; // yellow

    private static final String COLOR_RESET = "\u001B[0m";

    /**
     * Inputs a string with formatting codes like "<?ITEM>" and returns
     * the string with those codes replaced with formatting characters
     * @param toAdd String to add formatting characters to
     * @return String with formatting characters replacing the readable codes
     */
    public static String addColorCodes(String toAdd) {
        return toAdd.replace("<?ITEM>",ITEM_COLOR)
            .replace("<?INTERACT>", INTERACTABLE_COLOR)
            .replace("<?ROOM>", ROOM_COLOR)
            .replace("<?MONSTER>", MONSTER_COLOR)
            .replace("<?END>", COLOR_RESET)
            .replace("<?ACTION>", ACTION_COLOR);
    }

    // dialog for the help message
    private static final String HELP_DIALOG = 
    "Help menu:\n"
    + "Your goal is to escape the carnival.\n"
    + "\n"
    + "At any point, you may attempt to take these actions:\n"
    + "  1. Examine (\"x\" is an alias)\n"
    + "    You can examine anything visible to you; examining without specifying an object will examine your current room\n"
    + "  2. Walk\n"
    + "    You can walk to another neighboring room\n"
    + "  3. Pick up\n"
    + "    You can attempt to pick up an item in the current room\n"
    + "  4. Use\n"
    + "    You can attempt to use an item in your inventory or in the current room\n"
    + "  5. Talk\n"
    + "    You can talk to something in the current room\n"
    + "  6. Inventory (\"e\" is an alias)\n"
    + "    You can see the items currently in your inventory\n"
    + "  7. Help\n"
    + "    You can bring up this help message\n"
    + "  8. Quit game\n"
    + "    You can exit the game, quitting the program.\n"
    + "\n"
    + "Colored text is used to indicate specific elements you can interact with:\n"
    + "  <?ACTION>Yellow<?END> for specific actions you can take\n"
    + "  <?ITEM>Red<?END> for grabbable items\n"
    + "  <?INTERACT>Green<?END> for usable, but not grabbable, items\n"
    + "  <?ROOM>Blue<?END> for adjacent rooms\n"
    + "  <?MONSTER>Purple<?END> for monsters\n"
    + "\n"
    + "If your desired action cannot be understood, you will often be asked to clarify something. Restate your full message removing any ambiguity.";

    // used if conflicting or no action words are parsed in a given input
    private static final String DONT_KNOW_ACTION = "I'm not sure what you want to do.";

    // only for use for unit testing
    @SuppressWarnings("unused")
    private static void uninitialize() {
        aliases = new HashMap<>();
        singleton = null;
    }

    private static ActionParser singleton = null;
    // private constructor for a singleton, only to be called on startup by config loader
    @SuppressWarnings("unused")
    private ActionParser() {
        if (singleton != null) {
            throw new DuplicateInitException("ActionParser initialized twice!");
        }

        singleton = this;
    }

    // private setter used to set aliases for verbs using config
    @JsonAnySetter
    @SuppressWarnings("unused")
    private void setAliases(String action, List<String> aliasList) {
        String lAction = action.toLowerCase();
        aliases.put(lAction, lAction);

        aliasList.forEach(alias -> {
            aliases.put(alias.toLowerCase(), lAction);
        });
    }

    /**
     * Executes an action based on a verb + noun parsed from the user
     * @param action The verb word
     * @param noun The noun object
     * @return A string informing the user of the results
     */
    private static String executeAction(String action, Addressable noun) {
        DebugLogger.info(
            String.format("Executing action \"%s\" on addressable id \"%s\"",
            action, noun == null ? "[NULL]" : noun.getId()
        ));

        try {
            // finds a method named _action_{actionName} in this class with an Addressable parameter
            // calls it and returns the result as a string
            Object result = ActionParser.class.getDeclaredMethod("_action_"+action, Addressable.class)
            .invoke(singleton, noun);
            return (String) result;
        } catch (NoSuchMethodException e) {
            DebugLogger.error(String.format("Action \"%s\" invalid", action));
            return "{INVALID ACTION, INFORM DEVS}";
        } catch (IllegalAccessException | InvocationTargetException e) {
            DebugLogger.error(
                String.format("Exception running action \"%s\" on addressable id \"%s\"", 
                    action, noun == null ? "[NULL]" : noun.getId()
                ));
            return "{ERROR RUNNING ACTION, INFORM DEVS}";
        }
    }

    /**
     * Parses the user's input, executes actions (updating game state) 
     *    and returns a string to print to console
     * @param userInput The user's inputted line, verbatim
     * @return A string that should be printed to console, created based on the user's action
     */
    public static String parseInput(String userInput) {
        String action = null;
        Set<Addressable> nouns = new HashSet<>();
        Set<Addressable> confusingNouns = new HashSet<>();

        for (String word: userInput.toLowerCase().split(" ")) {
            // first, check if the word is recognized as an action
            // if so, add that action to the set being taken
            if (aliases.containsKey(word)) {
                String dAction = aliases.get(word);
                
                if (action == null) {
                    action = dAction;
                } else if (!dAction.equals(action)) {
                    // multiple different verbs in the same input
                    return DONT_KNOW_ACTION;
                }
            } else {
                // otherwise add any matching accessible objects to our noun set
                Set<Addressable> potentialObjects = GameState.queryAccessableObjects(word);
                // remove any objects that aren't mentionable
                potentialObjects.removeIf(obj -> {return !obj.isMentionable();});
                if (potentialObjects.size() > 1) {
                    // the point of this is for the player to be able to say "mirror key" and the game
                    // doesn't get confused on "key" referring to multiple keys
                    confusingNouns.addAll(potentialObjects);
                } else {
                    nouns.addAll(potentialObjects);
                }
            }
        }

        // only if we don't have any non-confusing nouns should we resort to the confusing ones
        // it should be noted that this guarantees the following sanity check to pass if any confusing
        // nouns were present
        if (nouns.isEmpty()) {
            nouns = confusingNouns;
        }

        // Now we can sanity check our results
        if (nouns.size() > 1) {
            // if there are multiple nouns, we can't know what the player wants for sure
            return "I'm confused which you're referring to.";
        }

        // if there's only one noun, we use that
        // otherwise, we use null
        Addressable noun = null;
        for (Addressable n: nouns) {
            noun = n;
            break;
        }

        // if the action is null, we'll reparse with custom action aliases for a found noun
        // or for the current room if there is no noun provided
        if (action == null) {
            Addressable aliasNoun = noun;

            if (aliasNoun == null) {
                aliasNoun = GameState.currentRoom;
            } 

            // re-parse the input looking for new action words
            // returns 'not sure' if multiple different actions are indicated
            for (String word : userInput.toLowerCase().split(" ")) {
                String newAction = aliasNoun.getActionFromAlias(word).orElse(action);
                if (action != null && !action.equals(newAction)) {
                    return DONT_KNOW_ACTION;
                }
                action = newAction;
            }

            // at the end, if the action is still null, we still don't know what to do
            if (action == null) {
                return DONT_KNOW_ACTION;
            }
        }

        // If we had noticeable bad data, we've exited out
        // Now we can run a singular action based on a singular noun

        String returned = executeAction(action, noun);
        returned = addColorCodes(returned);
        return "\nTurn " + GameState.turn + ":\n" + returned + COLOR_RESET;
    }

    // Each action has been separated into its own method called through reflection
    
    // method for examining things
    // should work for any addressable
    @SuppressWarnings("unused")
    private static String _action_examine(Addressable noun) {
        // examine with no arguments is interpreted as examining the current room
        if (noun == null) {
            noun = GameState.currentRoom;
        }

        if (noun == null) {
            return "You can't examine nothing!";
        } else {
            GameState.turn++;
            return noun.examine();
        }
    }

    // method for walking places
    // will consume a turn when any non-null addressable is passed in
    // only causes gameplay impact when the noun is a room
    @SuppressWarnings("unused")
    private static String _action_walk(Addressable noun) {
        if (noun == null) {
            return "Where do you want to go?";
        } else {
            GameState.turn++;

            if (noun instanceof Enterable) {
                return ((Enterable) noun).enter().message;
            } else {
                return String.format("You started approaching the %s but decided against it and just went back to where you were.", noun.getName());
            }
        }
    }

    // provides help message for the user
    // doesn't consume a turn; noun may be null
    @SuppressWarnings("unused")
    private static String _action_help(Addressable noun) {
        return HELP_DIALOG;
    }

    // lets the user talk to certain monsters
    // if noun is null, the player talks to themselves and eats a turn
    @SuppressWarnings("unused")
    private static String _action_talk(Addressable noun) {
        if (noun == null) {
            return "What do you want to speak to?";
        } else {
            GameState.turn++;

            if (noun instanceof Talkable) {
                StringBuilder sb = new StringBuilder();

                //sb.append(String.format("You speak to the %s:\n", noun.getName()));
                sb.append(((Talkable) noun).talk().message); // effective use of stringbuilder

                return sb.toString();
            } else if (noun instanceof Item) {
                return String.format("You talk to the %s. It doesn't seem to hear you.", noun.getName());
            } else {
                return "You talk to yourself.";
            }
        }
    }

    // lets the user pick up grabbable items in their vicinity
    // consumes a turn if it's an item, even if it can't be picked up
    // does not consume a turn if used on a non-item
    @SuppressWarnings("unused")
    private static String _action_pickup(Addressable noun) {
        if (noun == null) {
            return "What do you want to pick up?";
        } else {
            if (noun instanceof Pickupable) {
                GameState.turn++;

                return ((Pickupable) noun).pickup().message;
            } else {
                return String.format("You can't pick the %s up.", noun.getName());
            }
        }
    }

    // lets the player use an item
    @SuppressWarnings("unused")
    private static String _action_use(Addressable noun) {
        if (noun == null) {
            return "What do you want to use?";
        } else if (noun instanceof Usable) {
            GameState.turn++;
            return ((Usable) noun).use().message;
        } 

        return String.format("You cannot use the %s.", noun.getName());
    }

    // displays the player's current inventory
    // the noun may be null
    @SuppressWarnings("unused")
    private static String _action_inventory(Addressable noun) {
        if (GameState.inventory.isEmpty()) {
            return "You aren't holding anything.";
        } else {
            StringBuilder sb = new StringBuilder();

            sb.append("You are currently holding:\n");
            GameState.inventory.forEach(item -> {
                sb.append(" - ");
                sb.append(item.getName());
                sb.append("\n");
            });

            return sb.toString();
        }
    }
}
