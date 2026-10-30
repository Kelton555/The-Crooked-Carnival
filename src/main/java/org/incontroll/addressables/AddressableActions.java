package org.incontroll.addressables;

import org.incontroll.GameState;

// Primarily to be used in a static context; a singleton exists purely for reflection
public class AddressableActions {
    private static AddressableActions singleton = null;

    /**
     * Returns the singleton AddressableActions. Since this class only has static methods,
     *   this is only useful for working with reflection
     * @return
     */
    public static AddressableActions getSingleton() {
        if (singleton == null) {
            singleton = new AddressableActions();
        } 

        return singleton;
    }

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
}
