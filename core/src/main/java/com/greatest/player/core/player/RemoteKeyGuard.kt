package com.greatest.player.core.player

import android.view.KeyEvent

/** Modifier and autorepeat keys belong to the system, not to our remote mappings. */
internal object RemoteKeyGuard {
    fun shouldDelegate(event: KeyEvent): Boolean =
        event.repeatCount > 0 || !event.hasNoModifiers() || KeyEvent.isModifierKey(event.keyCode)
}
