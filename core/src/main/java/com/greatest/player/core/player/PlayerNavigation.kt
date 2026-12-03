package com.greatest.player.core.player

/**
 * Player control-strip navigation (S2 ui-polish). Implemented by the phone app, so the
 * shared player never depends on app-specific activities; TV binds nothing.
 */
interface PlayerNavigation {
    fun openGuide()
    fun openHistory()
}
