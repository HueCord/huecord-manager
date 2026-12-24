package app.huecord.manager.domain.manager

import android.app.Activity
import android.app.LocaleManager
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import androidx.annotation.StringRes
import app.huecord.manager.R

enum class Language(val tag: String?, @StringRes val labelRes: Int) {
    SYSTEM(null, R.string.language_system),
    PORTUGUESE("pt-BR", R.string.language_portuguese),
    ENGLISH("en-US", R.string.language_english),
    SPANISH("es", R.string.language_spanish),
    ;

    companion object {
        fun of(tags: String): Language {
            val wanted = tags.substringBefore(',').substringBefore('-')
            return entries.firstOrNull { it.tag?.substringBefore('-') == wanted } ?: SYSTEM
        }
    }
}

class LanguageManager(private val context: Context, private val prefs: PreferenceManager) {

    private val system = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        context.getSystemService(LocaleManager::class.java)
    } else {
        null
    }

    val current: Language
        get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && system != null) {
            Language.of(system.applicationLocales.toLanguageTags())
        } else {
            prefs.language
        }

    fun select(language: Language, activity: Activity?) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && system != null) {
            system.applicationLocales = LocaleList.forLanguageTags(language.tag.orEmpty())
            return
        }
        prefs.language = language
        useInApp(language.tag?.let(LocaleList::forLanguageTags) ?: Resources.getSystem().configuration.locales)
        activity?.recreate()
    }

    fun restore() {
        chosenLocales()?.let(::useInApp)
    }

    fun activityOverride(): Configuration? = chosenLocales()?.let { locales ->
        Configuration().apply {
            fontScale = 0f
            setLocales(locales)
        }
    }

    private fun chosenLocales(): LocaleList? =
        if (system == null) prefs.language.tag?.let(LocaleList::forLanguageTags) else null

    @Suppress("DEPRECATION")
    private fun useInApp(locales: LocaleList) {
        LocaleList.setDefault(locales)
        val resources = context.resources
        val configuration = Configuration(resources.configuration).apply { setLocales(locales) }
        resources.updateConfiguration(configuration, resources.displayMetrics)
    }
}
