package kidfort.rarestudio.com.ui.screens

import android.app.Activity
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kidfort.rarestudio.com.util.LocaleHelper
import kotlinx.coroutines.launch

/**
 * Language picker, shown first on onboarding and again in Settings.
 *
 * 64 languages are offered, in a searchable scrollable list. Each
 * language is shown in its own script plus its English name, so any
 * user can find their language.
 *
 * Honest limit: only the strings in res/values are translated for
 * all 64 languages. Most screens still use hardcoded English text
 * in Kotlin, so picking a language changes the resource strings
 * and the system locale, but the bulk of the screens stays in
 * English until those literals are moved to string resources. The
 * note below says this on screen, so nobody is promised a fully
 * translated app.
 */
@Composable
fun LanguagePicker() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selected by remember { mutableStateOf(LocaleHelper.languageCode(context)) }
    var query by remember { mutableStateOf("") }
    val filtered = remember(query) {
        if (query.isBlank()) {
            LocaleHelper.SUPPORTED
        } else {
            val q = query.trim().lowercase()
            LocaleHelper.SUPPORTED.filter { language ->
                language.nativeName.lowercase().contains(q) ||
                    language.englishName.lowercase().contains(q) ||
                    language.code.lowercase() == q
            }
        }
    }
    Column {
        Text("Choose your language", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "64 languages are offered. The shared strings are translated for all 64. " +
                "Most screens still show English text, because that text is " +
                "written in the app code and has not been moved to translations yet.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Search language") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "Selected: ${LocaleHelper.languageFor(selected).nativeName} (${LocaleHelper.languageFor(selected).englishName})",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(8.dp))
        LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 480.dp)) {
            items(filtered, key = { it.code }) { language ->
                val isSelected = selected == language.code
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            if (isSelected) return@clickable
                            selected = language.code
                            scope.launch {
                                try {
                                    KidFortPreferences(context.applicationContext).setLanguage(language.code)
                                } catch (e: Exception) { /* DataStore write is a record only. */ }
                            }
                            (context as? Activity)?.let { activity ->
                                LocaleHelper.applyAndRestart(activity, language.code)
                            }
                        }
                        .padding(vertical = 10.dp, horizontal = 4.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(language.nativeName, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            language.englishName,
                            style = MaterialTheme.typography.bodySmall,
                            color = LocalKidFortColors.current.textMuted
                        )
                    }
                    if (isSelected) {
                        Text(
                            "Selected",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            Text(
                "No language matches that search.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
        }
    }
}
