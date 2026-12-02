package kidfort.rarestudio.com.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
            ReelsHeaderCard()
            Spacer(Modifier.height(12.dp))
            ReelsControlCard(settings = settings, childId = subjectId, childName = subjectName)
            Spacer(Modifier.height(12.dp))
            ReelsCounterCard(settings = settings, childId = subjectId)
            Spacer(Modifier.height(12.dp))
            ReelsTasksCard(settings = settings, childId = subjectId)
            Spacer(Modifier.height(12.dp))
            ReelsFilterCard(settings = settings)
            Spacer(Modifier.height(24.dp))
        }
        Spacer(Modifier.height(96.dp))
    }
}

/**
 * Item 26, second UI kit: the Reels header, exactly like the kit.
 * A red rounded square with a white play icon, then "Reels
 * Control" and "Set limits, block reels and filter content on
 * supported apps."
 */
@Composable
private fun ReelsHeaderCard() {
    GlassCard {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Movie,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.reels_control),
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.reels_control_desc),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
        }
    }
}

/**
 * Item 26/28, second UI kit: Reels Control with BOTH limits.
 *
 * - Allow Reels: the master switch. Off blocks TikTok, Facebook
 *   and YouTube outright, through the normal enforcement path.
 * - Daily Limit (time): minutes per day in reels apps. Tap the
 *   row to edit. 0 means no time limit.
 * - Reels Limit (count): how many reels per day. Tap the row to
 *   edit. 0 means no count limit.
 *
 * Both limits are enforced, whichever is reached first, and both
 * apply in self mode too. The count is an estimate (30 seconds
 * in a reels app counts as one reel, or one scroll counted by
 * the AccessibilityService, whichever is larger), and the screen
 * says "estimated" next to it.
 */
@Composable
private fun ReelsControlCard(settings: ReelsSettings, childId: String, childName: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val limit by settings.limitFlow(childId).collectAsState(initial = 0)
    val timeLimit by settings.timeLimitFlow(childId).collectAsState(initial = 0)
    val allowed by settings.allowedFlow(childId).collectAsState(initial = true)
    var secondsToday by remember { mutableStateOf(0) }
    var scrollToday by remember { mutableStateOf(0) }
    var bonusToday by remember { mutableStateOf(0) }
    var timeEditorOpen by remember { mutableStateOf(false) }
    var countEditorOpen by remember { mutableStateOf(false) }
    var timeText by remember { mutableStateOf("") }
    var countText by remember { mutableStateOf("") }
    var savedNote by remember { mutableStateOf<String?>(null) }
    // Round 10 item 68: live refresh. The numbers used to freeze
    // at the values read when the card opened, so while Facebook
    // was open the parent saw nothing move. Re-read every 3
    // seconds, the same interval the watch service counts on.
    LaunchedEffect(childId, limit, timeLimit) {
        while (true) {
            secondsToday = settings.secondsToday(childId)
            scrollToday = settings.scrollReelsToday(childId)
            bonusToday = settings.bonusToday(childId)
            kotlinx.coroutines.delay(3000)
        }
    }
    val watched = ReelsGate.effectiveReelsWatched(secondsToday, scrollToday)
    val left = ReelsGate.reelsLeft(limit, secondsToday, bonusToday, scrollToday)
    val minutesWatched = ReelsGate.minutesWatched(secondsToday)
    GlassCard {
        Text(
            stringResource(R.string.reels_control),
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.reels_limit_for_0, childName),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text(
                stringResource(R.string.allow_reels),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.weight(1f)
            )
            Switch(
                checked = allowed,
                onCheckedChange = { enabled ->
                    scope.launch {
                        settings.setAllowed(childId, enabled)
                        savedNote = if (enabled) null
                        else context.getString(R.string.allow_reels_off_note)
                    }
                }
            )
        }
        if (!allowed) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.allow_reels_off_note),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
        }
        Spacer(Modifier.height(12.dp))
        ReelsLimitRow(
            label = stringResource(R.string.reels_daily_time_limit),
            value = if (timeLimit > 0) stringResource(R.string.minutes_a_day, timeLimit)
            else stringResource(R.string.no_time_limit_set),
            expanded = timeEditorOpen,
            onToggle = { timeEditorOpen = !timeEditorOpen },
            editorText = timeText,
            onEditorTextChange = { if (it.all { c -> c.isDigit() }) timeText = it },
            editorLabel = stringResource(R.string.reels_daily_time_limit),
            onSave = {
                val value = timeText.toIntOrNull() ?: 0
                scope.launch {
                    settings.setTimeLimit(childId, value)
                    savedNote = if (value > 0) context.getString(R.string.reels_time_limit_saved_0_minutes_a_day, value)
                    else context.getString(R.string.reels_time_limit_removed)
                    timeEditorOpen = false
                }
            }
        )
        Spacer(Modifier.height(12.dp))
        ReelsLimitRow(
            label = stringResource(R.string.reels_count_limit),
            value = if (limit > 0) stringResource(R.string.reels_a_day, limit)
            else stringResource(R.string.no_count_limit_set),
            expanded = countEditorOpen,
            onToggle = { countEditorOpen = !countEditorOpen },
            editorText = countText,
            onEditorTextChange = { if (it.all { c -> c.isDigit() }) countText = it },
            editorLabel = stringResource(R.string.reels_count_limit),
            onSave = {
                val value = countText.toIntOrNull() ?: 0
                scope.launch {
                    settings.setLimit(childId, value)
                    savedNote = if (value > 0) context.getString(R.string.reels_count_limit_saved_0_reels_a_day, value)
                    else context.getString(R.string.reels_count_limit_removed)
                    countEditorOpen = false
                }
            }
        )
        Spacer(Modifier.height(12.dp))
        Text(
            stringResource(R.string.reels_today_status, watched, minutesWatched),
            style = MaterialTheme.typography.bodyMedium
        )
        if (left >= 0) {
            Text(
                stringResource(R.string.reels_left_0, left),
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Text(
            stringResource(R.string.estimated_means_the_count_comes_from_time_in, ReelsGate.SECONDS_PER_REEL),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        // Round 17 item 103: the reset rule, shown on screen, so
        // the parent can see the count starts again at midnight.
        Text(
            stringResource(R.string.reels_reset_daily_note),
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
        if (savedNote != null) {
            Spacer(Modifier.height(8.dp))
            Text(savedNote!!, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** One kit-2 Reels Control row: label, value, chevron, tap to expand an editor. */
@Composable
private fun ReelsLimitRow(
    label: String,
    value: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    editorText: String,
    onEditorTextChange: (String) -> Unit,
    editorLabel: String,
    onSave: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onToggle() }
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.titleMedium)
                Text(
                    value,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Icon(
                imageVector = Icons.Filled.ChevronRight,
                contentDescription = null,
                tint = LocalKidFortColors.current.textMuted
            )
        }
        if (expanded) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = editorText, onValueChange = onEditorTextChange,
                label = { Text(editorLabel) }, singleLine = true,
                shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            GradientButton(text = stringResource(R.string.save), onClick = onSave)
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
    // Round 10 item 82: the Caption Reader only works when the
    // KidFort AccessibilityService is enabled, and nothing on
    // this screen said so. The parent set keywords, saw no
    // filtering, and the old copy even said reels are not hidden
    // yet. This row shows the live status and, when the service
    // is off, a button that opens the right Accessibility screen.
    // The status is re-read every 2 seconds while the card is
    // visible, so it flips to ON the moment the parent enables
    // the service and comes back.
    var captionReaderOn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            captionReaderOn = try {
                PermissionActions.isGranted(context, PermissionKey.ACCESSIBILITY)
            } catch (e: Exception) { false }
            kotlinx.coroutines.delay(2000)
        }
    }
    GlassCard {
        Text(stringResource(R.string.content_filter), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.caption_reader_status),
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(if (captionReaderOn) R.string.caption_reader_on else R.string.caption_reader_off),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        if (!captionReaderOn) {
            Spacer(Modifier.height(8.dp))
            KidFortSecondaryButton(
                text = stringResource(R.string.caption_reader_enable),
                onClick = { PermissionActions.openSettings(context, PermissionKey.ACCESSIBILITY) }
            )
            val hint = PermissionActions.restrictedSettingsHint(context, PermissionKey.ACCESSIBILITY)
            if (hint != null) {
                Spacer(Modifier.height(4.dp))
                Text(hint, style = MaterialTheme.typography.bodyMedium, color = LocalKidFortColors.current.textMuted)
            }
        }
        Spacer(Modifier.height(12.dp))
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.manage_keywords),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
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
 * - Round 9 item 53: "Show counter now" also persists a pinned
 *   flag in DataStore. The old bug was that the button only showed
 *   the pill once, and the watch service hid it on its next poll
 *   whenever KidFort itself was in the foreground, which is where
 *   the user was when they tapped the button. With the flag set,
 *   the watch keeps re-showing the pill on every poll instead of
 *   hiding it, so it stays visible at the top while a reels app
 *   is open, and "Hide counter" clears the flag again.
 * - Without the overlay permission the card offers "Open overlay
 *   settings" instead, so the button always does something.
 *
 * The overlay itself still appears automatically while a reels
 * app is in the foreground, and the watch service still hides it
 * otherwise and blocks the app when the limit is reached.
 *
 * Round 9 item 55: when the quota is completed (count or time
 * limit reached), a maroon banner on this card says "Your Daily
 * Quota is completed", and the watch service shows the same full
 * screen over any reels app, with no re-show delay, so no more
 * reels can be scrolled past the quota.
 */
@Composable
private fun ReelsCounterCard(settings: ReelsSettings, childId: String) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val limit by settings.limitFlow(childId).collectAsState(initial = 0)
    val counterPinned by settings.counterPinnedFlow.collectAsState(initial = false)
    // Round 12b item 90: the "Show Reels Counter" ON/OFF option.
    // The parent controls the pill themselves now: ON means the
    // pill floats at the top of TikTok, Facebook and YouTube and
    // counts reels live; OFF means no pill anywhere. Persisted in
    // DataStore, so the choice survives restart.
    val counterEnabled by settings.counterEnabledFlow.collectAsState(initial = true)
    var secondsToday by remember { mutableStateOf(0) }
    var scrollToday by remember { mutableStateOf(0) }
    var bonusToday by remember { mutableStateOf(0) }
    var counterShown by remember { mutableStateOf(false) }
    // Round 10 item 68: live refresh. The numbers used to freeze
    // at the values read when the card opened, so while Facebook
    // was open the parent saw nothing move. Re-read every 3
    // seconds, the same interval the watch service counts on.
    LaunchedEffect(childId, limit) {
        while (true) {
            secondsToday = settings.secondsToday(childId)
            scrollToday = settings.scrollReelsToday(childId)
            bonusToday = settings.bonusToday(childId)
            kotlinx.coroutines.delay(3000)
        }
    }
    val watched = ReelsGate.effectiveReelsWatched(secondsToday, scrollToday)
    val left = ReelsGate.reelsLeft(limit, secondsToday, bonusToday, scrollToday)
    val quotaCompleted = limit > 0 && left == 0
    val overlayGranted = PermissionActions.isGranted(context, PermissionKey.OVERLAY)
    GlassCard {
        Text(stringResource(R.string.counter_status), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        // Round 12b item 90: the "Show Reels Counter" ON/OFF
        // option, right at the top of the counter card, so the
        // parent can turn the floating pill on or off themselves.
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.show_reels_counter),
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.show_reels_counter_desc),
                    style = MaterialTheme.typography.bodyMedium,
                    color = LocalKidFortColors.current.textMuted
                )
            }
            Switch(
                checked = counterEnabled,
                onCheckedChange = { enabled ->
                    scope.launch {
                        settings.setCounterEnabled(enabled)
                        if (enabled) {
                            settings.setCounterPinned(true)
                            // The pill is drawn by the watch
                            // service, so make sure it is running
                            // the moment the parent turns the
                            // counter on, even if Android killed it.
                            try {
                                kidfort.rarestudio.com.enforcement.ForegroundWatchService.start(context)
                            } catch (e: Exception) { /* Service start is best effort. */ }
                            counterShown = true
                        } else {
                            settings.setCounterPinned(false)
                            ReelsCounterOverlay.hide()
                            counterShown = false
                        }
                    }
                }
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(
                if (counterEnabled) R.string.counter_enabled_on else R.string.counter_enabled_off
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(8.dp))
        if (quotaCompleted) {
            // Round 9 item 55: the quota completed banner, in the
            // primary pill colour, so the parent sees at once that
            // no more reels can be watched today.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(12.dp)
            ) {
                Column {
                    Text(
                        stringResource(R.string.reels_quota_completed_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.reels_quota_completed_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        Text(
            stringResource(R.string.estimated_reels_watched_today_0, watched) +
                if (left >= 0) stringResource(R.string.reels_left_0, left) else stringResource(R.string.no_limit_set),
            style = MaterialTheme.typography.bodyMedium
        )
        if (limit > 0) {
            // Round 9 item 58: say it on the screen, so the parent
            // knows Facebook Reels block themselves at the quota.
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.reels_auto_block_note),
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
        }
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
                        // Round 10 item 67: the premium two-line
                        // pill, with the live numbers.
                        ReelsCounterOverlay.show(
                            context = context,
                            watched = watched,
                            left = left.coerceAtLeast(0),
                            limit = limit,
                            secondsToday = secondsToday,
                            mode = if (limit > 0) "count" else "watched"
                        )
                        // Round 12b item 90: showing the counter
                        // now also turns the "Show Reels Counter"
                        // option ON, so the pill keeps coming back
                        // on every social media app, not just once.
                        scope.launch { settings.setCounterPinned(true) }
                        scope.launch { settings.setCounterEnabled(true) }
                        counterShown = true
                    },
                    modifier = Modifier.weight(1f)
                )
                KidFortSecondaryButton(
                    text = stringResource(R.string.hide_counter),
                    onClick = {
                        ReelsCounterOverlay.hide()
                        // Round 12b item 90: hiding the counter
                        // also turns the "Show Reels Counter"
                        // option OFF, so the pill stays away.
                        scope.launch { settings.setCounterPinned(false) }
                        scope.launch { settings.setCounterEnabled(false) }
                        counterShown = false
                    },
                    modifier = Modifier.weight(1f)
                )
            }
            if (counterShown || counterPinned) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.counter_pinned_on),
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
