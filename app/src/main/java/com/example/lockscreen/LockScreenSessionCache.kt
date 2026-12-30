package com.example.lockscreen

import android.graphics.Bitmap

/**
 * Process-scoped in-memory cache of the active 3D Depth Lock Screen bitmaps.
 *
 * Ensures [LockScreenActivity] renders the complete background + foreground cutout
 * on Frame 1 when waking from the Power button with zero loading blink or delay.
 */
class LockScreenSessionCache {
    @Volatile
    var wallpaperId: String? = null
        private set

    @Volatile
    var baseBitmap: Bitmap? = null
        private set

    @Volatile
    var foregroundBitmap: Bitmap? = null
        private set

    @Volatile
    var autoClockDark: Boolean = false
        private set

    fun update(
        wallpaperId: String,
        base: Bitmap?,
        foreground: Bitmap?,
        autoClockDark: Boolean,
    ) {
        this.wallpaperId = wallpaperId
        if (base != null && !base.isRecycled) {
            this.baseBitmap = base
        }
        this.foregroundBitmap = if (foreground != null && !foreground.isRecycled) foreground else null
        this.autoClockDark = autoClockDark
    }

    fun clearForegroundOnly() {
        this.foregroundBitmap = null
    }
}
