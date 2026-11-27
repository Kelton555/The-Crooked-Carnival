package org.incontroll.addressables;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import org.incontroll.DebugLogger;
import org.incontroll.GameState;

// Only static methods are present in this class
public class AddressableActions {
    /**
     * An example action to be used for testing. Returns whether param1.equals(param2)
     * @param param1 Double input 1
     * @param param2 Double input 2
     * @return param1.equals(param2)
     */
    public static Boolean exampleAction(Double param1, Double param2) {
        return param1.equals(param2);
    }
    
    /**
     * Sets a flag in the game state which can be read by other objects
     * E.g. for unlocking doors/permanent unlocks, etc.
     * @param flag The flag to set
     * @param value The value to set the flag to
     * @return True on success
     */
    public static Boolean setFlag(String flag, Object value) {
        GameState.setFlag(flag, value);

        return true;
    }

    /**
     * Sets a flag in the gamestate to true
     * @param flag Flag to set
     * @return True on successful setting
     */
    public static Boolean setFlag(String flag) {
        setFlag(flag, true);

        return true;
    }

    /**
     * Increments an integer flag by 1; sets an unset flag to 1; fails on a non-integer already set flag
     * @param flag Flag to increment
     * @return True if successfully incremented, false if not
     */
    public static Boolean incrementFlag(String flag) {
        return GameState.incrementFlag(flag);
    }

    /**
     * Executes the action described by the second parameter if all flags in the first parameter have truthful values
     * @param flags A list of flag names to check (prefix with ! to invert)
     * @param followingAction A list describing the action to take if the flag check passes
     * @return The result of the following action if taken, or false if tha action isn't taken
     */
    public static Boolean ifFlags(List<String> flags, List<Object> followingAction) {
        if (GameState.checkBoolFlags(flags)) {
            return executeAction(followingAction);
        } else {
            return false;
        }
    }

    /**
     * Executes the action described by the third parameter if the flag is less than the provided number
     * Only works for numbers
     * @param flag Flag to check
     * @param value Number to compare flag value to
     * @param followingAction Action to execute if flag < value
     * @return Result of the following action if taken, otherwise false
     */
    public static Boolean flagLessThan(String flag, Number value, List<Object> followingAction) {
        Object flagValue = GameState.getFlag(flag);
        if (flagValue == null) {
            return false;
        }

        if (flagValue instanceof Number) {
            // ¯\_(ツ)_/¯
            if (((Number) GameState.getFlag(flag)).doubleValue() < value.doubleValue()) {
                return executeAction(followingAction);
            }
        } else {
            DebugLogger.warn(String.format("FlagLessThan called on non-numeric flag \"%s\"", flag));
        }

        return false;
    }

    /**
     * Executes the action described by the third parameter if the flag is greater than the provided number
     * Only works for numbers
     * @param flag Flag to check
     * @param value Number to compare flag value to
     * @param followingAction Action to execute if flag > value
     * @return Result of the following action if taken, otherwise false
     */
    public static Boolean flagGreaterThan(String flag, Number value, List<Object> followingAction) {
        Object flagValue = GameState.getFlag(flag);
        if (flagValue == null) {
            return false;
        }

        if (flagValue instanceof Number) {
            // ¯\_(ツ)_/¯
            if (((Number) GameState.getFlag(flag)).doubleValue() > value.doubleValue()) {
                return executeAction(followingAction);
            }
        } else {
            DebugLogger.warn(String.format("FlagGreaterThan called on non-numeric flag \"%s\"", flag));
        }

        return false;
    }

    /**
     * Executes the action described by the third parameter if the flag value is equal to the provided value
     * @param flag Flag to check
     * @param value Value to compare flag to
     * @param followingAction Action to execute if flag.equals(value)
     * @return Result of the following action if taken, otherwise false
     */
    public static Boolean flagEqualTo(String flag, Object value, List<Object> followingAction) {
        if (GameState.flagEqualTo(flag, value)) {
            return executeAction(followingAction);
        }

        return false;
    }

    /**
     * Ends the game by disabling further play; program will exit after the end of the turn
     * @return True
     */
    public static Boolean endGame() {
        GameState.gameActive = false;

        return true;
    }

    /**
     * Helper function to get an action method corresponding to the method name and parameters
     *  Preferentially returns a method with exactly matching parameter types; will return a method that takes
     *  base types if that's all it finds
     * Required because base functionality does not find methods with base class parameters when using derived classes
     * 
     * @param methodName Name of method to search for
     * @param parameters Parameter types to search for
     * @return
     */
    private static Method getActionMethod(String methodName, Class<?>[] parameters) throws NoSuchMethodException {
        Method[] list = AddressableActions.class.getMethods();

        Set<Method> candidates = new HashSet<>();

        // collect all potential candidates
        for (Method m: list) {
            if (m.getName().equals(methodName)) {
                Class<?>[] mParams = m.getParameterTypes();

                if (mParams.length == parameters.length) {
                    boolean valid = true;

                    for (int i = 0; i < mParams.length; i++) {
                        // if mParams[i] is not the same as or a super class of parameters[i]
                        //  then this is an invalid method
                        if (!(mParams[i].isAssignableFrom(parameters[i]))) {
                            valid = false;
                            break;
                        }
                    }

                    if (valid) {
                        candidates.add(m);
                    }
                }
            }
        }

        if (candidates.isEmpty()) {
            // we found NOTHING!!!
            throw new NoSuchMethodException(String.format("Method '%s' doesn't exist", methodName));
        } else if (candidates.size() == 1) {
            // we found ONETHING!!!
            for (Method m: candidates) {
                return m;
            }
        } else {
            // oh crap we gotta try harder
            // let's match the method with the *most* exact parameter matcher
            // just randomly pick the first one if there's a tie

            int bestMatchingCount = -1;
            Method bestMatch = null;

            for (Method m: candidates) {
                int matches = 0;
                Class<?>[] mParams = m.getParameterTypes();

                for (int i = 0; i < mParams.length; i++) {
                    if (mParams[i] == parameters[i]) {
                        matches++;
                    }
                }

                if (matches > bestMatchingCount) {
                    bestMatchingCount = matches;
                    bestMatch = m;
                }
            }

            return bestMatch;
        }

        // not reached, but the parser's not smart enough for that
        return null;
    }

    /**
     * Executes an action from a list of objects describing it
     * The first element is a string with the action name, following elements are parameters
     *   dependent on the action selected
     * @param action Object list describing action to take
     * @return The return value of the action; generally true for success, false for failure
     */
    public static boolean executeAction(List<Object> action) {
        try {
            List<Class<?>> paramTypes = new LinkedList<>();
            List<Object> params = new LinkedList<>();

            // the list is a string of the method to call, then all the arguments
            // parse the argument types and the arguments themselves into separate lists
            for (int i = 1; i < action.size(); i++) {
                paramTypes.add(action.get(i).getClass());
                params.add(action.get(i));
            }

            String methodName = (String) action.get(0);
            Class<?>[] methodParamTypes = paramTypes.toArray(Class<?>[]::new);

            Method toCall = getActionMethod(methodName, methodParamTypes);

            // the method will be static, so it can be called on a null object
            Object result = toCall.invoke(null, params.toArray());

            // let's check the result
            if (result == null || result instanceof Boolean) {
                return (Boolean) result;
            }

            // and if we made it this far, the method returned a non-null non-false value
            // so it succeeded
            return true;
        } catch (NoSuchMethodException e) {
            if (action != null && !action.isEmpty()) {
                DebugLogger.warn(String.format("Couldn't find method for addressable action \"%s\"", action.get(0)));
            }
        } catch (IllegalAccessException | InvocationTargetException e) {
            if (action != null && !action.isEmpty()) {
                DebugLogger.error(String.format("Exception running addressable action \"%s\". Cause: ", action.get(0), e.getCause()));
            }
            // System.out.println(e.getCause());
        }

        return false;
    }

    public static Boolean rollGameOver(
        String enabledFlag,
        String probabilityFlag,
        List<String> outcomeFlags,
        String message) {
            // Skip disabled scenariosand avoid triggering another ending.
            if (!GameState.gameActive || !GameState.getFlagBool(enabledFlag)) {
                return true;
            }

            Object value = GameState.getFlag(probabilityFlag);

            if (!(value instanceof Number)) {
                throw new IllegalArgumentException(
                    "Probability flag must contain a number: " + probabilityFlag
                );
            }

            double probability = ((Number) value).doubleValue();

            if (!Double.isFinite(probability)
                || probability < 0.0
                || probability > 1.0) {

                throw new IllegalArgumentException(
                    "Probability must be between 0.0 and 1.0: " + probabilityFlag
                );
            }

            double roll = ThreadLocalRandom.current().nextDouble();

            if (roll < probability) {

                for (String flag : outcomeFlags) {
                    GameState.setFlag(flag, true);
                }

                GameState.gameOverMessage = message;
                endGame();
            }

            // True means the check completed, even if the player survived.
            return true;
        }

    public static Boolean modifyProbability(
        String probabilityFlag,
        Number amount) {

            Object value = GameState.getFlag(probabilityFlag);

            if (!(value instanceof Number)) {
                throw new IllegalArgumentException(
                    "Probability flag must contain a number: " + probabilityFlag
                );
            }

            double current = ((Number) value).doubleValue();
            double change = amount.doubleValue();

            if (!Double.isFinite(current)
                    || current < 0.0
                    || current > 1.0
                    || !Double.isFinite(change)) {
                
                throw new IllegalArgumentException(
                    "Invalid probability or adjustment: " + probabilityFlag
                );
            }

            double updated = Math.max(0.0, Math.min(1.0, current + change));
            GameState.setFlag(probabilityFlag, updated);

            return true;
        }

    public static Boolean prepareMazeJunction() {
        if (!GameState.gameActive) {

            return true;
        }

        String[] directions = {"left", "forward", "right"};

        // Clear precious junciton
        for (String direction: directions) {

            GameState.setFlag("maze-path-" + direction, false);
            GameState.setFlag("maze-correct-" + direction, false);
        }

        GameState.setFlag("maze-layout-fork", false);
        GameState.setFlag("maze-layout-crossroads", false);
        GameState.setFlag("maze-layout-bend", false);

        GameState.setFlag("maze-at-entrance", false);
        GameState.setFlag("maze-scarecrow-present", false);
        GameState.setFlag("maze-scarecrow-rare", false);
        GameState.setFlag("maze-scarecrow-spoken", false);

        if (GameState.getFlagBool("maze-center-reached")) {

            return true;
        }

        int layout = ThreadLocalRandom.current().nextInt(3);
        String[] availablePaths;

        switch (layout) {

            case 0:
                GameState.setFlag("maze-layout-fork", true);
                availablePaths = new String[]{"left", "right"};
                break;

            case 1:
                GameState.setFlag("maze-layout-crossroads", true);
                availablePaths = new String[]{"left", "forward", "right"};
                break;

            default:
                GameState.setFlag("maze-layout-bend", true);
                availablePaths = new String[]{"forward", "right"};
                break;

        }

        for (String direction : availablePaths) {

            GameState.setFlag("maze-path-" + direction, true);
        }

        int selected = ThreadLocalRandom.current().nextInt(availablePaths.length);

        GameState.setFlag("maze-correct-" + availablePaths[selected], true);

        // first junction of the maze is the entrance
        boolean entrance = !GameState.getFlagBool("maze-entrance-visited");

        // garanteed scarecrow appearance at the entrance
        boolean scarecrowPresent = entrance || ThreadLocalRandom.current().nextBoolean();

        GameState.setFlag("maze-at-entrance", entrance);
        GameState.setFlag("maze-entrance-visited", true);
        GameState.setFlag("maze-scarecrow-present", scarecrowPresent);

        // giving a 10% rarity to the 'funny' text
        boolean rareDialogue = !entrance && scarecrowPresent && ThreadLocalRandom.current().nextDouble() < 0.1;

        GameState.setFlag("maze-scarecrow-rare", rareDialogue);

        return true;
    }

    public static Boolean attemptMazeTurn(String direction) {

        if (!GameState.gameActive || GameState.getFlagBool("maze-center-reached")) {

            return true;
        }

        if (!direction.equals("left") && !direction.equals("forward") && !direction.equals("right")) {

            throw new IllegalArgumentException(
                "Unknown maze direction: " + direction
            );
        }

        if (!GameState.getFlagBool("maze-path-" + direction)) {

            throw new IllegalStateException(
                "That path is unavailable: " + direction
            );
        }

        if (GameState.getFlagBool("maze-correct-" + direction)) {

            if (!GameState.incrementFlag("maze-correct-turns")) {

                throw new IllegalStateException(
                    "maze-correct-turns must be an integer."
                );
            }

            int progress = (Integer) GameState.getFlag("maze-correct-turns");

            if (progress >= 5) {

                GameState.setFlag("maze-center-reached", true);
            }
        } else {

            if (!GameState.incrementFlag("maze-wrong-turns")) {

                throw new IllegalStateException(
                    "maze-wrong-turns must be an integer."
                );
            }

            GameState.setFlag("maze-security-active", true);
            modifyProbability("maze-capture-chance", 0.05);
        }

        return true;
    }
}
