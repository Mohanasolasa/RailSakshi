package com.railsakshi.app.core.util

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.railsakshi.app.domain.model.SupportedLanguage

object LocaleHelper {
    fun applyLanguage(language: SupportedLanguage) {
        val locales = LocaleListCompat.forLanguageTags(language.code)
        AppCompatDelegate.setApplicationLocales(locales)
    }
}
