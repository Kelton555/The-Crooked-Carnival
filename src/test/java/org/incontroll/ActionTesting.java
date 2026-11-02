package org.incontroll;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.incontroll.addressables.items.Item;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class ActionTesting {
    @Before
    public void setupConfig() {
        ConfigLoader.loadConfig();
    }

    @After 
    public void uninitializeConfig() {
        ConfigLoader.unloadConfig();
    }

    @Test 
    public void flagLessThan() {
        Item actionTester = Item.getItemById("action-test-item").orElse(null);

        assertNotNull(actionTester);
        GameState.inventory.add(actionTester);

        // doesn't set its flag if test-number is unset
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-lt10"));

        // doesn't set its flag if test-number is >10
        GameState.setFlag("test-number", 15);
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-lt10"));

        // doesn't set its flag if test-number == 10
        GameState.setFlag("test-number", 10);
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-lt10"));

        // sets its flag if test number < 10
        GameState.setFlag("test-number", 9);
        actionTester.use();
        assertTrue(GameState.getFlagBool("test-number-lt10"));
    }

    @Test 
    public void flagGreaterThan() {
        Item actionTester = Item.getItemById("action-test-item").orElse(null);

        assertNotNull(actionTester);
        GameState.inventory.add(actionTester);

        // doesn't set its flag if test-number is unset
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-gt10"));

        // doesn't set its flag if test-number is < 10
        GameState.setFlag("test-number", 9);
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-gt10"));

        // doesn't set its flag if test-number == 10
        GameState.setFlag("test-number", 10);
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-gt10"));

        // sets its flag if test number > 10
        GameState.setFlag("test-number", 11);
        actionTester.use();
        assertTrue(GameState.getFlagBool("test-number-gt10"));
    }

    @Test 
    public void flagEqualTo() {
        Item actionTester = Item.getItemById("action-test-item").orElse(null);

        assertNotNull(actionTester);
        GameState.inventory.add(actionTester);

        // doesn't set its flag if test-number is unset
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-equals-10.25"));

        // doesn't set its flag if test-number is an integer >10.25
        GameState.setFlag("test-number", 15);
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-equals-10.25"));

        // doesn't set its flag if test-number is a non-integer >10.25
        GameState.setFlag("test-number", 10.5);
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-equals-10.25"));

        // doesn't set its flag if test-number is an integer < 10
        GameState.setFlag("test-number", 9);
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-equals-10.25"));

        // doesn't set its flag if test-number is a non-integer < 10
        GameState.setFlag("test-number", 9.5);
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-equals-10.25"));

        // doesn't set its flag if test-number is == 10
        GameState.setFlag("test-number", 10);
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-equals-10.25"));

        // doesn't set its flag if test-number is == 10.24
        GameState.setFlag("test-number", 10.24);
        actionTester.use();
        assertFalse(GameState.getFlagBool("test-number-equals-10.25"));

        // sets its flag if test number == 10.25
        GameState.setFlag("test-number", 10.25);
        actionTester.use();
        assertTrue(GameState.getFlagBool("test-number-equals-10.25"));
    }
}
