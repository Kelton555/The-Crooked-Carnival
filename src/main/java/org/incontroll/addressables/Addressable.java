package org.incontroll.addressables;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
    protected Map<String, String> dialog = new HashMap<>();

    // a map from an action type to a list of lists of objects of actions to execute
    //   e.g. for an item {use: [[setFlag, used], [modifyCatchChance, -1]]}
    @JsonDeserialize 
    private Map<String, List<List<Object>>> actions = new HashMap<>();

    // a map from an action type to a list of strings referring to flags
    // these flags must hold truthful values (or be negated by ! prefix and hold untruthful values)
    // for an action to be allowed (under default implementation)
    @JsonDeserialize
    private Map<String, List<String>> requiredFlags = new HashMap<>();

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
     * Helper function to get an action method corresponding to the method name and parameters
     *  Preferentially returns a method with exactly matching parameter types; will return a method that takes
     *  base types if that's all it finds
     * Required because base functionality does not find methods with base class parameters when using derived classes
     * 
     * @param methodName Name of method to search for
     * @param parameters Parameter types to search for
     * @return
     */
    private static Method getActionMethod(String methodName, Class<?>[] parameters) throws NoSuchMethodException {
        Method[] list = AddressableActions.class.getMethods();

        Set<Method> candidates = new HashSet<>();

        // collect all potential candidates
        for (Method m: list) {
            if (m.getName().equals(methodName)) {
                Class<?>[] mParams = m.getParameterTypes();

                if (mParams.length == parameters.length) {
                    boolean valid = true;

                    for (int i = 0; i < mParams.length; i++) {
                        // if mParams[i] is not the same as or a super class of parameters[i]
                        //  then this is an invalid method
                        if (!(mParams[i].isAssignableFrom(parameters[i]))) {
                            valid = false;
                            break;
                        }
                    }

                    if (valid) {
                        candidates.add(m);
                    }
                }
            }
        }

        if (candidates.size() == 0) {
            // we found NOTHING!!!
            throw new NoSuchMethodException(String.format("Method '%s' doesn't exist", methodName));
        } else if (candidates.size() == 1) {
            // we found ONETHING!!!
            for (Method m: candidates) {
                return m;
            }
        } else {
            // oh crap we gotta try harder
            // let's match the method with the *most* exact parameter matcher
            // just randomly pick the first one if there's a tie

            int bestMatchingCount = -1;
            Method bestMatch = null;

            for (Method m: candidates) {
                int matches = 0;
                Class<?>[] mParams = m.getParameterTypes();

                for (int i = 0; i < mParams.length; i++) {
                    if (mParams[i] == parameters[i]) {
                        matches++;
                    }
                }

                if (matches > bestMatchingCount) {
                    bestMatchingCount = matches;
                    bestMatch = m;
                }
            }

            return bestMatch;
        }

        // not reached, but the parser's not smart enough for that
        return null;
    }

    /**
     * Executes all actions associated with a particular event type
     * @param actionSource The event type to execute actions with
     * @return True if all actions reported success, false if not
     */
    protected boolean executeActions(String actionSource) {
        boolean allSucceeded = true;

        List<List<Object>> toDoActions = actions.get(actionSource);

        if (toDoActions != null) {
            // try to execute all the actions
            for (List<Object> action: toDoActions) {
                try {
                    List<Class<?>> paramTypes = new LinkedList<>();
                    List<Object> params = new LinkedList<>();

                    // the list is a string of the method to call, then all the arguments
                    // parse the argument types and the arguments themselves into separate lists
                    for (int i = 1; i < action.size(); i++) {
                        paramTypes.add(action.get(i).getClass());
                        params.add(action.get(i));
                    }

                    String methodName = (String) action.get(0);
                    Class<?>[] methodParamTypes = paramTypes.toArray(new Class<?>[0]);

                    Method toCall = getActionMethod(methodName, methodParamTypes);

                    // also methods need to be enacted on an object, so ItemActions has a singleton
                    Object result = toCall.invoke(AddressableActions.getSingleton(), params.toArray());

                    // let's check the result
                    if (result instanceof Boolean) {
                        allSucceeded = allSucceeded && (Boolean) result;
                    }
                } catch (NoSuchMethodException e) {
                    allSucceeded = false;
                    // TODO: debug log
                } catch (IllegalAccessException | InvocationTargetException e) {
                    allSucceeded = false;
                    // TODO: debug log
                }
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
            return Optional.of(String.format(dialog.get(id), name));
        } else {
            return Optional.empty();
        }
    }

    /**
     * Returns a string telling the user what they gather from examining this object
     * @return A string that can be printed to the user
     */
    public String examine() {
        executeActions("examine");
        return String.format(dialog.get("examine"), name);
    }
}
