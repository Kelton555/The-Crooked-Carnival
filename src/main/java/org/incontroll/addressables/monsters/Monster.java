package org.incontroll.addressables.monsters;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import org.incontroll.ActionResult;
import org.incontroll.addressables.Addressable;
import org.incontroll.exceptions.DuplicateInitException;
import org.incontroll.interfaces.Talkable;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class Monster extends Addressable implements Talkable {
    protected static Map<String, Monster> monsters = new HashMap<>();

    // only to be used for unit testing
    @SuppressWarnings("unused")
    private static void uninitialize() {
        monsters = new HashMap<>();
    }

    // only to be called by makeMonster, used by config loader
    protected Monster(String id) {
        dialog.put("talk", "\"Hello, my name is %s. \"");
        dialog.put("in-room", "There's a %s in the room with you. ");
        this.id = id;
    }
    
    // used by config loader to make each monster once
    //  and add it to the static map without issues
    @JsonCreator
    @SuppressWarnings("unused")
    private static Monster makeMonster(@JsonProperty("id") String id) {
        id = id.toLowerCase();

        if (monsters.containsKey(id)) {
            throw new DuplicateInitException(String.format("Monster id '%s' already registered!", id));
        }

        Monster createdMonster = new Monster(id);
        monsters.put(id, createdMonster);
        return createdMonster;
    }

    /**
     * Gets a statically constructed monster by its id
     * @param id The id of the desired monster
     * @return An optional containing the monster, or an empty optional if the id doesn't yield a result
     */
    public static Optional<Monster> getMonsterById(String id) {
        if (monsters.containsKey(id)) {
            return Optional.of(monsters.get(id));
        } else {
            return Optional.empty();
        }
    }

    /**
     * Initiate conversation with the monster
     *   Provides a string response from the monster, e.g. 
     *     > "HEHEHEHE.... i am a GOBLIN!!!"
     *   Quotes should generally be included; output will be printed to a new line and quotes
     *     disambiguate that the monster is talking to the player
     * @return
     */
    @Override
    public ActionResult talk() {
        executeActions("preTalk");
        executeActions("talk");

        ActionResult ret = new ActionResult(true, this.getDialog("talk").orElse(""));

        executeActions("postTalk");
        return ret;
    }
}
