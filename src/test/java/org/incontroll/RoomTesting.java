package org.incontroll;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNotSame;

import org.incontroll.addressables.rooms.Room;
import org.junit.Before;
import org.junit.Test;

public class RoomTesting {
    @Before
    public void setupConfig() {
        ConfigLoader.loadConfig();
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
    }

    
}
