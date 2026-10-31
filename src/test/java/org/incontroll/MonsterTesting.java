package org.incontroll;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.incontroll.addressables.monsters.Monster;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class MonsterTesting {
    @Before
    public void setupConfig() {
        ConfigLoader.loadConfig();
    }

    @After 
    public void uninitializeConfig() {
        ConfigLoader.unloadConfig();
    }

    @Test 
    public void testTalkFlag() {
        Monster exampleMonster = Monster.getMonsterById("example-monster").orElse(null);

        assertNotNull(exampleMonster);

        // we talk to the monster
        exampleMonster.talk();

        // and verify that it set the flag
        assertTrue(GameState.getFlagBool("talk-example-monster"));
    }
}
