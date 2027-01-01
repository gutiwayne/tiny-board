package org.futo.inputmethod.latin

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import org.futo.inputmethod.keyboard.Keyboard
import org.futo.inputmethod.latin.common.ComposedData
import org.futo.inputmethod.latin.settings.Settings
import org.futo.inputmethod.latin.settings.SettingsValues
import org.futo.inputmethod.latin.settings.SettingsValuesForSuggestion
import org.futo.inputmethod.latin.uix.SettingsKey
import java.util.Locale

// Tiny Board: upstream decodes swipes with org.futo.ml:swipe-library, which is GPL-3.0 and cannot be
// redistributed together with code under the FUTO Source First License. This stub keeps the interface
// DictionaryFacilitatorImpl expects and never returns suggestions, so swipes are always handled by the
// gesture policy in native/jni/src/suggest/policyimpl/gesture.

val DisplayTop4Setting = SettingsKey(booleanPreferencesKey("swipe_use_top4_suggestions"), true)

data class LayoutInfoForModel(val letters: String) {
    companion object {
        @JvmStatic
        fun buildLayoutInfo(context: Context, keyboard: Keyboard, settingsValues: SettingsValues): LayoutInfoForModel? = null
    }
}

class SwipeDecoderDictionary(val context: Context, val locale: Locale) : Dictionary("swipe", locale) {
    companion object {
        @JvmStatic
        fun updateKeyboard(keyboard: Keyboard) { }

        @JvmStatic
        fun canBeUsed(): Boolean = Settings.getInstance().current.mGestureInputEnabled
    }

    data class PendingLayoutInfo(val layout: LayoutInfoForModel, val tries: List<Long>)

    fun updateKeyboard(pendingLayoutInfo: PendingLayoutInfo) { }

    fun invalidateTries() { }

    fun getSuggestions(
        composedData: ComposedData,
        ngramContext: NgramContext?,
        useHighBeam: Boolean,
        trieWeights: FloatArray
    ): ArrayList<SuggestedWords.SuggestedWordInfo>? = null

    override fun getSuggestions(
        composedData: ComposedData?,
        ngramContext: NgramContext?,
        proximityInfoHandle: Long,
        settingsValuesForSuggestion: SettingsValuesForSuggestion?,
        sessionId: Int,
        weightForLocale: Float,
        inOutWeightOfLangModelVsSpatialModel: FloatArray?
    ): ArrayList<SuggestedWords.SuggestedWordInfo?>? = null

    override fun getNextValidCodePoints(composedData: ComposedData?): ArrayList<Int> = arrayListOf()

    override fun isInDictionary(word: String?): Boolean = false
}
