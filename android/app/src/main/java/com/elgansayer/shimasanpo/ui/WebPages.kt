package com.elgansayer.shimasanpo.ui

import android.content.ActivityNotFoundException
import android.content.Context
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.net.toUri

/** Pages the app links to, published from the repository's `docs/` folder by GitHub Pages. */
object WebPages {
    const val PRIVACY = "https://elgansayer.github.io/shima-sanpo/privacy/"

    /** Opens [url] in an in-app browser tab when the phone has one, otherwise in any browser. */
    fun open(context: Context, url: String): Boolean = try {
        CustomTabsIntent.Builder().setShowTitle(true).build().launchUrl(context, url.toUri())
        true
    } catch (_: ActivityNotFoundException) {
        false
    }
}
