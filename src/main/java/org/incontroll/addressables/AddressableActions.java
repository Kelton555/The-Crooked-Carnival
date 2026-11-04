package org.incontroll.addressables;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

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
        Object flagValue = GameState.getFlag(flag);
        
        if (Objects.equals(flagValue, value)) {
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

        if (candidates.size() == 0) {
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
            Class<?>[] methodParamTypes = paramTypes.toArray(new Class<?>[0]);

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
            // TODO: debug log
        } catch (IllegalAccessException | InvocationTargetException e) {
            System.out.println(e.getCause());
            // TODO: debug log
        }

        return false;
    }
}
