package it.mtglauncher

import android.content.SharedPreferences

/** What survives a kill: setup choices, seat colors and names, and the game in progress. */
class Store(private val prefs: SharedPreferences) {

    var players = prefs.getInt("players", DEFAULT_PLAYERS)
    var startingLife = prefs.getInt("life", DEFAULT_LIFE)

    // Per seat, kept across restarts and new games (same people at the table). Shared with tiles/maps.
    val colors = IntArray(6) { prefs.getInt("color$it", Ui.PLAYER[it]) }
    val names = Array(6) { prefs.getString("name$it", null) }

    fun loadGame(): GameState? =
        try {
            prefs.getString("game", null)?.let { GameState.load(it) }
        } catch (e: RuntimeException) {
            // ponytail: broken save (e.g. older format) -> start from setup, nothing else to recover
            null
        }

    fun save(game: GameState?) {
        val e = prefs.edit().putInt("players", players).putInt("life", startingLife)
            .putString("game", game?.save()) // null removes the key
        for (i in colors.indices) e.putInt("color$i", colors[i]).putString("name$i", names[i])
        e.apply()
    }

    /** Back to a fresh install: default seats and setup choices, nothing saved. */
    fun reset() {
        players = DEFAULT_PLAYERS
        startingLife = DEFAULT_LIFE
        for (i in colors.indices) {
            colors[i] = Ui.PLAYER[i]
            names[i] = null
        }
        prefs.edit().clear().apply()
    }

    private companion object {
        const val DEFAULT_PLAYERS = 4
        const val DEFAULT_LIFE = 40
    }
}

/** Shown when seat p has no name. */
internal fun defaultName(p: Int): String = "P${p + 1}"
