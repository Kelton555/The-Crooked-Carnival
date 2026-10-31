package org.incontroll;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.incontroll.addressables.rooms.Room;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class CombinedTesting {
    @Before
    public void setupConfig() {
        ConfigLoader.loadConfig();
    }

    @After 
    public void uninitializeConfig() {
        ConfigLoader.unloadConfig();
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

        // assert that example item times used == 1
        assertTrue(GameState.getFlag("example-item-times-used").equals(1));

        // move into room 1
        assertTrue(ActionParser.parseInput("go s").contains("You enter the"));

        // toggle the switch, it should work
        assertTrue(ActionParser.parseInput("use switch").contains("You toggle the"));

        // and now it shouldn't work
        assertTrue(ActionParser.parseInput("use switch").contains("You can't seem to toggle"));

        // use example item 1 again
        assertTrue(ActionParser.parseInput("use item").contains("Trying to use the example item"));

        // and times used should now be 2
        assertTrue(GameState.getFlag("example-item-times-used").equals(2));
    }

    @Test 
    public void ifFlagActions() {
        GameState.currentRoom = Room.getRoomById("example-room-1").orElse(null);

        assertNotNull(GameState.currentRoom);

        // assert that the flags don't exist yet
        assertFalse(GameState.getFlagBool("pre-ominous-pulls"));
        assertFalse(GameState.getFlagBool("extra-ominous-pulls"));

        // check that the switch is counting pre-pulls and not post-pulls
        ActionParser.parseInput("use switch");
        assertTrue(GameState.getFlag("pre-ominous-pulls").equals(1));
        assertFalse(GameState.getFlagBool("extra-ominous-pulls"));

        ActionParser.parseInput("use switch");
        assertTrue(GameState.getFlag("pre-ominous-pulls").equals(2));
        assertFalse(GameState.getFlagBool("extra-ominous-pulls"));

        // activate the switch using the example item, then pull it
        ActionParser.parseInput("go n");
        ActionParser.parseInput("take item");
        ActionParser.parseInput("use item");
        ActionParser.parseInput("go s");
        ActionParser.parseInput("use switch");

        // check that the switch counts post pulls and not pre-pulls
        ActionParser.parseInput("use switch");
        assertTrue(GameState.getFlag("pre-ominous-pulls").equals(2));
        assertTrue(GameState.getFlag("extra-ominous-pulls").equals(1));

        ActionParser.parseInput("use switch");
        assertTrue(GameState.getFlag("pre-ominous-pulls").equals(2));
        assertTrue(GameState.getFlag("extra-ominous-pulls").equals(2));
    }

    @Test 
    public void neighborFlagsToEnter() {
        GameState.currentRoom = Room.getRoomById("example-room-1").orElse(null);

        assertNotNull(GameState.currentRoom);
        
        // we enter room 2
        assertTrue(ActionParser.parseInput("go n").contains("You enter the"));
        
        // check that the way back is closed
        assertTrue(ActionParser.parseInput("x").contains("You have a feeling that an opening may appear"));

        // try to go back; it fails
        assertTrue(ActionParser.parseInput("go s").contains("There's no way you can get through"));

        // grab the item and use it
        ActionParser.parseInput("pickup item");
        ActionParser.parseInput("use item");

        // going back now works
        assertTrue(ActionParser.parseInput("go s").contains("You enter the"));

    }

    @Test 
    public void enteringTheVault() {
        GameState.currentRoom = Room.getRoomById("example-room-1").orElse(null);

        assertNotNull(GameState.currentRoom);

        // enter room 2
        ActionParser.parseInput("go n");

        // make sure that we can't enter the vault
        assertTrue(ActionParser.parseInput("x").contains("There's a locked door to the north"));
        assertTrue(ActionParser.parseInput("go n").contains("it doesn't budge"));

        // take actions to unlock vault
        ActionParser.parseInput("take item");
        ActionParser.parseInput("use item");
        ActionParser.parseInput("go s");
        ActionParser.parseInput("use switch");
        ActionParser.parseInput("go n");
        
        // now make sure vault is open and we can enter
        assertTrue(ActionParser.parseInput("x").contains("There's an unlocked door to the north"));
        assertTrue(ActionParser.parseInput("go n").contains("you notice vast displays of wealth adorning every"));    
    }
}
