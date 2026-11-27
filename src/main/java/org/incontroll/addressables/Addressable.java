package org.incontroll.addressables;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import org.incontroll.DebugLogger;
import org.incontroll.GameState;

import tools.jackson.databind.annotation.JsonDeserialize;

/**
 * Abstract class denoting objects that can be addressed by the user (i.e. rooms, items, monsters)
 * Essentially 'nouns'
 * Addressable
 */
public abstract class Addressable {
    protected String id;
    protected String name;
    protected Set<String> aliases = new HashSet<>();
    protected Map<String, Object> dialog = new HashMap<>();

    // a map from an action type to a list of lists of objects of actions to execute
    //   e.g. for an item {use: [[setFlag, used], [modifyCatchChance, -1]]}
    @JsonDeserialize 
    @SuppressWarnings("FieldMayBeFinal")
    private Map<String, List<List<Object>>> actions = new HashMap<>();

    // a map from an action type to a list of strings referring to flags
    // these flags must hold truthful values (or be negated by ! prefix and hold untruthful values)
    // for an action to be allowed (under default implementation)
    @JsonDeserialize
    @SuppressWarnings("FieldMayBeFinal")
    protected Map<String, List<String>> requiredFlags = new HashMap<>();

    // custom action aliases for a specific object
    @SuppressWarnings("FieldMayBeFinal")
    protected Map<String, String> customActionAliases = new HashMap<>();

    // a list of lists of flags to check
    // if any of the lists pass, the addressable is mentionable
    // if all fail, it is not mentionable
    // inside each sublist can be thought of as AND, all lists can be thought of as ORs for each other
    @JsonDeserialize 
    @SuppressWarnings("FieldMayBeFinal")
    protected List<List<String>> mentionableFlags = new ArrayList<>();

    // a list of lists of flags to check
    // if any of the lists pass, the addressable is mentionable
    // if all fail, it is not mentionable
    // inside each sublist can be thought of as AND, all lists can be thought of as ORs for each other
    @JsonDeserialize 
    @SuppressWarnings("FieldMayBeFinal")
    protected List<List<String>> hiddenFlags = new ArrayList<>();

    // used by config loader
    @SuppressWarnings("unused")
    private void setCustomActionAliases(Map<String, List<String>> customActionMap) {
        customActionMap.forEach((action, aliasList) -> {
            String lAction = action.toLowerCase();
            customActionAliases.put(lAction, lAction);

            aliasList.forEach(alias -> {
                customActionAliases.put(alias.toLowerCase(), lAction);
            });
        });
    }

    // used by config loader internally; sets up default values
    protected Addressable() {
        dialog.put("examine", "There's nothing special about the %s. ");
    }

    // Used by config loader internally
    protected void setAliases(List<String> aliasList) {
        aliasList.forEach(alias -> {
            aliases.add(alias.toLowerCase());
        });
    }

    // Also used by config loader internally
    protected void setDialog(Map<String, Object> dialogMap) {
        dialogMap.forEach((key, value) -> {
            dialog.put(key, value);
        });
    }

    /**
     * Executes all actions associated with a particular event type
     * @param actionSource The event type to execute actions with
     * @return True if all actions reported success, false if not
     */
    protected boolean executeActions(String actionSource) {
        List<List<Object>> toDoActions = actions.get(actionSource);
        
        return executeActions(toDoActions);
    }

    /**
     * Executes all actions in the provided list of actions (each internal list starts with action name and follows with parameters)
     * @param actionsList A list of actions to execute 
     * @return True if all actions returned true, false if at least one didn't
     */
    protected boolean executeActions(List<List<Object>> actionsList) {
        boolean allSucceeded = true;

        if (actionsList != null) {
            // try to execute all the actions
            for (List<Object> action: actionsList) {
                // DO NOT CHANGE THE ORDER HERE IT WILL SHORT CIRCUIT AND CAUSE UNEXPECTED BEHAVIOR
                allSucceeded = AddressableActions.executeAction(action) && allSucceeded;
            }
        }

        return allSucceeded;
    }

    /**
     * Verifies that the flags required for a specific action to proceed are met
     *  Returns true if the action is good to proceed, false if a flag prevents it
     * @param action Action to check (e.g. "use")
     * @return True if the action can proceed, false if flags should prevent it
     */
    protected boolean verifyFlags(String action) {
        return GameState.checkBoolFlags(requiredFlags.get(action));
    }

    /**
     * Returns true if this addressable is mentionable by the player
     *  This is based on the mentionableFlags list of lists of flags in the addressable
     * @return True if the object can be mentioned by the player, false if it cannot
     */
    public boolean isMentionable() {
        if (mentionableFlags.isEmpty()) {
            return true; // mentionable if it's not explicitly restricted
        } else {
            // if any of the lists pass, it's mentionable
            for (List<String> flagList : mentionableFlags) {
                if (GameState.checkBoolFlags(flagList)) {
                    return true;
                }
            }

            // if all fail, it's unmentionable
            return false;
        }
    }

    /**
     * Returns false if this addressable should be printed in a room examine printout
     *  e.g. this is true if the addressable is hidden from the player's view
     *  This is not synonymous with mentionability; visible items can be unmentionable, hidden items can be mentionable
     * Based on the hiddenFlags list of string lists in the addressable
     * @return
     */
    public boolean isHidden() {
        if (hiddenFlags.isEmpty()) {
            return false; // visible if it's not explicitly restricted
        } else {
            // if any of the lists pass, it's hidden
            for (List<String> flagList : hiddenFlags) {
                if (GameState.checkBoolFlags(flagList)) {
                    return true;
                }
            }

            // if all fail, it's visible
            return false;
        }
    }

    /**
     * Gets the addressable's ID
     * @return String id
     */
    public String getId() {
        return id;
    }

    /**
     * Gets the addressable's name
     * @return String name
     */
    public String getName() {
        return name;
    }

    /**
     * Determines if this addressable matches a specific term
     * @param term The string term to match against (e.g. a name/descriptor)
     * @return True if this object matches (i.e. should be selected by the action parser), false if not
     */
    public boolean matches(String term) {
        return (term.equalsIgnoreCase(name) || aliases.contains(term.toLowerCase()));
    }

    /**
     * Gets a particular piece of dialog for this addressable by id
     * @param id The id of the dialog to get (e.g. 'examine' or 'use')
     * @return An optional containing a string to print as dialog. If no dialog with the given id exists, the optional is empty.
     */
    @SuppressWarnings("unchecked") // comment this out when making changes; only the specially commented line should have a warning
    public Optional<String> getDialog(String id) {
        if (dialog.containsKey(id)) {
            Object value = dialog.get(id);
            String selectedDialog = "";

            if (value instanceof String) {
                selectedDialog = (String) value;
            } else if (value instanceof List<?>) { 
                // value is a List<List<Object>>, where List<Object>[0] = List<String> (flags), List<Object>[1] = String (dialog)
                for (Object subValue: (List<?>) value) {
                    if (subValue instanceof List<?>) {
                        try {
                            // at this point i'm just assuming that we've passed enough checks that it's good
                            // we'll catch an error if it's thrown (this is the line that should have a warning)
                            if (GameState.checkBoolFlags((List<String>) ((List<?>) subValue).get(0))) {
                                // i.e. this dialog is valid to display based on flags
                                selectedDialog = (String) ((List<?>) subValue).get(1);
                                break; // we found our dialog we're done
                            }
                        } catch (IndexOutOfBoundsException | ClassCastException e) {
                            DebugLogger.error(
                                String.format("Error getting dialog id \"%s\" for addressable id \"%s\"",
                                    id, this.id
                                ));
                        }
                    }
                }
            }

            return Optional.of(String.format(selectedDialog, name));
        } else {
            return Optional.empty();
        }
    }

    /**
     * Returns a string telling the user what they gather from examining this object
     * @return A string that can be printed to the user
     */
    public String examine() {
        executeActions("preExamine");
        executeActions("examine");
        String rString = getDialog("examine").orElse("");
        executeActions("postExamine");
        return rString;
    }

    /**
     * Attempts to coerce a word into an action contained in this object's custom action aliases
     * @return An optional containing either a String action or nothing
     */
    public Optional<String> getActionFromAlias(String potentialAlias) {
        if (customActionAliases.containsKey(potentialAlias)) {
            return Optional.of(customActionAliases.get(potentialAlias));
        } else {
            return Optional.empty();
        }
    }
}
