package org.incontroll;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.incontroll.exceptions.DuplicateInitException;

import com.fasterxml.jackson.annotation.JsonAnySetter;

/**
 * This class takes the user's input, parses it, and executes it.
 * ActionParser
 */
public class ActionParser {
    // aliases for different verb actions used in parsing user input
    private static Map<String, Set<String>> aliases = new HashMap<>();

    // filler words that should be ignored in user input
    private static Set<String> fillerWords = new HashSet<>();

    private static ActionParser singleton = null;
    // private constructor for a singleton, only to be called on startup by config loader
    private ActionParser() {
        if (singleton != null) {
            throw new DuplicateInitException("ActionParser initialized twice!");
        }

        singleton = this;
    }

    // private setter to set filler words using config
    @SuppressWarnings("unused") // is actually used by config
    private void setFillerWords(List<String> words) {
        words.forEach(word -> {
            fillerWords.add(word);
        });
    }

    // private setter used to set aliases for verbs using config
    @JsonAnySetter
    private void setAliases(String action, List<String> aliasList) {
        action = action.toLowerCase();

        Set<String> aliasSet = new HashSet<>();
        aliasList.forEach(alias -> {
            aliasSet.add(alias.toLowerCase());
        });

        aliases.put(action, aliasSet);
    }

    /**
     * Parses the user's input, executes actions (updating game state) 
     *    and returns a string to print to console
     * @param userInput The user's inputted line, verbatim
     * @return A string that should be printed to console, created based on the user's action
     */
    public static String parseInput(String userInput) {
        System.out.println("Parse input not implemented!");
        return userInput;
    }
}
