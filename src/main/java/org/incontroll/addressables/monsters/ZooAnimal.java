package org.incontroll.addressables.monsters;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import org.incontroll.ActionParser;
import org.incontroll.ActionResult;
import org.incontroll.GameState;
import org.incontroll.Main;
import org.incontroll.exceptions.DuplicateInitException;
import org.incontroll.interfaces.Usable;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

public class ZooAnimal extends Monster implements Usable {
    private static final String CLEAR = "\u001B[H\u001B[2J" + "\n".repeat(40);

    private static final String DEFAULT_INSTRUCTIONS = "\n<?ACTION>=====  STEALTH  =====<?END>\n"
            + "  1. A pattern of <?ACTION>{words} words<?END> will appear for <?ACTION>{seconds} seconds<?END>.\n"
            + "  2. Memorize them before they vanish.\n"
            + "  3. Type them back <?ACTION>in order<?END>, separated by spaces, then press Enter.\n"
            + "  You can make <?ACTION>{mistakes} mistake(s)<?END>. One more and you're caught.\n"
            + "  Type <?ACTION>retreat<?END> at any prompt to back away safely.\n"
            + "<?ACTION>====================<?END>\n";

    @JsonProperty
    private List<String> stealthWords = new ArrayList<>();
    @JsonProperty
    private int wordCount = 8;
    @JsonProperty
    private int allowedMistakes = 0;
    @JsonProperty
    private int showSeconds = 5;

    @JsonProperty
    private String easyFlag = null;
    @JsonProperty
    private int easyWordCount = 4;
    @JsonProperty
    private int easyAllowedMistakes = 1;
    @JsonProperty
    private int easyShowSeconds = 7;

    private ZooAnimal(String id) {
        super(id);
        dialog.put("sneak-fail", "There's no need to sneak around the %s anymore. ");
        dialog.put("stealth-caught", "You've been caught.\n\nGAME OVER. ");
        dialog.put("stealth-retreat", "You back away from the %s. ");
    }

    @JsonCreator
    @SuppressWarnings("unused")
    private static ZooAnimal makeZooAnimal(@JsonProperty("id") String id) {
        id = id.toLowerCase();

        if (monsters.containsKey(id)) {
            throw new DuplicateInitException(String.format("Monster id '%s' already registered!", id));
        }

        ZooAnimal animal = new ZooAnimal(id);
        monsters.put(id, animal); // registered like any monster so rooms can list it
        return animal;
    }

    @Override
    public ActionResult use() {
        executeActions("preUse");
        ActionResult ret = new ActionResult(false, getDialog("sneak-fail").orElse(""));

        boolean alreadyPassed = GameState.getFlagBool(id + "-passed");
        if (!alreadyPassed && verifyFlags("use")) {
            executeActions("use");

            boolean easy = easyFlag != null && GameState.getFlagBool(easyFlag);
            boolean passed = runStealthGame(
                    easy ? easyWordCount : wordCount,
                    easy ? easyAllowedMistakes : allowedMistakes,
                    easy ? easyShowSeconds : showSeconds);

            ret = new ActionResult(passed, passed ? getDialog("sneak-succeed").orElse("") : "");
        }

        executeActions("postUse");
        return ret;
    }

    private boolean runStealthGame(int count, int mistakesAllowed, int seconds) {
        if (stealthWords.isEmpty()) {
            System.out.println("{NO STEALTH WORDS FOR " + id + ", INFORM DEVS}");
            return false;
        }

        showInstructions(Math.min(count, stealthWords.size()), seconds, mistakesAllowed);
        say("stealth-intro");
        System.out.println("(Press Enter when you're ready.)");
        if (isRetreat(Main.USER_INPUT.nextLine())) {
            say("stealth-retreat");
            return false;
        }

        int mistakes = 0;
        GameState.setFlag(id + "-strikes", 0);

        while (true) {
            List<String> words = pickWords(count);

            say("stealth-show");
            System.out.println(); // line 1
            System.out.println(ActionParser.addColorCodes( // line 2
                    "    <?INTERACT>" + String.join("   ", words).toUpperCase() + "<?END>"));
            System.out.println(); // line 3
            countdown(seconds); // line 4 (no newline)
            discardTypeAhead();
            eraseLines(3);

            say("stealth-prompt");
            System.out.println("(Type the words in order, or 'retreat' to back away.)");
            String typedLine = Main.USER_INPUT.nextLine();

            if (isRetreat(typedLine)) {
                say("stealth-retreat");
                return false;
            }

            List<String> typed = Arrays.asList(typedLine.trim().toLowerCase().split("\\s+"));
            List<String> expected = words.stream().map(String::toLowerCase).toList();

            if (typed.equals(expected)) {
                GameState.setFlag(id + "-passed");
                say("stealth-success");
                return true;
            }

            mistakes++;
            GameState.setFlag(id + "-strikes", mistakes);
            System.out.printf("(You remembered %d of %d.)%n", countRight(typed, expected), expected.size());

            if (mistakes > mistakesAllowed) {
                GameState.gameOverMessage = ActionParser.addColorCodes(
                        getDialog("stealth-caught").orElse("") + "<?END>");
                GameState.gameActive = false;
                return false;
            }

            say("stealth-strike-" + mistakes, "stealth-strike");
        }
    }

    private void showInstructions(int count, int seconds, int mistakesAllowed) {
        String text = getDialog("stealth-instructions").orElse(DEFAULT_INSTRUCTIONS)
                .replace("{words}", String.valueOf(count))
                .replace("{seconds}", String.valueOf(seconds))
                .replace("{mistakes}", String.valueOf(mistakesAllowed));

        System.out.println(ActionParser.addColorCodes(text + "<?END>"));
    }

    private void say(String key, String fallbackKey) {
        Optional<String> text = getDialog(key);
        if (text.isEmpty() && fallbackKey != null) {
            text = getDialog(fallbackKey);
        }

        text.filter(t -> !t.isBlank())
                .ifPresent(t -> System.out.println(ActionParser.addColorCodes(t + "<?END>")));
    }

    private void say(String key) {
        say(key, null);
    }

    private static boolean isRetreat(String input) {
        return input.trim().equalsIgnoreCase("retreat");
    }

    private static void eraseLines(int linesAbove) {
        StringBuilder sb = new StringBuilder("\r\u001B[2K"); // erase current line
        for (int i = 0; i < linesAbove; i++) {
            sb.append("\u001B[1A\u001B[2K"); // up one, erase it
        }
        System.out.print(sb);
        System.out.flush();
    }

    private List<String> pickWords(int count) {
        List<String> shuffled = new ArrayList<>(stealthWords);
        Collections.shuffle(shuffled);
        return new ArrayList<>(shuffled.subList(0, Math.min(count, shuffled.size())));
    }

    private static int countRight(List<String> typed, List<String> expected) {
        int right = 0;
        for (int i = 0; i < Math.min(typed.size(), expected.size()); i++) {
            if (typed.get(i).equals(expected.get(i))) {
                right++;
            }
        }
        return right;
    }

    private static void countdown(int seconds) {
        try {
            for (int i = seconds; i > 0; i--) {
                System.out.print("\r(" + i + "...) ");
                Thread.sleep(1000);
            }
            System.out.print("\r          \r");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static void discardTypeAhead() {
        try {
            int waiting = System.in.available();
            if (waiting > 0) {
                System.in.skip(waiting);
            }
        } catch (IOException e) {
        }
    }
}