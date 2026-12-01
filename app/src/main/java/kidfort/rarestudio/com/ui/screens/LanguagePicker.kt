package kidfort.rarestudio.com.ui.screens

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

/**
 * Language picker, shown first on onboarding and again in Settings.
 *
 * 64 languages are offered, in a searchable scrollable list. Each
 * language is shown in its own script plus its English name, so any
 * user can find their language.
 *
 * The main screens are now soft-coded: user-visible text lives in
 * res/values/strings.xml and is looked up with stringResource, so
 * picking a language switches the main screens. The core set of
 * short visible strings is translated for all 64 languages; longer
 * help text and legal paragraphs still fall back to English for
 * now. The note below says this on screen, so nobody is promised
 * a fully translated app.
 *
 * Item 15: on the onboarding language screen the picker shows a
 * Continue button ([showContinue]) that goes to the separate mode
 * screen. In Settings the button is hidden, as before.
 *
 * Item 42: when the picker fills the available height
 * ([fillAvailableHeight]) the language list itself scrolls and
 * takes the remaining space, while the Continue button is NOT
 * rendered here at all: the Language screen renders it in a
 * fixed footer below the picker, so it is always visible and
 * never scrolls away to the end of the 64-language list.
 */
@Composable
fun LanguagePicker(
    modifier: Modifier = Modifier,
    showContinue: Boolean = false,
    onContinue: () -> Unit = {},
    fillAvailableHeight: Boolean = false
) {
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
    Column(modifier = modifier) {
        Text(stringResource(R.string.choose_language), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.languages_offered_note),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(R.string.search_language)) },
            singleLine = true,
            // Round 13 item 93: solid field background, so the
            // search box is opaque like every other row.
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.selected_0_1, LocaleHelper.languageFor(selected).nativeName, LocaleHelper.languageFor(selected).englishName),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(8.dp))
        // Item 42: when the picker fills the available height the
        // list takes the remaining space and scrolls on its own, so
        // the screen's fixed Continue footer never moves. Otherwise
        // the list keeps its old capped height (Settings use).
        LazyColumn(
            modifier = if (fillAvailableHeight) {
                Modifier.fillMaxWidth().weight(1f)
            } else {
                Modifier.fillMaxWidth().heightIn(min = 240.dp, max = 480.dp)
            }
        ) {
            items(filtered, key = { it.code }) { language ->
                val isSelected = selected == language.code
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        // Round 13 item 93: every row is SOLID.
                        // The old rows were transparent, and the
                        // selected row was only a 10 percent alpha
                        // tint over the pink gradient behind the
                        // list, so the whole picker looked
                        // transparent and washed out. Solid
                        // surface in both themes now, and the
                        // selected row gets a solid fill plus a
                        // maroon border and a check icon, so the
                        // choice is unmistakable.
                        .background(
                            color = if (isSelected) MaterialTheme.colorScheme.surfaceContainerHigh
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                        )
                        .border(
                            width = if (isSelected) 1.dp else 0.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else androidx.compose.ui.graphics.Color.Transparent,
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
                        )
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
                        .padding(vertical = 10.dp, horizontal = 12.dp)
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
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                stringResource(R.string.selected_2),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        if (filtered.isEmpty()) {
            Text(
                stringResource(R.string.no_language_matches_that_search),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
        }
        if (showContinue) {
            Spacer(Modifier.height(16.dp))
            kidfort.rarestudio.com.ui.components.GradientButton(
                text = stringResource(R.string.continue_action),
                onClick = onContinue,
                heightDp = 56
            )
        }
    }
}
