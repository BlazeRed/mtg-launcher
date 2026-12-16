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
    /** Experience counters: no loss rule, never below 0. */
    public final int[] experience;
    /** Commander tax (extra mana to cast the commander), never below 0. */
    public final int[] tax;
    /** City's blessing (ascend): once on, per player. */
    public final boolean[] ascended;
    /** Monarch and initiative: one holder at a time, -1 = nobody. Taking one moves it. */
    public int monarch = -1, initiative = -1;

    public GameState(int players, int startingLife) {
        this.players = players;
        life = new int[players];
        poison = new int[players];
        commander = new int[players][players];
        killed = new boolean[players];
        experience = new int[players];
        tax = new int[players];
        ascended = new boolean[players];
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

    public void changeExperience(int p, int delta) {
        experience[p] = Math.max(0, experience[p] + delta);
    }

    public void changeTax(int p, int delta) {
        tax[p] = Math.max(0, tax[p] + delta);
    }

    /** p takes the monarch from whoever has it; if p already has it, nobody does. */
    public void toggleMonarch(int p) {
        monarch = monarch == p ? -1 : p;
    }

    /** Same as the monarch: one holder, moves on take. */
    public void toggleInitiative(int p) {
        initiative = initiative == p ? -1 : p;
    }

    public void toggleAscended(int p) {
        ascended[p] = !ascended[p];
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
