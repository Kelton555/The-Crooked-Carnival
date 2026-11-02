package org.incontroll;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.incontroll.addressables.items.Item;
import org.incontroll.addressables.rooms.Room;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ItemTesting {
    @Before
    public void setupConfig() {
        ConfigLoader.loadConfig();
    }

    @After 
    public void uninitializeConfig() {
        ConfigLoader.unloadConfig();
    }

    @Test
    public void exampleItemConfigTests() {
        Item exampleItem = Item.getItemById("example-item").orElse(null);

        // the example item should exist
        assertNotNull(exampleItem);
        
        // the example item should match "Example", "iTEM", "exampLE ITEM"
        assertTrue(exampleItem.matches("Example"));
        assertTrue(exampleItem.matches("iTEM"));
        assertTrue(exampleItem.matches("exampLE ITEM"));

        // the example item should not match "TEST", "examle"
        assertFalse(exampleItem.matches("TEST"));
        assertFalse(exampleItem.matches("examle"));

        // verify that dialog is properly overridden in the example item
        assertEquals(exampleItem.getDialog("examine").orElse("INVALID"), "You examine the example item. It's not very interesting.");
        assertEquals(exampleItem.getDialog("use-succeed").orElse("INVALID"), "Trying to use the example item only ends up making you an example.");
    }

    @Test 
    public void ItemActions() {
        Item exampleItem = Item.getItemById("example-item").orElse(null);

        assertNotNull(exampleItem);

        GameState.inventory.add(exampleItem);
        exampleItem.use();

        // should be set implicitly to true
        assertTrue(GameState.getFlagBool("example-item-used-1"));

        // should be set explicitly to true
        assertTrue(GameState.getFlagBool("example-item-used-2"));

        // should be set explicitly to false
        assertFalse(GameState.getFlagBool("example-item-used-false"));

        // should be implicitly false as it is not set
        assertFalse(GameState.getFlagBool("example-item-unused-flag"));
    }

    @Test 
    public void PlayerItemText() {
        Room example2 = Room.getRoomById("example-room-2").orElse(null);

        assertNotNull(example2);
        GameState.currentRoom = example2;

        // we can examine it on the ground
        assertTrue(ActionParser.parseInput("x item").contains("You examine the"));

        // we cannot use it on the ground
        assertTrue(ActionParser.parseInput("use item").contains("You can't seem to figure out"));

        // we can pick it up
        assertTrue(ActionParser.parseInput("pickup item").contains("You pick up the"));

        //  we can examine it in our inventory
        assertTrue(ActionParser.parseInput("x item").contains("You examine the"));

        // we can use it in our inventory
        assertTrue(ActionParser.parseInput("use item").contains("Trying to use the example item"));
    }

    @Test 
    public void FlagBasedText() {
        Room example1 = Room.getRoomById("example-room-1").orElse(null);

        assertNotNull(example1);
        GameState.currentRoom = example1;

        // ominous-flipped is false; the switch should be 'stuck'
        assertTrue(ActionParser.parseInput("pull switch").contains("The switch seems stuck"));

        // set ominous flipped true; then the switch should be 'already pulled'
        GameState.setFlag("ominous-switch-pulled");
        assertTrue(ActionParser.parseInput("pull switch").contains("You already pulled the switch"));
    }
}
