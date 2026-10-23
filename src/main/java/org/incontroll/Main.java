package org.incontroll;

import java.util.Scanner;

/**
 * Main class to launch the game
 */
public class Main 
{
    public static void main( String[] args )
    {
        // load all the config before starting the game
        ConfigLoader.loadConfig();

        System.out.println("Welcome to The Crooked Carnival");
        System.out.println("Enter \"Quit game\" at any time to exit the game");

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
        }

        inputScnr.close();
    }
}
