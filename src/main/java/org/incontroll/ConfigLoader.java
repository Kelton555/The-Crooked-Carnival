package org.incontroll;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import org.incontroll.addressables.items.Item;
import org.incontroll.addressables.monsters.BlackjackMonster;
import org.incontroll.addressables.monsters.Monster;
import org.incontroll.addressables.rooms.Room;
import org.incontroll.exceptions.DuplicateInitException;
import org.incontroll.addressables.monsters.ZooAnimal;

import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.exc.ValueInstantiationException;

public class ConfigLoader {
    private static boolean loaded = false;

    private static final ObjectMapper mapper = new ObjectMapper();

    private static void loadObject(String filePath, Class<?> destClass) {
        try {
            mapper.readValue(Main.class.getResourceAsStream(filePath).readAllBytes(), destClass);
        } catch (IOException e) {
            System.out.println(String.format("Exception getting file: %s", e.getMessage()));
        } catch (DuplicateInitException | ValueInstantiationException e) {
            System.out.println(String.format("Exception reading file: %s", e.getMessage()));
        } catch (NullPointerException e) {
            System.out.printf("Null exception reading file: %s%n", filePath);
        }
    }

    private static void loadConfigDir(String configDir, Class<?> destClass) {
        try (BufferedReader lineReader = new BufferedReader(
                new InputStreamReader(Main.class.getResourceAsStream(configDir)))) {
            lineReader.lines().forEachOrdered(itemFilePath -> loadObject(configDir + itemFilePath, destClass));
        } catch (IOException e) {
            System.out.println(String.format("Exception walking dir: %s", e.getMessage()));
        } catch (DuplicateInitException | ValueInstantiationException e) {
            System.out.println(String.format("Exception reading file: %s", e.getMessage()));
        }
    }

    /**
     * Loads all configuration files and initializes needed information to run the
     * game
     * 
     * @return True if successful, false if not (probably called twice)
     */
    public static boolean loadConfig() {
        if (loaded) { // no double loading
            return false;
        }
        loaded = true;

        // load actions
        loadObject("/config/Actions.json", ActionParser.class);

        // load items
        loadConfigDir("/config/items/", Item.class);

        // load monsters
        loadConfigDir("/config/monsters/", Monster.class);
        BlackjackMonster.makeBlackjackMonster();
        loadConfigDir("/config/zoo/", ZooAnimal.class);

        // note that rooms need to be loaded after items and monsters since they can
        // contain both of those
        // and may attempt to grab references when created
        loadConfigDir("/config/rooms/", Room.class);

        return true;
    }

    // only for unit tests
    public static void unloadConfig() {
        try {
            Method actionUnload = ActionParser.class.getDeclaredMethod("uninitialize");
            actionUnload.setAccessible(true);
            actionUnload.invoke(null);

            Method roomUnload = Room.class.getDeclaredMethod("uninitialize");
            roomUnload.setAccessible(true);
            roomUnload.invoke(null);

            Method monsterUnload = Monster.class.getDeclaredMethod("uninitialize");
            monsterUnload.setAccessible(true);
            monsterUnload.invoke(null);

            Method itemUnload = Item.class.getDeclaredMethod("uninitialize");
            itemUnload.setAccessible(true);
            itemUnload.invoke(null);

            Method gameUnload = GameState.class.getDeclaredMethod("uninitialize");
            gameUnload.setAccessible(true);
            gameUnload.invoke(null);

            loaded = false;
        } catch (IllegalAccessException | NoSuchMethodException | InvocationTargetException e) {
            System.out.println(e);
        }
    }
}
