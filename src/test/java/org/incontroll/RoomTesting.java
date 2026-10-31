package org.incontroll;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;
import static org.junit.Assert.assertTrue;

import org.incontroll.addressables.rooms.Room;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class RoomTesting {
    @Before
    public void setupConfig() {
        ConfigLoader.loadConfig();
    }

    @After 
    public void uninitializeConfig() {
        ConfigLoader.unloadConfig();
    }

    @Test 
    public void movementTest() {
        Room example1 = Room.getRoomById("example-room-1").orElse(null);

        assertNotNull(example1);
        GameState.currentRoom = example1;

        // simulate the player trying to walk
        ActionParser.parseInput("Walk north");

        // we should have moved
        assertNotSame(example1, GameState.currentRoom);

        // also, the entry actions should run for example room 2
        assertTrue(GameState.getFlagBool("example-room-2-entered"));

        // now examine the room
        GameState.currentRoom.examine();

        // and assert that the flag got set
        assertTrue(GameState.getFlagBool("example-room-2-examined"));
    }
}
