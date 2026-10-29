package org.incontroll.addressables.items;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.incontroll.addressables.Addressable;
import org.incontroll.exceptions.DuplicateInitException;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Base class for simple items the player can find, pick up, use, etc.
 * Can be extended for complicated items that need to have personalized implementations for their use method
 * Item
 */
public class Item extends Addressable {
    // maps from item ids to item objects
    // all items are initialized on startup and are singular objects
    private static Map<String, Item> items = new HashMap<>();

    // A list of lists; the sublists contain a string for action and
    //   following variables as parameters for that action
    // e.g. a sublist may be [ModifyCatchChance, 0.5]
    private List<List<Object>> actionsOnUse = new ArrayList<>();

    // whether the item can be picked up into inventory
    private boolean grabbable = true;

    // will only be used by makeItem()
    private Item(String id) {
        dialog.put("use", "You can't seem to figure out how to use the %s.");
        this.id = id;
    }

    // used by config loader
    @SuppressWarnings("unused")
    private void setActionsOnUse(List<List<Object>> actionList) {
        actionList.forEach(action -> {
            actionsOnUse.add(action);
        });
    }

    // used by config loader to make each item once
    //  and add it to the static map without issues
    @JsonCreator
    private static Item makeItem(@JsonProperty("id") String id) {
        id = id.toLowerCase();

        if (items.containsKey(id)) {
            throw new DuplicateInitException(String.format("Item id '%s' already registered!", id));
        }

        Item createdItem = new Item(id);
        items.put(id, createdItem);
        return createdItem;
    }

    /**
     * Gets a statically constructed item by its id
     * @param id The id of the desired item
     * @return An optional containing the item, or an empty optional if the id doesn't yield a result
     */
    public static Optional<Item> getItemById(String id) {
        if (items.containsKey(id)) {
            return Optional.of(items.get(id));
        } else {
            return Optional.empty();
        }
    }

    /**
     * Uses the item, potentially updating game state
     * @return A string directed to the player about the item usage
     */
    public String use() {
        boolean allSucceeded = true;

        // try to execute all the actions
        for (List<Object> action: actionsOnUse) {
            try {
                List<Class<?>> paramTypes = new LinkedList<>();
                List<Object> params = new LinkedList<>();

                // the list is a string of the method to call, then all the arguments
                // parse the argument types and the arguments themselves into separate lists
                for (int i = 1; i < action.size(); i++) {
                    paramTypes.add(action.get(i).getClass());
                    params.add(action.get(i));
                }

                // evil reflection jank
                // these methods require raw arrays, so our data is converted to those
                Method toCall = ItemActions.class.getMethod((String) action.get(0), paramTypes.toArray(new Class<?>[0]));
                // also methods need to be enacted on an object, so ItemActions has a singleton
                Object result = toCall.invoke(ItemActions.getSingleton(), params.toArray());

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
        
        // TODO: debug log if allSucceeded is false

        return String.format(dialog.get("use"), name);
    }

    /**
     * Returns whether the object can be picked up into inventory or not
     * @return True if it can, false if it cannot
     */
    public boolean isGrabbable() {
        return grabbable;
    }
}
