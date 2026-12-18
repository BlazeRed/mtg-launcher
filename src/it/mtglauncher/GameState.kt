package it.mtglauncher

/** Game rules only, no Android imports, so it can be checked on the plain JVM (test/GameStateCheck). */
class GameState(@JvmField val players: Int, startingLife: Int) {

    @JvmField val life = IntArray(players) { startingLife }
    @JvmField val poison = IntArray(players)
    /** commander[target][source]: damage dealt to target by source's commander. */
    @JvmField val commander = Array(players) { IntArray(players) }
    @JvmField val killed = BooleanArray(players)
    /** Experience counters: no loss rule, never below 0. */
    @JvmField val experience = IntArray(players)
    /** Commander tax (extra mana to cast the commander), never below 0. */
    @JvmField val tax = IntArray(players)
    /** City's blessing (ascend): once on, per player. */
    @JvmField val ascended = BooleanArray(players)
    /** Monarch and initiative: one holder at a time, -1 = nobody. Taking one moves it. */
    @JvmField var monarch = -1
    @JvmField var initiative = -1

    fun changeLife(p: Int, delta: Int) {
        life[p] += delta
    }

    fun changePoison(p: Int, delta: Int) {
        poison[p] = maxOf(0, poison[p] + delta)
    }

    /** Commander damage also changes life by the amount actually applied (counter never below 0). */
    fun changeCommander(target: Int, source: Int, delta: Int) {
        val before = commander[target][source]
        commander[target][source] = maxOf(0, before + delta)
        life[target] -= commander[target][source] - before
    }

    fun changeExperience(p: Int, delta: Int) {
        experience[p] = maxOf(0, experience[p] + delta)
    }

    fun changeTax(p: Int, delta: Int) {
        tax[p] = maxOf(0, tax[p] + delta)
    }

    /** p takes the monarch from whoever has it; if p already has it, nobody does. */
    fun toggleMonarch(p: Int) {
        monarch = if (monarch == p) -1 else p
    }

    /** Same as the monarch: one holder, moves on take. */
    fun toggleInitiative(p: Int) {
        initiative = if (initiative == p) -1 else p
    }

    fun toggleAscended(p: Int) {
        ascended[p] = !ascended[p]
    }

    fun setKilled(p: Int, k: Boolean) {
        killed[p] = k
    }

    /** Every field as space-separated ints; load() reads them back in the same order. */
    fun save(): String {
        val b = StringBuilder().append(players)
        for (p in 0 until players) {
            b.append(' ').append(life[p]).append(' ').append(poison[p]).append(' ').append(experience[p])
                .append(' ').append(tax[p]).append(' ').append(if (killed[p]) 1 else 0)
                .append(' ').append(if (ascended[p]) 1 else 0)
            for (s in 0 until players) b.append(' ').append(commander[p][s])
        }
        return b.append(' ').append(monarch).append(' ').append(initiative).toString()
    }

    fun isOut(p: Int): Boolean =
        killed[p] || life[p] <= 0 || poison[p] >= POISON_LOSS || commander[p].any { it >= COMMANDER_LOSS }

    companion object {
        const val POISON_LOSS = 10
        const val COMMANDER_LOSS = 21

        /** Throws on a broken string: the caller falls back to a new game. */
        @JvmStatic
        fun load(s: String): GameState {
            val scanner = java.util.Scanner(s)
            val g = GameState(scanner.nextInt(), 0)
            for (p in 0 until g.players) {
                g.life[p] = scanner.nextInt()
                g.poison[p] = scanner.nextInt()
                g.experience[p] = scanner.nextInt()
                g.tax[p] = scanner.nextInt()
                g.killed[p] = scanner.nextInt() == 1
                g.ascended[p] = scanner.nextInt() == 1
                for (q in 0 until g.players) g.commander[p][q] = scanner.nextInt()
            }
            g.monarch = scanner.nextInt()
            g.initiative = scanner.nextInt()
            return g
        }
    }
}
