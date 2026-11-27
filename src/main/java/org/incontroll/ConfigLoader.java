package org.incontroll;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import org.incontroll.addressables.items.Item;
import org.incontroll.addressables.monsters.BlackjackMonster;
import org.incontroll.addressables.monsters.Monster;
import org.incontroll.addressables.monsters.ZooAnimal;
import org.incontroll.addressables.rooms.Room;
import org.incontroll.exceptions.DuplicateInitException;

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

<<<<<<< HEAD
=======
    private static void loadConfigInJar() {
        // oh boy is it not all done we are SCREWED
        try (BufferedReader lineReader = new BufferedReader(new InputStreamReader(Main.class.getResourceAsStream("/_filelist.txt")))) {
            lineReader.lines().forEachOrdered(line -> {
                if (line.startsWith("#")) {
                    return; // it's a comment!
                }

                Class<?> destClass = null;

                if (line.contains("/items/")) {
                    destClass = Item.class;
                } else if (line.contains("/monsters/")) {
                    destClass = Monster.class;
                } else if (line.contains("/rooms/")) {
                    destClass = Room.class;
                } else if (line.contains("Actions.json")) {
                    destClass = ActionParser.class;
                } else if (line.contains("/zoo/")) {
                    destClass = ZooAnimal.class;
                }

                if (destClass == null) {
                    // sell everything and panic
                    System.out.printf("Can't determine config type: %s%n", line);
                    return;
                }

                // we have working data!!!!!!!!!!!
                loadObject(line, destClass);
            });
        } catch (IOException e) {
            System.out.println(String.format("Problem loading config file: %s", e.getMessage()));
        } catch (DuplicateInitException | ValueInstantiationException e) {
            System.out.println(String.format("Bad config file: %s", e.getMessage()));
        }
    }

>>>>>>> jar-making-zoo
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

        // idk man just put this here because it's fine ig
        // this specifically needs to load before rooms, but it's fine to load before anything else
        BlackjackMonster.makeBlackjackMonster();

<<<<<<< HEAD
        // note that rooms need to be loaded after items and monsters since they can
        // contain both of those
        // and may attempt to grab references when created
        loadConfigDir("/config/rooms/", Room.class);
=======
        // because jar parsing is evil and bad and stupid and whatever else, we must part ways between dev and jar
        if (Main.class.getResourceAsStream("/_filelist.txt") != null) {
            // JAR ENVIRONMENT DETECTED
            loadConfigInJar();
            // all done!
        } else {
            // DEV ENVIRONMENT DETECTED
            loadObject("/config/Actions.json", ActionParser.class);
            loadConfigDir("/config/items/", Item.class);
            loadConfigDir("/config/monsters/", Monster.class);
            loadConfigDir("/config/zoo/", ZooAnimal.class);

            // note that rooms need to be loaded after items and monsters since they can
            // contain both of those
            // and may attempt to grab references when created
            loadConfigDir("/config/rooms/", Room.class);
        }
>>>>>>> jar-making-zoo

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
