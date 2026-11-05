package org.incontroll.addressables.items;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.incontroll.ActionResult;
import org.incontroll.GameState;
import org.incontroll.addressables.Addressable;
import org.incontroll.exceptions.DuplicateInitException;
import org.incontroll.interfaces.Pickupable;
import org.incontroll.interfaces.Usable;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Base class for simple items the player can find, pick up, use, etc.
 * Can be extended for complicated items that need to have personalized implementations for their use method
 * Item
 */
public class Item extends Addressable implements Usable, Pickupable {
    // maps from item ids to item objects
    // all items are initialized on startup and are singular objects
    private static Map<String, Item> items = new HashMap<>();

    // only to be used for unit testing
    @SuppressWarnings("unused")
    private static void uninitialize() {
        items = new HashMap<>();
    }

    // whether the item can be picked up into inventory
    @SuppressWarnings("FieldMayBeFinal")
    private boolean grabbable = true;

    // whether the item can be used from the ground
    @SuppressWarnings("FieldMayBeFinal")
    private boolean usableOnGround = false;

    // will only be used by makeItem()
    private Item(String id) {
        dialog.put("use-succeed", "You can't seem to figure out how to use the %s. ");
        dialog.put("use-fail", "You can't seem to figure out how to use the %s. ");
        dialog.put("pickup-succeed", "You pick up the %s. ");
        dialog.put("pickup-fail", "You can't manage to pick up the %s. ");
        dialog.put("in-room", "On the floor you see a %s. ");
        this.id = id;
    }

    // used by config loader to make each item once
    //  and add it to the static map without issues
    @JsonCreator
    @SuppressWarnings("unused")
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
     * Checks gamestate and item properties and returns whether the item is currently usable or not
     * @return True if usable, false if not
     */
    private boolean isCurrentlyUsable() {
        return (GameState.inventory.contains(this)) || (usableOnGround && GameState.currentRoom != null && GameState.currentRoom.contains(this));
    }

    /**
     * Uses the item if flag requirements are met, potentially updating game state
     * @return An action result containing information on whether the use succeeded and a message to player
     */
    @Override
    public ActionResult use() {
        executeActions("preUse");
        ActionResult ret = new ActionResult(false, getDialog("use-fail").orElse(""));
        
        if (isCurrentlyUsable() && verifyFlags("use")) {
            executeActions("use");
            ret = new ActionResult(true, getDialog("use-succeed").orElse(""));
        }

        executeActions("postUse");
        return ret;
    }

    /**
     * Puts the item into the player's inventory if allowed
     * Returns an ActionResult with a message to the player and a boolean field indicating whether the item was picked up or not
     * @return
     */
    @Override
    public ActionResult pickup() {
        executeActions("prePickup");
        ActionResult ret = new ActionResult(false, getDialog("pickup-fail").orElse(""));

        if (isGrabbable() && verifyFlags("pickup") && GameState.currentRoom != null && GameState.currentRoom.removeItem(this)) {
            executeActions("pickup");
            GameState.inventory.add(this);
            ret = new ActionResult(true, getDialog("pickup-succeed").orElse(""));
        }

        executeActions("postPickup");
        return ret;
    }

    /**
     * Returns whether the object can be picked up into inventory or not
     * @return True if it can, false if it cannot
     */
    public boolean isGrabbable() {
        return grabbable;
    }

    /**
     * Returns whether the object can be used from the ground
     * @return True if it can, false if it cannot
     */
    public boolean isUsableOnGround() {
        return usableOnGround;
    }
}
