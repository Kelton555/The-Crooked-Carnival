package org.incontroll;

import java.util.Scanner;

import org.incontroll.addressables.rooms.Room;

/**
 * Main class to launch the game
 */
public class Main 
{
    public static final Scanner USER_INPUT = new Scanner(System.in);

    public static void main( String[] args )
    {
        // load all the config before starting the game
        ConfigLoader.loadConfig();

        System.out.println("Welcome to The Crooked Carnival");
        System.out.println("Enter \"Quit game\" at any time to exit the game");


        // show the opening before beginning normal gameplay
        if (!showIntroduction()) {

            return;
        }

        // enter starting room 
        Room startingRoom = Room.getRoomById("plaza-main").orElseThrow(() -> new IllegalStateException("Missing starting room: plaza-main"));

        if (!startingRoom.enter().success) {

            throw new IllegalStateException("Unable to enter the starting room.");
        }

        System.out.println("Enter \"Help\" at any time to display the help menu");
        System.out.println(ActionParser.parseInput("x"));   

        String userInput;

        // this is a small loop that should be simple to reason about
        //   i believe it's ok to be while true
        while (true) {
            userInput = USER_INPUT.nextLine();

            if ("Quit game".equalsIgnoreCase(userInput)) {
                break; // exit the game loop and leave
            }

            // parse the user's input, execute actions, and print the returned string
            System.out.println(ActionParser.parseInput(userInput));

            // if the player died, the game exits
            if (!GameState.gameActive) {
                if (GameState.gameOverMessage != null) {
                    System.out.println(GameState.gameOverMessage);
                }

                break;
            }
        }

    }

    private static boolean showIntroduction() {

        Room introduction = Room.getRoomById("game-introduction").orElseThrow(() -> new IllegalStateException("Missing room configuration: game-intruduction"));

        for (int page = 1; page <= 5; page++) {

            String dialogKey = "intro-" + page;

            String passage = introduction.getDialog(dialogKey).orElseThrow(() -> new IllegalStateException("Missing introduction dialogue: " + dialogKey));
            
            System.out.println();
            System.out.println(passage);
            System.out.println();
            System.out.println("[Press Enter to continue, or type \"Quit game\" to exit.]");

            while(true) {
                if (!USER_INPUT.hasNextLine()) {

                    return false;
                }

                String input = USER_INPUT.nextLine().trim();

                if (input.equalsIgnoreCase("Quit game")) {

                    return false;
                }

                if (input.isEmpty()) {

                    break;
                }

                System.out.println("Press Enter to cintinue, or type \"Quit game\" to exit.");
            }
        }

        return true;
    }
}
