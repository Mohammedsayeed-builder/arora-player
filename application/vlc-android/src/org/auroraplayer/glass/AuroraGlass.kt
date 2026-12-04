/*
 * ************************************************************************
 *  AuroraGlass.kt
 * *************************************************************************
 * Copyright © 2026 Aurora Player authors
 * This program is free software; you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation; either version 2 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program; if not, write to the Free Software
 * Foundation, Inc., 51 Franklin Street, Fifth Floor, Boston MA 02110-1301, USA.
 * **************************************************************************
 *
 *
 */

package org.auroraplayer.glass

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.annotation.DrawableRes
import org.videolan.tools.Settings
import org.videolan.vlc.R

/** How much of the glass effect the device can afford right now (design-glass.md 3.1). */
enum class GlassTier { SOLID, FROSTED, BLUR }

/** User choice for glass effects, exposed in Appearance settings. */
enum class GlassPref(val key: String) {
    AUTO("auto"),
    ON("on"),
    OFF("off");

    companion object {
        fun from(value: String?): GlassPref = values().firstOrNull { it.key == value } ?: AUTO
    }
}

/** Which of the three glass weights a surface asks for (design-glass.md 4.2). */
enum class GlassWeight { THIN, REGULAR, THICK }

/**
 * Resolves the glass tier and the matching panel drawable.
 *
 * Rule zero of design-glass.md: the look must never cost readability, battery or
 * smooth playback, so every caller gets a drawable that works without blur.
 * Tier B (real blur) is not wired to a blur library yet; it falls back to the
 * frosted drawable until the owner approves the dependency.
 */
object AuroraGlass {

    const val KEY_GLASS_EFFECTS = "glass_effects"

    fun resolveTier(context: Context, pref: GlassPref, overVideo: Boolean): GlassTier {
        if (pref == GlassPref.OFF) return GlassTier.SOLID
        val power = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (power?.isPowerSaveMode == true || activityManager?.isLowRamDevice == true) return GlassTier.SOLID
        // The video surface cannot be blurred, and real blur needs API 31+.
        if (overVideo || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return GlassTier.FROSTED
        return GlassTier.BLUR
    }

    fun tierFor(context: Context, overVideo: Boolean = false): GlassTier {
        val stored = Settings.getInstance(context).getString(KEY_GLASS_EFFECTS, GlassPref.AUTO.key)
        return resolveTier(context, GlassPref.from(stored), overVideo)
    }

    @DrawableRes
    fun panelRes(tier: GlassTier, weight: GlassWeight): Int = when (tier) {
        GlassTier.SOLID -> R.drawable.aurora_glass_panel_solid
        GlassTier.FROSTED, GlassTier.BLUR -> when (weight) {
            GlassWeight.THIN -> R.drawable.aurora_glass_panel_thin
            GlassWeight.REGULAR -> R.drawable.aurora_glass_panel_regular
            GlassWeight.THICK -> R.drawable.aurora_glass_panel_thick
        }
    }

    @DrawableRes
    fun panelRes(context: Context, weight: GlassWeight, overVideo: Boolean = false): Int =
            panelRes(tierFor(context, overVideo), weight)
}
