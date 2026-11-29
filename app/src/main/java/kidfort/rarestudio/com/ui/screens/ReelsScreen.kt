package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kidfort.rarestudio.com.data.local.ReelsPlatform
import kidfort.rarestudio.com.data.local.ReelsSettings
import kidfort.rarestudio.com.enforcement.PermissionActions
import kidfort.rarestudio.com.enforcement.PermissionKey
import kidfort.rarestudio.com.enforcement.ReelsCounterOverlay
import kidfort.rarestudio.com.enforcement.ReelsGate
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kotlinx.coroutines.launch
import androidx.compose.ui.res.stringResource
import kidfort.rarestudio.com.R

/**
 * Reels control for the selected child, or for the person using
 * this phone themselves when no child is selected (self mode).
 *
 * Limit: the parent sets how many reels the child may watch a day,
 * across TikTok, Facebook and YouTube. In self mode the same limit
 * applies to the person who set it: they may only watch that many
 * reels, and more reels unlock only by completing an assigned task
 * first. The count has two signals, whichever is larger: the time
 * estimate (every 30 seconds in a reels app counts as one reel)
 * and the scroll count from the AccessibilityService. The screen
 * says "estimated" next to the number, because the apps do not
 * report individual reels to KidFort. When the count reaches the
 * limit, the reels apps are blocked through the normal enforcement
 * path and the block screen says the reels limit is reached. A
 * limit of 0 means no limit is set.
 *
 * Task gate: the parent adds a task. Completing a task is the
 * parent's call, never the child's tap: only the parent marking a
 * task done grants 10 extra reels for today. In self mode the user
 * is the parent, so they mark their own task done after they
 * finish it.
 *
 * Keyword filter: blocked keywords can be set once for all
 * platforms, or separately per platform, and a platform can be set
 * to educational only. KidFort cannot read captions inside
 * TikTok, Facebook or YouTube, so these keywords do not hide
 * individual reels today. They are stored here, the matching
 * function exists in ReelsGate, and the screen says this plainly.
 * Do not read this screen as proof that a funny reel was hidden.
 */
@Composable
fun ReelsScreen(viewModel: KidFortViewModel, onBack: () -> Unit) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val settings = remember { ReelsSettings(context.applicationContext) }
    val child = state.selectedChild
    // Self mode: no child profile, so the reels limit and tasks
    // belong to the person using this phone themselves.
    val subjectId = child?.id ?: ReelsSettings.SELF_ID
    val subjectName = child?.name ?: stringResource(R.string.yourself_name)

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = stringResource(R.string.reels), onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            ReelsLimitCard(settings = settings, childId = subjectId, childName = subjectName)
            Spacer(Modifier.height(12.dp))
            ReelsCounterCard(settings = settings, childId = subjectId)
            Spacer(Modifier.height(12.dp))
            ReelsTasksCard(settings = settings, childId = subjectId)
            Spacer(Modifier.height(12.dp))
            ReelsFilterCard(settings = settings)
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ReelsLimitCard(settings: ReelsSettings, childId: String, childName: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val limit by settings.limitFlow(childId).collectAsState(initial = 0)
    var limitText by remember { mutableStateOf("") }
    var secondsToday by remember { mutableStateOf(0) }
    var scrollToday by remember { mutableStateOf(0) }
    var bonusToday by remember { mutableStateOf(0) }
    var savedNote by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(childId, limit) {
        if (limitText.isEmpty()) limitText = if (limit > 0) limit.toString() else ""
        secondsToday = settings.secondsToday(childId)
        scrollToday = settings.scrollReelsToday(childId)
        bonusToday = settings.bonusToday(childId)
    }
    val watched = ReelsGate.effectiveReelsWatched(secondsToday, scrollToday)
    val left = ReelsGate.reelsLeft(limit, secondsToday, bonusToday, scrollToday)
    GlassCard {
        Text(stringResource(R.string.reels_limit_for_0, childName), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.how_many_reels_0_may_watch_today_across_tikto, childName),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.estimated_reels_watched_today_0, watched) +
                if (left >= 0) stringResource(R.string.reels_left_0, left) else stringResource(R.string.no_limit_set),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            stringResource(R.string.estimated_means_the_count_comes_from_time_in, ReelsGate.SECONDS_PER_REEL),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        if (bonusToday > 0) {
            Text(
                stringResource(R.string.bonus_reels_from_completed_tasks_today_0, bonusToday),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        if (childId == ReelsSettings.SELF_ID) {
            Text(
                stringResource(R.string.self_mode_task_note),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = limitText, onValueChange = { if (it.all { c -> c.isDigit() }) limitText = it },
            label = { Text(stringResource(R.string.reels_per_day_0_means_no_limit)) }, singleLine = true,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GradientButton(
            text = stringResource(R.string.save_reels_limit),
            onClick = {
                val value = limitText.toIntOrNull() ?: 0
                scope.launch {
                    settings.setLimit(childId, value)
                    savedNote = if (value > 0) context.getString(R.string.reels_limit_saved_0_reels_a_day, value)
                    else context.getString(R.string.reels_limit_removed_reels_are_not_limited)
                }
            }
        )
        if (savedNote != null) {
            Spacer(Modifier.height(8.dp))
            Text(savedNote!!, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ReelsTasksCard(settings: ReelsSettings, childId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val tasks by settings.tasksFlow(childId).collectAsState(initial = emptyList())
    var taskTitle by remember { mutableStateOf("") }
    var taskNote by remember { mutableStateOf<String?>(null) }
    GlassCard {
        Text(stringResource(R.string.tasks_that_unlock_reels), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.assign_a_proper_task_first_when_you_mark_it_d, ReelsGate.BONUS_PER_TASK),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        if (tasks.isEmpty()) {
            Text(
                stringResource(R.string.no_tasks_assigned_yet),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
        }
        for (task in tasks) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Text(
                    task.title + if (task.done) stringResource(R.string.done) else "",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                if (!task.done) {
                    KidFortSecondaryButton(
                        text = stringResource(R.string.mark_done),
                        onClick = {
                            scope.launch {
                                settings.completeTask(childId, task.id)
                                taskNote = context.getString(R.string.task_done_0_extra_reels_unlocked_for_today, ReelsGate.BONUS_PER_TASK)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(0.45f)
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = taskTitle, onValueChange = { taskTitle = it },
            label = { Text(stringResource(R.string.new_task_for_example_finish_homework)) }, singleLine = true,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GradientButton(
            text = stringResource(R.string.assign_task),
            onClick = {
                val title = taskTitle.trim()
                if (title.isEmpty()) return@GradientButton
                scope.launch {
                    settings.addTask(childId, title)
                    taskTitle = ""
                    taskNote = context.getString(R.string.task_assigned_it_unlocks_reels_only_when_you)
                }
            }
        )
        if (taskNote != null) {
            Spacer(Modifier.height(8.dp))
            Text(taskNote!!, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ReelsFilterCard(settings: ReelsSettings) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val globalKeywords by settings.globalKeywordsFlow().collectAsState(initial = emptyList())
    var globalText by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    var savedNote by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(globalKeywords) {
        if (!loaded) {
            globalText = globalKeywords.joinToString(", ")
            loaded = true
        }
    }
    GlassCard {
        Text(stringResource(R.string.reels_keyword_filter), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.block_reels_by_words_in_their_captions_for_ex),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = globalText, onValueChange = { globalText = it },
            label = { Text(stringResource(R.string.blocked_keywords_for_all_platforms_separated)) }, singleLine = false,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GradientButton(
            text = stringResource(R.string.save_keywords),
            onClick = {
                scope.launch {
                    settings.setGlobalKeywords(globalText)
                    savedNote = context.getString(R.string.keywords_saved_they_do_not_hide_reels_yet_for)
                }
            }
        )
        if (savedNote != null) {
            Spacer(Modifier.height(8.dp))
            Text(savedNote!!, style = MaterialTheme.typography.bodyMedium)
        }
        Spacer(Modifier.height(16.dp))
        ReelsPlatform.entries.forEach { platform ->
            ReelsPlatformFilterRow(settings = settings, platform = platform)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ReelsPlatformFilterRow(settings: ReelsSettings, platform: ReelsPlatform) {
    val scope = rememberCoroutineScope()
    val keywords by settings.platformKeywordsFlow(platform.id).collectAsState(initial = emptyList())
    val educationalOnly by settings.educationalOnlyFlow(platform.id).collectAsState(initial = false)
    var text by remember { mutableStateOf("") }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(keywords) {
        if (!loaded) {
            text = keywords.joinToString(", ")
            loaded = true
        }
    }
    Text(platform.label, style = MaterialTheme.typography.titleMedium)
    Spacer(Modifier.height(8.dp))
    OutlinedTextField(
        value = text, onValueChange = { text = it },
        label = { Text(stringResource(R.string.blocked_keywords_for_0_separated_by_commas, platform.label)) }, singleLine = false,
        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            stringResource(R.string.only_educational_and_learning_reels),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(
            checked = educationalOnly,
            onCheckedChange = { enabled ->
                scope.launch { settings.setEducationalOnly(platform.id, enabled) }
            }
        )
    }
    Spacer(Modifier.height(8.dp))
    KidFortSecondaryButton(
        text = stringResource(R.string.save_0_filter, platform.label),
        onClick = {
            scope.launch { settings.setPlatformKeywords(platform.id, text) }
        }
    )
    Text(
        stringResource(R.string.educational_only_is_saved_but_kidfort_cannot),
        style = MaterialTheme.typography.bodyMedium,
        color = LocalKidFortColors.current.textMuted
    )
}

/**
 * Item 19: the reels counter, visible in the app.
 *
 * The floating counter overlay already existed, but it could only
 * appear when the watch service, UsageStats, the overlay
 * permission and a set limit all lined up at once, and there was
 * no way in the app to see it or test it. That is why the user
 * said it does not exist. This card makes it visible:
 *
 * - It shows the live count (watched / left, same numbers as the
 *   limit card) and whether the overlay permission is granted.
 * - "Show counter now" calls ReelsCounterOverlay.show() directly,
 *   so the parent can see the small rounded chip at the top of the
 *   screen immediately, without opening TikTok first. Hide removes
 *   it again.
 * - Without the overlay permission the card offers "Open overlay
 *   settings" instead, so the button always does something.
 *
 * The overlay itself still appears automatically while a reels
 * app is in the foreground, and the watch service still hides it
 * otherwise and blocks the app when the limit is reached.
 */
@Composable
private fun ReelsCounterCard(settings: ReelsSettings, childId: String) {
    val context = LocalContext.current
    val limit by settings.limitFlow(childId).collectAsState(initial = 0)
    var secondsToday by remember { mutableStateOf(0) }
    var scrollToday by remember { mutableStateOf(0) }
    var bonusToday by remember { mutableStateOf(0) }
    var counterShown by remember { mutableStateOf(false) }
    LaunchedEffect(childId, limit) {
        secondsToday = settings.secondsToday(childId)
        scrollToday = settings.scrollReelsToday(childId)
        bonusToday = settings.bonusToday(childId)
    }
    val watched = ReelsGate.effectiveReelsWatched(secondsToday, scrollToday)
    val left = ReelsGate.reelsLeft(limit, secondsToday, bonusToday, scrollToday)
    val overlayGranted = PermissionActions.isGranted(context, PermissionKey.OVERLAY)
    GlassCard {
        Text(stringResource(R.string.counter_status), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.estimated_reels_watched_today_0, watched) +
                if (left >= 0) stringResource(R.string.reels_left_0, left) else stringResource(R.string.no_limit_set),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            stringResource(R.string.counter_shows_while_reels_open),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        if (overlayGranted) {
            Text(
                stringResource(R.string.overlay_permission_granted),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
            Spacer(Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GradientButton(
                    text = stringResource(R.string.show_counter_now),
                    onClick = {
                        ReelsCounterOverlay.show(context, watched, left, left == 0 && limit > 0)
                        counterShown = true
                    },
                    modifier = Modifier.weight(1f)
                )
                KidFortSecondaryButton(
                    text = stringResource(R.string.hide_counter),
                    onClick = {
                        ReelsCounterOverlay.hide()
                        counterShown = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (counterShown) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.counter_visible_now),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
        } else {
            Text(
                stringResource(R.string.counter_needs_overlay),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
            Spacer(Modifier.height(12.dp))
            KidFortSecondaryButton(
                text = stringResource(R.string.open_overlay_settings),
                onClick = { PermissionActions.openSettings(context, PermissionKey.OVERLAY) }
            )
        }
    }
}
