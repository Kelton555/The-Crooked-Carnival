package org.incontroll;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.incontroll.addressables.rooms.Room;
import org.junit.Before;
import org.junit.Test;

public class CombinedTesting {
    @Before
    public void setupConfig() {
        ConfigLoader.loadConfig();
    }

    @Test 
    public void switchToggling() {
        GameState.currentRoom = Room.getRoomById("example-room-1").orElse(null);

        assertNotNull(GameState.currentRoom);

        // test the switch, it should fail
        assertTrue(ActionParser.parseInput("use switch").contains("You can't seem to toggle"));

        // move into room 2
        assertTrue(ActionParser.parseInput("go n").contains("You enter the"));

        // take example item 1
        assertTrue(ActionParser.parseInput("take item").contains("You pick up the"));

        // use example item 1
        assertTrue(ActionParser.parseInput("use item").contains("Trying to use the example item"));

        // move into room 1
        assertTrue(ActionParser.parseInput("go s").contains("You enter the"));

        // toggle the switch, it should work
        assertTrue(ActionParser.parseInput("use switch").contains("You toggle the"));

        // and now it shouldn't work
        assertTrue(ActionParser.parseInput("use switch").contains("You can't seem to toggle"));

    }
}
