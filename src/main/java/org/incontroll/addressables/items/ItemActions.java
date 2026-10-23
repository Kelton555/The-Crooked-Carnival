package org.incontroll.addressables.items;

// Primarily to be used in a static context; a singleton exists purely for reflection
public class ItemActions {
    private static ItemActions singleton = null;

    /**
     * Returns the singleton ItemActions. Since this class only has static methods,
     *   this is only useful for working with reflection
     * @return
     */
    public static ItemActions getSingleton() {
        if (singleton == null) {
            singleton = new ItemActions();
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
}
