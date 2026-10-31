package org.incontroll;

/**
 * Used to pass back a String and a boolean from action methods
 * Boolean indicates success, String is what the player should see
 * ActionResult
 */
public class ActionResult {
    public String message;
    public boolean success;

    public ActionResult(boolean success, String msg) {
        this.success = success;
        message = msg;
    }

    @Override
    public String toString() {
        return message;
    }
}
