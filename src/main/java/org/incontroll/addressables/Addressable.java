package org.incontroll.addressables;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Abstract class denoting objects that can be addressed by the user (i.e. rooms, items, monsters)
 * Essentially 'nouns'
 * Addressable
 */
public abstract class Addressable {
    protected String id;
    protected String name;
    protected Set<String> aliases = new HashSet<>();
    protected Map<String, String> dialog = new HashMap<>();

    // used by config loader internally; sets up default values
    protected Addressable() {
        dialog.put("examine", "There's nothing special about the %s.");
    }

    // Used by config loader internally
    protected void setAliases(List<String> aliasList) {
        aliasList.forEach(alias -> {
            aliases.add(alias.toLowerCase());
        });
    }

    // Also used by config loader internally
    protected void setDialog(Map<String, String> dialogMap) {
        dialogMap.forEach((key, value) -> {
            dialog.put(key, value);
        });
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
    public Optional<String> getDialog(String id) {
        if (dialog.containsKey(id)) {
            return Optional.of(dialog.get(id));
        } else {
            return Optional.empty();
        }
    }

    /**
     * Returns a string telling the user what they gather from examining this object
     * @return A string that can be printed to the user
     */
    public String examine() {
        return String.format(dialog.get("examine"), name);
    }
}
