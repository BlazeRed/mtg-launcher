package it.mtglauncher;

/** Game rules only, no Android imports, so it can be checked on the plain JVM (test/GameStateCheck). */
public class GameState {

    public static final int POISON_LOSS = 10;
    public static final int COMMANDER_LOSS = 21;

    public final int players;
    public final int[] life;
    public final int[] poison;
    /** commander[target][source]: damage dealt to target by source's commander. */
    public final int[][] commander;
    public final boolean[] killed;
    /** Counters with no loss rule, never below 0. Order matches EXTRA_NAMES. */
    public static final String[] EXTRA_NAMES = {"Tax", "Energy", "Exp", "Storm"};
    public final int[][] extra;

    public GameState(int players, int startingLife) {
        this.players = players;
        life = new int[players];
        poison = new int[players];
        commander = new int[players][players];
        killed = new boolean[players];
        extra = new int[players][EXTRA_NAMES.length];
        for (int i = 0; i < players; i++) life[i] = startingLife;
    }

    public void changeLife(int p, int delta) {
        life[p] += delta;
    }

    public void changePoison(int p, int delta) {
        poison[p] = Math.max(0, poison[p] + delta);
    }

    /** Commander damage also changes life by the amount actually applied (counter never below 0). */
    public void changeCommander(int target, int source, int delta) {
        int before = commander[target][source];
        commander[target][source] = Math.max(0, before + delta);
        life[target] -= commander[target][source] - before;
    }

    public void changeExtra(int p, int counter, int delta) {
        extra[p][counter] = Math.max(0, extra[p][counter] + delta);
    }

    public void setKilled(int p, boolean k) {
        killed[p] = k;
    }

    public boolean isOut(int p) {
        if (killed[p] || life[p] <= 0 || poison[p] >= POISON_LOSS) return true;
        for (int dmg : commander[p]) if (dmg >= COMMANDER_LOSS) return true;
        return false;
    }
}
