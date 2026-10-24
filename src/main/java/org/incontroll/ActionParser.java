package org.incontroll;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.incontroll.addressables.Addressable;
import org.incontroll.addressables.items.Item;
import org.incontroll.addressables.rooms.Room;
import org.incontroll.exceptions.DuplicateInitException;

import com.fasterxml.jackson.annotation.JsonAnySetter;

/**
 * This class takes the user's input, parses it, and executes it.
 * ActionParser
 */
public class ActionParser {
    // aliases for different verb actions used in parsing user input
    //   keys are various words that map to the internal action name (which maps to itself)
    private static Map<String, String> aliases = new HashMap<>();

    private static ActionParser singleton = null;
    // private constructor for a singleton, only to be called on startup by config loader
    private ActionParser() {
        if (singleton != null) {
            throw new DuplicateInitException("ActionParser initialized twice!");
        }

        singleton = this;
    }

    // private setter used to set aliases for verbs using config
    @JsonAnySetter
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
        // executing an action generally increments the turn count
        //   turn-free actions can simply decrement before returning
        GameState.turn++;

        // the if-elseif-elseif-elseif-... chain. nothing rivals the value of the if-elseif-elseif-elseif-... chain
        // anyone with better ideas feel free to implement or scream real loud

        // TODO: some of this could probably go in config
        // TODO: this really needs to be cleaned up
        if (action.equals("examine")) {
            return noun.examine();
        } else if (action.equals("walk")) {
            if (noun instanceof Room) {
                GameState.currentRoom = (Room) noun;

                StringBuilder sb = new StringBuilder();
                sb.append(String.format(noun.getDialog("enter").orElse("You enter the %s."), noun.getName().toLowerCase()));
                sb.append("\n\n");
                sb.append(noun.examine());

                return sb.toString();
            } else {
                return String.format("You started approaching the %s but decided against it and just went back to where you were.", noun.getName());
            }
        } else if (action.equals("help")) {
            // TODO: add help
            GameState.turn--;
            return "Help does not yet exist.";
        } else if (action.equals("talk")) {
            // TODO: add talk
            GameState.turn--;
            return "You do not yet have a mouth.";
        } else if (action.equals("pickup")) {
            if (noun instanceof Item) {
                if (((Item) noun).isGrabbable()) {
                    if (GameState.currentRoom != null) {
                        if (GameState.currentRoom.removeItem((Item) noun)) {
                            GameState.inventory.add((Item) noun);
                            return noun.getDialog("pickup").orElse(String.format("You pick up the %s.", noun.getName()));
                        } else {
                            return noun.getDialog("pickup-fail").orElse(String.format("You can't manage to pick up the %s.", noun.getName()));
                        }
                    }
                } else {
                    return noun.getDialog("pickup-fail").orElse(String.format("You can't manage to pick up the %s.", noun.getName()));
                }
            } else {
                return "You cannot take that with you.";
            }
        } else if (action.equals("use")) {
            if (noun instanceof Item && GameState.inventory.contains((Item) noun)) {
                return ((Item) noun).use();
            }
        }

        GameState.turn--;
        return "{ACTION NOT HANDLED, INFORM DEVS}";
    }

    /**
     * Parses the user's input, executes actions (updating game state) 
     *    and returns a string to print to console
     * @param userInput The user's inputted line, verbatim
     * @return A string that should be printed to console, created based on the user's action
     */
    public static String parseInput(String userInput) {
        Set<String> actions = new HashSet<>();
        Set<Addressable> nouns = new HashSet<>();

        for (String word: userInput.toLowerCase().split(" ")) {
            // first, check if the word is recognized as an action
            // if so, add that action to the set being taken
            if (aliases.containsKey(word)) {
                actions.add(aliases.get(word));
            } else {
                // otherwise check if it's in the inventory or the room
                GameState.matchInventoryItems(word).forEach(item -> {
                    nouns.add(item);
                });

                if (GameState.currentRoom != null) {
                    if (word.equals("room")) {
                        nouns.add(GameState.currentRoom);
                    }

                    GameState.currentRoom.query(word).forEach(obj -> {
                        nouns.add(obj);
                    });
                }
            }
        }

        // Now we can sanity check our results
        if (actions.size() != 1) {
            // who knows what the user wants
            // they're just like clients and customers
            return "I'm not sure what you want to do.";
        }

         if (nouns.size() > 1) {
            // again it's impossible to tell if there are multiple nouns
            return "I'm not sure what you're referring to.";
        }

        // but if there are 0 nouns, we can do some checking and add something if reasonable
        if (nouns.size() == 0) {
            if (actions.contains("examine") && GameState.currentRoom != null) {
                nouns.add(GameState.currentRoom);
            } else if (actions.contains("help")) {
                // just add something to get the later lines off our back
                // fine if it's null
                // TODO: clean this up
                nouns.add(GameState.currentRoom); 
            }
        }

        // finally, if we still have no noun, we exit
        if (nouns.size() != 1) {
            // again it's impossible to tell if there are multiple nouns
            return "I'm not sure what you're referring to.";
        }

        // If we had bad data, we've exited out
        // Now we can run a singular action based on a singular noun

        // TODO: this is ugly because i used sets; could be refactored to not use them
        for (String action: actions) {
            for (Addressable noun: nouns) {
                String returned = executeAction(action, noun);

                return "\nTurn " + GameState.turn + ":\n" + returned;
            }  
        }

        // real head scratcher if this ever gets reached
        return "{ERROR PARSING ACTION, INFORM DEVS}";
    }
}
