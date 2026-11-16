package org.incontroll;

import java.util.Scanner;

import org.incontroll.addressables.rooms.Room;

/**
 * Main class to launch the game
 */
public class Main 
{
    public static void main( String[] args )
    {
        // load all the config before starting the game
        ConfigLoader.loadConfig();

        // set the starting room
        GameState.currentRoom = Room.getRoomById("example-room-1").orElse(null);

        System.out.println("Welcome to The Crooked Carnival");
        System.out.println("Enter \"Quit game\" at any time to exit the game\n\nTurn 0:");
        System.out.println(GameState.currentRoom.examine());

        String userInput = "";

        Scanner inputScnr = new Scanner(System.in);

        // this is a small loop that should be simple to reason about
        //   i believe it's ok to be while true
        while (true) {
            userInput = inputScnr.nextLine();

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

        inputScnr.close();
    }
}
