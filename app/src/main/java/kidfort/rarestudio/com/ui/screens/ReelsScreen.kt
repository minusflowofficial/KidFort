package kidfort.rarestudio.com.ui.screens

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
import kidfort.rarestudio.com.enforcement.ReelsGate
import kidfort.rarestudio.com.ui.KidFortViewModel
import kidfort.rarestudio.com.ui.components.GlassCard
import kidfort.rarestudio.com.ui.components.GradientButton
import kidfort.rarestudio.com.ui.components.KidFortSecondaryButton
import kidfort.rarestudio.com.ui.components.KidFortTopBar
import kidfort.rarestudio.com.ui.theme.LocalKidFortColors
import kotlinx.coroutines.launch

/**
 * Reels control for the selected child.
 *
 * Limit: the parent sets how many reels the child may watch a day,
 * across TikTok, Facebook and YouTube. The count is an estimate:
 * every 30 seconds in a reels app counts as one reel watched, and
 * the screen says "estimated" next to the number, because the apps
 * do not report individual reels to KidFort. When the estimated
 * count reaches the limit, the reels apps are blocked through the
 * normal enforcement path and the block screen says the reels
 * limit is reached. A limit of 0 means no limit is set.
 *
 * Task gate: the parent adds a task. Completing a task is the
 * parent's call, never the child's tap: only the parent marking a
 * task done grants 10 extra reels for today.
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
    val scope = rememberCoroutineScope()
    val child = state.selectedChild

    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        KidFortTopBar(title = "Reels", onBackClick = onBack)
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            if (child == null) {
                GlassCard {
                    Text("No child selected.", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Add a child on the Children screen first. Reels limits, tasks and filters apply to the selected child.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = LocalKidFortColors.current.textMuted
                    )
                }
            } else {
                ReelsLimitCard(settings = settings, childId = child.id, childName = child.name)
                Spacer(Modifier.height(12.dp))
                ReelsTasksCard(settings = settings, childId = child.id)
                Spacer(Modifier.height(12.dp))
                ReelsFilterCard(settings = settings)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ReelsLimitCard(settings: ReelsSettings, childId: String, childName: String) {
    val scope = rememberCoroutineScope()
    val limit by settings.limitFlow(childId).collectAsState(initial = 0)
    var limitText by remember { mutableStateOf("") }
    var secondsToday by remember { mutableStateOf(0) }
    var bonusToday by remember { mutableStateOf(0) }
    var savedNote by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(childId, limit) {
        if (limitText.isEmpty()) limitText = if (limit > 0) limit.toString() else ""
        secondsToday = settings.secondsToday(childId)
        bonusToday = settings.bonusToday(childId)
    }
    val watched = ReelsGate.estimatedReelsWatched(secondsToday)
    val left = ReelsGate.reelsLeft(limit, secondsToday, bonusToday)
    GlassCard {
        Text("Reels limit for $childName", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "How many reels $childName may watch today, across TikTok, Facebook and YouTube. " +
                "When the limit is reached, those apps are blocked until tomorrow or until a task is completed.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Estimated reels watched today: $watched" +
                if (left >= 0) ". Reels left: $left." else ". No limit set.",
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            "Estimated means the count comes from time in the apps: every ${ReelsGate.SECONDS_PER_REEL} seconds counts as one reel. " +
                "The apps do not report an exact reel count to KidFort.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        if (bonusToday > 0) {
            Text(
                "Bonus reels from completed tasks today: $bonusToday.",
                style = MaterialTheme.typography.bodyMedium
            )
        }
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = limitText, onValueChange = { if (it.all { c -> c.isDigit() }) limitText = it },
            label = { Text("Reels per day, 0 means no limit") }, singleLine = true,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GradientButton(
            text = "Save reels limit",
            onClick = {
                val value = limitText.toIntOrNull() ?: 0
                scope.launch {
                    settings.setLimit(childId, value)
                    savedNote = if (value > 0) "Reels limit saved: $value reels a day."
                    else "Reels limit removed. Reels are not limited."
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
    val scope = rememberCoroutineScope()
    val tasks by settings.tasksFlow(childId).collectAsState(initial = emptyList())
    var taskTitle by remember { mutableStateOf("") }
    var taskNote by remember { mutableStateOf<String?>(null) }
    GlassCard {
        Text("Tasks that unlock reels", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Assign a proper task first. When you mark it done, ${ReelsGate.BONUS_PER_TASK} extra reels open for today. " +
                "The child cannot mark a task done. Only you can.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        if (tasks.isEmpty()) {
            Text(
                "No tasks assigned yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = LocalKidFortColors.current.textMuted
            )
        }
        tasks.forEach { task ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
            ) {
                Text(
                    task.title + if (task.done) " (done)" else "",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                if (!task.done) {
                    KidFortSecondaryButton(
                        text = "Mark done",
                        onClick = {
                            scope.launch {
                                settings.completeTask(childId, task.id)
                                taskNote = "Task done. ${ReelsGate.BONUS_PER_TASK} extra reels unlocked for today."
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
            label = { Text("New task, for example finish homework") }, singleLine = true,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GradientButton(
            text = "Assign task",
            onClick = {
                val title = taskTitle.trim()
                if (title.isEmpty()) return@GradientButton
                scope.launch {
                    settings.addTask(childId, title)
                    taskTitle = ""
                    taskNote = "Task assigned. It unlocks reels only when you mark it done."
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
        Text("Reels keyword filter", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            "Block reels by words in their captions, for example funny. " +
                "KidFort cannot read captions inside TikTok, Facebook or YouTube, so a keyword does not hide " +
                "a single reel today. The keywords are saved here and will be used when caption reading is added. " +
                "Until then, use the reels limit and tasks above to control reels.",
            style = MaterialTheme.typography.bodyMedium,
            color = LocalKidFortColors.current.textMuted
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = globalText, onValueChange = { globalText = it },
            label = { Text("Blocked keywords for all platforms, separated by commas") }, singleLine = false,
            shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        GradientButton(
            text = "Save keywords",
            onClick = {
                scope.launch {
                    settings.setGlobalKeywords(globalText)
                    savedNote = "Keywords saved. They do not hide reels yet, for the reason above."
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
        label = { Text("Blocked keywords for ${platform.label}, separated by commas") }, singleLine = false,
        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth()
    )
    Spacer(Modifier.height(8.dp))
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            "Only educational and learning reels",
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
        text = "Save ${platform.label} filter",
        onClick = {
            scope.launch { settings.setPlatformKeywords(platform.id, text) }
        }
    )
    Text(
        "Educational only is saved, but KidFort cannot check a reel's topic inside the app today, so it does not filter reels yet.",
        style = MaterialTheme.typography.bodyMedium,
        color = LocalKidFortColors.current.textMuted
    )
}
