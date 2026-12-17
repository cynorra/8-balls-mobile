package com.rork.ballsurge.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue

/**
 * Lightweight instant bilingual (TR / EN) UI copy helper synchronized with [I18n.current].
 */
object UiText {
    fun isTurkish(tag: String = I18n.current.value.tag): Boolean =
        tag.equals("tr", ignoreCase = true)

    fun tr(en: String, tr: String, tag: String = I18n.current.value.tag): String =
        if (isTurkish(tag)) tr else en
}

@Composable
fun tx(en: String, tr: String): String {
    val lang by I18n.current.collectAsState()
    return if (lang.tag.equals("tr", ignoreCase = true)) tr else en
}
