package com.callisto.keys.keyboard.presentation

import android.graphics.Typeface

/**
 * Process-wide cached [Typeface] instances so inflating 35+ [KeyTileView]s never performs
 * repeated native font lookups on the main thread.
 */
internal object CallistoTypefaces {
    val primaryMedium: Typeface by lazy {
        Typeface.create("sans-serif-medium", Typeface.NORMAL)
    }
    val secondaryRegular: Typeface by lazy {
        Typeface.create("sans-serif", Typeface.NORMAL)
    }
}
