package kidfort.rarestudio.com.ui.screens

import android.app.Activity
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.data.local.KidFortPreferences
import kidfort.rarestudio.com.ui.components.KidFortFilterChip
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.LocaleHelper
import kotlinx.coroutines.launch

/**
 * Language picker, shown first on onboarding and again in Settings.
 *
 * Six languages are offered: English, Urdu, Arabic, Spanish, French
 * and Hindi. Only the strings in res/values are translated for all
 * six. Most screens still use hardcoded English text in Kotlin, so
 * picking a language changes the resource strings and the system
 * locale, but the bulk of the screens stays in English until those
 * literals are moved to string resources. The note below says this
 * on screen, so nobody is promised a fully translated app.
 */
@Composable
fun LanguagePicker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(LocaleHelper.languageCode(context)) }
    Column {
        Text("Choose your language", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "English and Urdu are fully translated for the shared strings. Arabic, Spanish, French and Hindi are " +
                "translated for the same shared strings. Most screens still show English text, because that text is " +
                "written in the app code and has not been moved to translations yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        LocaleHelper.SUPPORTED.chunked(2).forEach { row ->
            Row(modifier = Modifier.fillMaxWidth()) {
                row.forEach { language ->
                    KidFortFilterChip(
                        label = language.nativeName,
                        selected = selected == language.code,
                        onClick = {
                            if (selected == language.code) return@KidFortFilterChip
                            selected = language.code
                            scope.launch {
                                try {
                                    KidFortPreferences(context.applicationContext).setLanguage(language.code)
                                } catch (e: Exception) { /* DataStore write is a record only. */ }
                            }
                            (context as? Activity)?.let { activity ->
                                LocaleHelper.applyAndRestart(activity, language.code)
                            }
                        },
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Selected: ${LocaleHelper.languageFor(selected).nativeName} (${LocaleHelper.languageFor(selected).englishName})",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
            Spacer(Modifier.width(8.dp))
        }
    }
}
