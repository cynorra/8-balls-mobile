package com.rork.ballsurge.i18n

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.text.NumberFormat
import java.util.Locale

object I18n {
    enum class Status { COMPLETE, IN_PROGRESS }

    data class Lang(
        val tag: String,
        val native: String,
        val english: String,
        val status: Status = Status.COMPLETE,
        val rtl: Boolean = false,
    )

    val languages: List<Lang> = listOf(
        Lang("en", "English", "English"),
        Lang("tr", "Türkçe", "Turkish"),
        Lang("es", "Español", "Spanish"),
        Lang("de", "Deutsch", "German"),
        Lang("fr", "Français", "French"),
        Lang("pt", "Português", "Portuguese"),
        Lang("it", "Italiano", "Italian"),
        Lang("ru", "Русский", "Russian"),
        Lang("ar", "العربية", "Arabic", rtl = true),
    )

    private val english = languages.first()
    private val _current = MutableStateFlow(english)
    val current: StateFlow<Lang> = _current.asStateFlow()

    private val _locale = MutableStateFlow(Locale.ENGLISH)
    val locale: StateFlow<Locale> = _locale.asStateFlow()

    private var app: Context? = null
    @Volatile
    private var res: Resources? = null

    fun init(context: Context, preference: String) {
        app = context.applicationContext
        apply(preference)
    }

    fun apply(preference: String) {
        val chosen = if (preference.isBlank() || preference == "auto") {
            detect()
        } else {
            languages.firstOrNull { it.tag.equals(preference, ignoreCase = true) } ?: english
        }
        val loc = Locale.forLanguageTag(chosen.tag)
        _current.value = chosen
        _locale.value = loc
        app?.let { ctx ->
            val cfg = Configuration(ctx.resources.configuration)
            cfg.setLocale(loc)
            res = ctx.createConfigurationContext(cfg).resources
        }
    }

    fun detect(): Lang {
        val code = Locale.getDefault().language
        return languages.firstOrNull { it.tag.equals(code, ignoreCase = true) } ?: english
    }

    fun s(@StringRes id: Int, vararg args: Any): String {
        val r = res ?: app?.resources ?: return ""
        return try {
            if (args.isEmpty()) r.getString(id) else r.getString(id, *args)
        } catch (_: Exception) {
            ""
        }
    }

    fun number(n: Long): String = try {
        NumberFormat.getIntegerInstance(_locale.value).format(n)
    } catch (_: Exception) {
        n.toString()
    }

    fun upper(text: String): String = text.uppercase(_locale.value)
}

@Composable
fun L(@StringRes id: Int, vararg args: Any): String {
    val lang by I18n.current.collectAsState()
    val resolved = I18n.s(id, *args)
    if (resolved.isNotEmpty()) return resolved.also { lang.tag }
    val ctx = LocalContext.current
    return try {
        if (args.isEmpty()) ctx.getString(id) else ctx.getString(id, *args)
    } catch (_: Exception) {
        ""
    }
}

val LocalAppLanguage = staticCompositionLocalOf { I18n.languages.first() }

@Composable
fun LocalizedRoot(content: @Composable () -> Unit) {
    val lang by I18n.current.collectAsState()
    CompositionLocalProvider(LocalAppLanguage provides lang) {
        content()
    }
}
