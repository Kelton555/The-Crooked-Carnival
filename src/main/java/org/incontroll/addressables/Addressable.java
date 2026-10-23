package org.incontroll.addressables;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

public abstract class Addressable {
    private String id;
    private String name;
    private Set<String> aliases;
    private Map<String, String> dialog;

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
}
