package org.incontroll.addressables;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.incontroll.exceptions.DuplicateInitException;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class Item extends Addressable {
    // maps from item ids to item objects
    // all items are initialized on startup and are singular objects
    private static Map<String, Item> items = new HashMap<>();

    // will only be used by makeItem()
    private Item(String id) {
        this.id = id;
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
}
