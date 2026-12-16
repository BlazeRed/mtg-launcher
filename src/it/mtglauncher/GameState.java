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

    public GameState(int players, int startingLife) {
        this.players = players;
        life = new int[players];
        poison = new int[players];
        commander = new int[players][players];
        killed = new boolean[players];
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

    public void setKilled(int p, boolean k) {
        killed[p] = k;
    }

    public boolean isOut(int p) {
        if (killed[p] || life[p] <= 0 || poison[p] >= POISON_LOSS) return true;
        for (int dmg : commander[p]) if (dmg >= COMMANDER_LOSS) return true;
        return false;
    }
}
