package eu.kanade.tachiyomi.extension.all.komga

import android.widget.Toast
import androidx.preference.EditTextPreference
import androidx.preference.PreferenceScreen
import keiyoushi.utils.tryParse
import keiyoushi.utils.tryParseDate
import java.time.format.DateTimeFormatter
import kotlin.time.Instant

private val formatterDate = DateTimeFormatter.ofPattern("yyyy-MM-dd")

fun parseDate(date: String) = formatterDate.tryParseDate(date).takeIf {
    it != 0L
} ?: Instant.tryParse(date)

fun PreferenceScreen.addEditTextPreference(
    title: String,
    default: String,
    summary: String,
    getSummary: (String) -> String = { summary },
    dialogMessage: String? = null,
    inputType: Int? = null,
    validate: ((String) -> Boolean)? = null,
    validationMessage: String? = null,
    key: String = title,
    restartRequired: Boolean = false,
    onComplete: (String) -> Unit = {},
) {
    EditTextPreference(context).apply {
        this.key = key
        this.title = title
        this.summary = summary
        this.setDefaultValue(default)
        dialogTitle = title
        this.dialogMessage = dialogMessage

        // Suwayomi has no Android text watchers; validate through the preference callback.
        setOnPreferenceChangeListener { _, newValue ->
            try {
                val text = newValue as String
                val result = text.isBlank() || validate?.invoke(text) ?: true

                if (restartRequired && result) {
                    Toast.makeText(context, "Restart Tachiyomi to apply new setting.", Toast.LENGTH_LONG).show()
                }

                if (result) {
                    onComplete(text)
                    this.summary = getSummary(text)
                }
                result
            } catch (e: Exception) {
                e.printStackTrace()
                false
            }
        }
    }.also(::addPreference)
}
