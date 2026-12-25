package com.personalai.app.ui.theme

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.personalai.app.R

/**
 * Vazirmatn — the open-source (SIL OFL 1.1) Persian typeface by Saber
 * Rastikerdar — BUNDLED into the APK. The TTFs live in `res/font/`
 * (materialized from the base64 copies in `fonts/` by
 * `scripts/fetch-fonts.sh` before every build), so Persian renders with the
 * real typeface from the very first launch, fully offline. There is no
 * runtime download and no network dependency anywhere in the typography
 * stack.
 */
object PersianFont {

    /** Installed synchronously from the bundled resources on first use;
     *  observers recompose when it flips (kept a state for API stability). */
    val family = mutableStateOf<FontFamily?>(null)

    /** "bundled" once installed — informational only. */
    val status = mutableStateOf("bundled")

    /** Loads the bundled family. Idempotent, synchronous, offline-only. */
    fun loadBundled() {
        if (family.value != null) return
        runCatching {
            family.value = FontFamily(
                Font(resId = R.font.vazirmatn_regular, weight = FontWeight.Normal),
                Font(resId = R.font.vazirmatn_bold, weight = FontWeight.Bold),
            )
            status.value = "bundled"
        }
    }
}
