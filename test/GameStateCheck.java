import it.mtglauncher.GameState;
import it.mtglauncher.Seats;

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

        g.changeExperience(3, 2);
        g.changeExperience(3, -5);
        check(g.experience[3] == 0 && !g.isOut(3), "experience not below 0, no loss rule");
        g.changeTax(3, 2);
        g.changeTax(3, -4);
        check(g.tax[3] == 0, "commander tax not below 0");

        g.toggleMonarch(1);
        g.toggleMonarch(2);
        check(g.monarch == 2, "monarch moves to the new holder");
        g.toggleMonarch(2);
        check(g.monarch == -1, "monarch off when the holder toggles it");
        g.toggleInitiative(0);
        g.toggleInitiative(3);
        check(g.initiative == 3, "initiative moves to the new holder");
        g.toggleAscended(1);
        g.toggleAscended(2);
        check(g.ascended[1] && g.ascended[2], "ascend is per player");

        String saved = g.save();
        GameState back = GameState.load(saved);
        check(back.save().equals(saved) && back.commander[2][1] == 20 && back.ascended[2] && back.initiative == 3,
            "save/load round trip");

        // A literal save from 1.0.1: a game saved on a device must survive every update.
        String v101 = "2 33 3 1 2 0 1 0 20 40 0 0 0 1 0 1 0 1 -1";
        GameState old = GameState.load(v101);
        check(old.players == 2 && old.life[0] == 33 && old.poison[0] == 3 && old.experience[0] == 1 && old.tax[0] == 2
            && old.ascended[0] && !old.killed[0] && old.commander[0][1] == 20 && old.life[1] == 40 && old.killed[1]
            && old.commander[1][0] == 1 && old.monarch == 1 && old.initiative == -1 && old.save().equals(v101),
            "1.0.1 save format");

        for (int n = 2; n <= 6; n++) checkSeats(n);

        System.out.println("GameStateCheck OK");
    }

    /** Seats cover the table without overlaps, and each player sees their own seat at the bottom. */
    private static void checkSeats(int n) {
        float[][] s = Seats.of(n);
        float area = 0;
        for (int p = 0; p < n; p++) {
            area += s[p][Seats.W] * s[p][Seats.H];
            for (int q = p + 1; q < n; q++) {
                float ox = Math.min(s[p][0] + s[p][2], s[q][0] + s[q][2]) - Math.max(s[p][0], s[q][0]);
                float oy = Math.min(s[p][1] + s[p][3], s[q][1] + s[q][3]) - Math.max(s[p][1], s[q][1]);
                check(ox <= 1e-4f || oy <= 1e-4f, n + " players: seats " + p + " and " + q + " overlap");
            }
            float[] own = Seats.seen(s, (int) s[p][Seats.ROT])[p];
            check(Math.abs(own[Seats.Y] + own[Seats.H] - 1) < 1e-4f, n + " players: seat " + p + " not at the bottom");
        }
        float[] c = Seats.center(s);
        int touching = 0;
        for (int p = 0; p < n; p++) {
            boolean inX = c[0] >= s[p][0] - 1e-4f && c[0] <= s[p][0] + s[p][2] + 1e-4f;
            boolean inY = c[1] >= s[p][1] - 1e-4f && c[1] <= s[p][1] + s[p][3] + 1e-4f;
            boolean strictly = c[0] > s[p][0] + 1e-4f && c[0] < s[p][0] + s[p][2] - 1e-4f
                && c[1] > s[p][1] + 1e-4f && c[1] < s[p][1] + s[p][3] - 1e-4f;
            check(!strictly, n + " players: menu button inside seat " + p);
            if (inX && inY) touching++;
        }
        check(touching >= 2, n + " players: menu button not where tiles meet");
        check(Math.abs(area - 1) < 1e-4f, n + " players: seats do not cover the table");
    }

    private static void check(boolean ok, String rule) {
        if (!ok) throw new AssertionError("rule broken: " + rule);
    }
}
