package org.incontroll.addressables.rooms;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.incontroll.ActionResult;
import org.incontroll.GameState;
import org.incontroll.addressables.Addressable;
import org.incontroll.addressables.items.Item;
import org.incontroll.addressables.monsters.Monster;
import org.incontroll.exceptions.DuplicateInitException;
import org.incontroll.interfaces.Enterable;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import tools.jackson.databind.annotation.JsonDeserialize;

public class Room extends Addressable implements Enterable {
    private static Map<String, Room> rooms = new HashMap<>();

    @SuppressWarnings("FieldMayBeFinal")
    private List<Item> items = new LinkedList<>();
    @SuppressWarnings("FieldMayBeFinal")
    private List<Monster> monsters = new LinkedList<>();

    // special internal class is used to store relevant information
    // description is text to be printed to tell the user 
    @JsonDeserialize 
    @SuppressWarnings("FieldMayBeFinal")
    private List<Neighbor> neighbors = new LinkedList<>();
    public static class Neighbor extends Addressable implements Enterable {
        public Neighbor() {
            dialog.put("enter-succeed", "You enter the %s. ");
            dialog.put("enter-fail", "You fail to enter the %s. ");
        }

        public boolean hideIfInaccessible = false;

        public boolean canEnter() {
            return verifyFlags("enterRoom");
        }

        public String getExamineText() {
            if (getDialog("inaccessible-text").isEmpty()) {
                return getDialog("accessible-text").orElse("");
            }

            if (canEnter()) {
                return getDialog("accessible-text").orElse("");
            } else {
                return getDialog("inaccessible-text").orElse("");
            }
        }

        @Override 
        public ActionResult enter() {
            executeActions("preEnterRoom");

            ActionResult ret = new ActionResult(false, getDialog("enter-fail").orElse(""));
            if (canEnter()) {                
                Room ref = Room.getRoomById(id).orElse(null);
                executeActions("enterRoom");
                ret = ref.enter();
            }

            executeActions("postEnterRoom");
            return ret;
        }
    }

    // only for use in unit testing
    @SuppressWarnings("unused")
    private static void uninitialize() {
        rooms = new HashMap<>();
    }

    // only used in makeRoom()
    private Room(String id) {
        dialog.put("enter-succeed", "You enter the %s. ");
        dialog.put("enter-fail", "You fail to enter the %s. ");
        this.id = id;
    }

    // used by config loader
    @SuppressWarnings("unused")
    private void setItems(List<String> itemIds) {
        itemIds.forEach(iId -> {
            Item.getItemById(iId).ifPresent(item -> {
                items.add(item);
            });
        });
    }

    // also used by config loader
    @SuppressWarnings("unused")
    private void setMonsters(List<String> monsterIds) {
        monsterIds.forEach(mId -> {
            Monster.getMonsterById(mId).ifPresent(monster -> {
                monsters.add(monster);
            });
        });
    }

    // used by config loader to make each room once
    //  and add it to the static map without issues
    @JsonCreator
    @SuppressWarnings("unused")
    private static Room makeRoom(@JsonProperty("id") String id) {
        id = id.toLowerCase();

        if (rooms.containsKey(id)) {
            throw new DuplicateInitException(String.format("Room id '%s' already registered!", id));
        }

        Room createdRoom = new Room(id);
        rooms.put(id, createdRoom);
        return createdRoom;
    }

    /**
     * Gets a statically constructed room by its id
     * @param id The id of the desired room
     * @return An optional containing the room, or an empty optional if the id doesn't yield a result
     */
    public static Optional<Room> getRoomById(String id) {
        if (rooms.containsKey(id)) {
            return Optional.of(rooms.get(id));
        } else {
            return Optional.empty();
        }
    }

    /**
     * Queries the contents of this room and returns Addressable objects
     *   matching the provided term
     * @param matchTerm the term to match (the 'noun')
     * @return A list of Addressables that match the provided term
     */
    public List<Addressable> query(String matchTerm) {
        List<Addressable> matches = new LinkedList<>();

        // check our neighboring rooms
        for (Neighbor n: neighbors) {
            if (n.matches(matchTerm)) {
                // the player can only mention a neighbor if it's 'visible when inaccessible'
                // or is enterable
                if (!n.hideIfInaccessible || n.canEnter()) {
                    matches.add(n);
                }
            }
        }

        // check the contained items
        for (Item it: items) {
            if (it.matches(matchTerm)) {
                matches.add(it);
            }
        }

        // check our monsters
        for (Monster m: monsters) {
            if (m.matches(matchTerm)) {
                matches.add(m);
            }
        }

        // hand back the result
        return matches;
    }

    /**
     * Determines if the given object is contained strictly within the room
     *  (i.e. inside the room itself, not in the player's inventory who is in the room)
     * @param obj Object to check for
     * @return True if in the room, false if not
     */
    public boolean contains(Addressable obj) {
        if (obj instanceof Item) {
            return items.contains((Item) obj);
        } else if (obj instanceof Monster) {
            return monsters.contains((Monster) obj);
        } else if (obj instanceof Neighbor) {
            return neighbors.contains((Neighbor)obj);
        }

        return false;
    }

    /**
     * Enters this room, setting it to the current room
     * Can be overridden for more complicated 
     * @return A string printed to the player upon entering
     */
    @Override 
    public ActionResult enter() {
        executeActions("preEnterRoom");

        ActionResult ret = new ActionResult(false, getDialog("enter-fail").orElse(""));
        if (verifyFlags("enterRoom")) {
            executeActions("enterRoom");

            GameState.currentRoom = this;
            ret = new ActionResult(true, getDialog("enter-succeed").orElse(""));
        }

        executeActions("postEnterRoom");
        return ret;
    }

    @Override 
    public String examine() {
        executeActions("preExamine");
        executeActions("examine");

        StringBuilder sb = new StringBuilder();

        getDialog("examine").ifPresent(text -> {
            sb.append(text);
        });

        neighbors.forEach(neighbor -> {
            if (!neighbor.isHidden()) {
                sb.append(neighbor.getExamineText());
            }
        });

        monsters.forEach(monster -> {
            if (!monster.isHidden()) {
                sb.append(monster.getDialog("in-room").orElse(""));
            }
        });

        items.forEach(item -> {
            if (!item.isHidden()) {
                sb.append(item.getDialog("in-room").orElse(""));
            }
        });

        executeActions("postExamine");

        return sb.toString();
    }

    /**
     * Removes the provided item from this room if in it
     * @param toRemove Item to remove
     * @return True if removed, false if wasn't present
     */
    public boolean removeItem(Item toRemove) {
        return items.remove(toRemove);
    }
}
