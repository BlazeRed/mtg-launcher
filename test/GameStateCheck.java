import it.mtglauncher.GameState;

/** Plain-JVM self-check for the game rules, run by build.sh. Fails the build on the first broken rule. */
public class GameStateCheck {

    public static void main(String[] args) {
        GameState g = new GameState(4, 40);
        check(g.life[3] == 40 && !g.isOut(3), "starting life");

        g.changeLife(0, -7);
        check(g.life[0] == 33, "life change");
        g.changeLife(0, -33);
        check(g.isOut(0), "out at 0 life");
        g.changeLife(0, 1);
        check(!g.isOut(0), "back in above 0");

        g.changePoison(1, 9);
        check(!g.isOut(1), "9 poison is alive");
        g.changePoison(1, 1);
        check(g.isOut(1), "out at 10 poison");
        g.changePoison(1, -20);
        check(g.poison[1] == 0, "poison not below 0");

        g.changeCommander(2, 0, 20);
        check(g.life[2] == 20 && !g.isOut(2), "commander damage reduces life");
        g.changeLife(2, 30);
        g.changeCommander(2, 1, 20);
        check(!g.isOut(2), "21 split across sources is alive");
        g.changeCommander(2, 0, 1);
        check(g.isOut(2), "out at 21 from one source");
        g.changeCommander(2, 0, -30);
        check(g.commander[2][0] == 0 && g.life[2] == 50, "undo gives back only applied damage");

        g.setKilled(3, true);
        check(g.isOut(3), "manual kill");
        g.setKilled(3, false);
        check(!g.isOut(3), "unkill");

        System.out.println("GameStateCheck OK");
    }

    private static void check(boolean ok, String rule) {
        if (!ok) throw new AssertionError("rule broken: " + rule);
    }
}
