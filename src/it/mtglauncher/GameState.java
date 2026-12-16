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

    /** Every field as space-separated ints; load() reads them back in the same order. */
    public String save() {
        StringBuilder b = new StringBuilder().append(players);
        for (int p = 0; p < players; p++) {
            b.append(' ').append(life[p]).append(' ').append(poison[p]).append(' ').append(experience[p])
                .append(' ').append(tax[p]).append(' ').append(killed[p] ? 1 : 0).append(' ').append(ascended[p] ? 1 : 0);
            for (int s = 0; s < players; s++) b.append(' ').append(commander[p][s]);
        }
        return b.append(' ').append(monarch).append(' ').append(initiative).toString();
    }

    /** Throws on a broken string: the caller falls back to a new game. */
    public static GameState load(String s) {
        java.util.Scanner in = new java.util.Scanner(s);
        GameState g = new GameState(in.nextInt(), 0);
        for (int p = 0; p < g.players; p++) {
            g.life[p] = in.nextInt();
            g.poison[p] = in.nextInt();
            g.experience[p] = in.nextInt();
            g.tax[p] = in.nextInt();
            g.killed[p] = in.nextInt() == 1;
            g.ascended[p] = in.nextInt() == 1;
            for (int q = 0; q < g.players; q++) g.commander[p][q] = in.nextInt();
        }
        g.monarch = in.nextInt();
        g.initiative = in.nextInt();
        return g;
    }

    public boolean isOut(int p) {
        if (killed[p] || life[p] <= 0 || poison[p] >= POISON_LOSS) return true;
        for (int dmg : commander[p]) if (dmg >= COMMANDER_LOSS) return true;
        return false;
    }
}
