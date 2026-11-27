package org.incontroll.addressables.monsters;

import java.util.Arrays;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import org.incontroll.ActionResult;
import org.incontroll.GameState;
import org.incontroll.Main;

public class BlackjackMonster extends Monster {
    private static final String MONSTER_ID = "blackjack-monster";

    private BlackjackMonster() {
        super(MONSTER_ID);

        name = "Blackjack-jack";
        aliases.add("jack");
        aliases.add("blackjack");

        dialog.put("in-room", "<?MONSTER>Blackjack-jack<?END>'s stand is dimly lit against the western wall. ");
        dialog.put("examine", "He's got an eyepatch and a beaming smile. ");

        // only visible and mentionable if the alley key has been collected
        hiddenFlags.add(Arrays.asList("!key-alley-collected"));
        mentionableFlags.add(Arrays.asList("key-alley-collected"));
    }

    protected class BlackjackGame {
        private class Card {
            private final String suit;
            private final String card;

            private final String colorFormat;
            private static final String RED = "\u001B[31m"; // blue background: \u001B[44m
            private static final String BLACK = "\u001B[34m"; // black text: \u001B[30m
            private static final String END = "\u001B[0m";

            public Card(char suitChar, String card) {
                switch (suitChar) {
                    case 'H', 'h' -> {
                        suit = "H";
                        colorFormat = RED;
                    }
                    case 'S', 's' -> {
                        suit = "S";
                        colorFormat = BLACK;
                    }
                    case 'D', 'd' -> {
                        suit = "D";
                        colorFormat = RED;
                    }
                    case 'C', 'c' -> {
                        suit = "C";
                        colorFormat = BLACK;
                    }
                    default -> {
                        suit = "X";
                        colorFormat = BLACK;
                    }
                }

                this.card = card;
            }

            public String getCard() {
                return card;
            }

            @Override 
            public String toString() {
                return colorFormat + suit + card + END;
            }
        }

        private static void waitSeconds(long seconds) {
            try {
                TimeUnit.SECONDS.sleep(seconds);
            } catch (InterruptedException e) {}
        }

        private final Random rand = new Random();

        private final List<Card> dealer = new LinkedList<>();
        private final List<Card> player = new LinkedList<>();

        // not great time complexity either way might as well just call one
        private final List<Card> deck = new LinkedList<>(); 

        public boolean active = true;

        private void addDeck() {
            char[] suits = {'h', 'c', 's', 'd'};
            String[] cards = {"A","2","3","4","5","6","7","8","9","10","J","Q","K"};

            for (char s: suits) {
                for (String c: cards) {
                    deck.add(new Card(s, c));
                }
            }
        }

        private Card deal(List<Card> dealTo) {
            int index = rand.nextInt(deck.size());

            Card dealt = deck.get(index);
            dealTo.add(dealt);
            deck.remove(index);

            return dealt;
        }

        private int getTotal(List<Card> hand) {
            int aces = 0;
            int total = 0;

            for (Card c: hand) {
                String s = c.getCard();
                if (s.equals("A")) {
                    aces++;
                } else if (s.length() > 1 || ('A' < s.charAt(0)) && s.charAt(0) <= 'Z') {
                    total += 10;
                } else {
                    total += s.charAt(0)-'0';
                }
            }

            for (int i = 1; i <= aces; i++) {
                if (total + 11 + (aces-i) <= 21) {
                    total += 11;
                } else {
                    total += 1;
                }
            }

            return total;
        }

        private void modifyWinnings(int playerTotal, int dealerTotal) {
            if (playerTotal > 21) {
                // player busts, lose bet
                GameState.addToFlag("_blackjack-winnings", -100.00);
            } else if (playerTotal == 21 && dealerTotal != 21) {
                // player blackjacks and dealer doesn't, 1.5x bet
                GameState.addToFlag("_blackjack-winnings", 150.00);
            } else if (playerTotal > dealerTotal || dealerTotal > 21) {
                // player beats dealer without blackjack or dealer busts, 1x bet
                GameState.addToFlag("_blackjack-winnings", 100.00);
            } else if (dealerTotal > playerTotal) {
                // dealer beats player, lose bet
                GameState.addToFlag("_blackjack-winnings", -100.00);
            }
        }

        private void endGame() {
            active = false;
            int playerTotal = getTotal(player);
            
            System.out.println();
            System.out.print("You have:");
            for (Card c: player) {
                System.out.print(" " + c);
            }
            System.out.println(" (" + playerTotal + ")");
            
            if (playerTotal > 21) {
                waitSeconds(1);
                System.out.println("\"Looks like you went bust kid, let's play another round.\"");
                waitSeconds(1);
                modifyWinnings(playerTotal, 0);
                return;
            }

            System.out.print("Dealer has:");
            for (Card c: dealer) {
                System.out.print(" " + c);
            }

            while (getTotal(dealer) < 17) {
                waitSeconds(1);
                Card c = deal(dealer);
                System.out.print(" " + c);
            }

            int dealerTotal = getTotal(dealer);
            System.out.println(" (" + dealerTotal + ")");
            waitSeconds(1);

            modifyWinnings(playerTotal, dealerTotal);

            if (dealerTotal > 21) {
                System.out.println("\"Darn it all!!! I'll win next time!!!\"");
                waitSeconds(1);
                return;
            }

            if (dealerTotal > playerTotal) {
                if (dealerTotal == 21) {
                    System.out.println("\"Wahooo it's BLACKJACK for me!!!\"");
                } else {
                    System.out.println("\"Looks like I won it, how about another round?\"");
                }
            } else if (dealerTotal == playerTotal) {
                if (dealerTotal == 21) {
                    System.out.println("\"Looks like we've got ourselves a double blackjack. How about a tie-breaker?\"");
                } else {
                    System.out.println("\"It seems we've got ourselves a tie. How about a tie-breaker?\"");
                }
            } else { 
                if (playerTotal == 21) {
                    System.out.println("\"Very well played, kid. Let's go again\"");
                } else {
                    System.out.println("\"Well played, kid. Let's go again.\"");
                }
            }

            waitSeconds(1);
        }

        public BlackjackGame(int decks) {
            // set up the decks
            for (int i = 0; i < decks; i++) {
                addDeck();
            }

            // deal two to dealer
            deal(dealer);
            deal(dealer);

            // deal two to player
            deal(player);
            deal(player);

            // just handle these in the constructor and get it over with
            // if (getTotal(dealer) == 21 && getTotal(player) == 21) {
            //     System.out.println("\"Wowie, we both drew blackjack! Guess we'll call it even\"");
            //     this.active = false;
            // } else if (getTotal(dealer) == 21) {
            //     System.out.println("\"Looks like I drew blackjack and you didn't, too bad for you!\"");
            //     this.active = false;
            // } else if (getTotal(player) == 21) {
            //     System.out.println("\"What do you mean you drew blackjack? That just isn't fair!\"");
            //     this.active = false;
            // }
        }

        public BlackjackGame() {
            this(5);
        }

        public void doRound() {
            if (!active) {
                return;
            }

            System.out.println("Dealer: " + dealer.get(0) + " *");
            
            System.out.print("You:");
            for (Card c: player) {
                System.out.print(" " + c);
            }
            System.out.println(" (" + getTotal(player) + ")");

            if (getTotal(dealer) >= 21 || getTotal(player) >= 21) {
                endGame();
            }
        }

        public void hit() {
            Card dealt = deal(player);
            System.out.println("Drew " + dealt);

            if (getTotal(player) >= 21) {
                endGame();
            }
        }

        public void stand() {
            endGame();
        }
    }

    // called by config loader
    public static BlackjackMonster makeBlackjackMonster() {
        Monster.monsters.remove(MONSTER_ID);
        BlackjackMonster monster = new BlackjackMonster();
        Monster.monsters.put(MONSTER_ID, monster);

        return monster;
    }

    @Override 
    public ActionResult talk() {
        executeActions("preTalk");
        executeActions("talk");

        if (GameState.getFlag("_blackjack-winnings") == null) {
            GameState.setFlag("_blackjack-winnings", (Double) 0.00);
        }

        System.out.println("\"Let's play some blackjack, kid\"");

        boolean blackJacking = true;
        while (blackJacking) {
            System.out.println("\n-*-*-Blackjack!!!-*-*-");
            System.out.printf("Your winnings: %.2f Monster Bucks%n", GameState.getFlag("_blackjack-winnings"));
            System.out.println("(Type 'q' at any time to exit)");

            BlackjackGame bGame = new BlackjackGame();

            bGame.doRound();
            while (bGame.active && blackJacking) {
                System.out.println("\"Hit or stand, kid?\"");

                String input = Main.USER_INPUT.nextLine().toLowerCase();
                while (!input.startsWith("q") && !input.startsWith("h") && !input.startsWith("s")) {
                    System.out.println("\"Didn't quite hear ya kid, speak up\"");
                    input = Main.USER_INPUT.nextLine().toLowerCase();
                }

                if (input.startsWith("q")) {
                    blackJacking = false;
                    break;
                } else if (input.startsWith("h")) {
                    bGame.hit();
                } else if (input.startsWith("s")) {
                    bGame.stand();
                }

                bGame.doRound();
            }
        }


        ActionResult ret = new ActionResult(true, "\"Come back soon, kid. I'll be missing ya\"");

        executeActions("postTalk");
        return ret;
    }
}
