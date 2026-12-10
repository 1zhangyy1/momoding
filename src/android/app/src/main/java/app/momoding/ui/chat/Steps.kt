package app.momoding.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import app.momoding.ui.Tones
import com.openminis.app.R
import com.openminis.app.ui.chat.AssistantBlock
import com.openminis.app.ui.chat.ToolBlockStatus
import com.openminis.app.ui.theme.ChatColors
import app.momoding.ui.Design

/*
 * How a turn's work is shown (Grok Bot's "Steps"): one line opening the turn sums it up —
 * "✓ 做了 3 步 · 18 秒 ›"; tapped, the steps unfold right under it in order, one plain line each,
 * on a thin rail, what it thought along the way in gray between them, and the reply follows.
 */

/** The line that opens a finished turn's steps. */
@Composable
fun StepsToggle(expanded: Boolean, steps: Int, seconds: Int, onToggle: () -> Unit) {
    val what = buildString {
        append(pluralStringResource(R.plurals.mo_steps_count, steps, steps))
        if (seconds > 0) append(" · ").append(duration(seconds))
    }
    MetaLine(what, Mark.NONE, onClick = onToggle, chevron = expanded) // no check: it is just what happened
}

/** One step, in the words the model gave it, on the rail under the summary. Read-only: no detail viewer (kept simple). */
@Composable
fun StepLine(block: AssistantBlock) {
    val failed = block.toolStatus == ToolBlockStatus.FAILED || block.toolStatus == ToolBlockStatus.TIMEOUT || block.toolStatus == ToolBlockStatus.CANCELLED
    val running = block.toolStatus == ToolBlockStatus.RUNNING || block.toolStatus == ToolBlockStatus.STREAMING || block.toolStatus == ToolBlockStatus.PENDING
    val title = block.toolTitle.takeIf { it.isNotBlank() && it != block.toolName } ?: stringResource(R.string.mo_steps_one)
    Row(Modifier.rail(Tones.hairline)) {
        Row(Modifier.padding(start = 14.dp, top = 3.dp, bottom = 3.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (running) Text("…", fontSize = Design.Size.Caption, color = ChatColors.secondaryText)
            else Icon(
                if (failed) Icons.Filled.Close else Icons.Filled.Check,
                contentDescription = null, modifier = Modifier.size(12.dp),
                tint = if (failed) MaterialTheme.colorScheme.error else ChatColors.secondaryText,
            )
            Spacer(Modifier.width(8.dp))
            Text(title, fontSize = Design.Size.Note, color = ChatColors.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            if (block.durationMs >= 1000) Text("  " + duration((block.durationMs / 1000).toInt()), fontSize = Design.Size.Caption, color = ChatColors.secondaryText)
        }
    }
}

/**
 * What it thought on the way, on the same rail as the steps: plain gray words, two lines until
 * tapped. Its reasoning and the working out it wrote beside its messages read the same way.
 */
@Composable
fun StepThought(text: String) {
    val words = remember(text) { text.trim().replace(MARKS, "").replace(Regex("\\n{2,}"), "\n") }
    if (words.isEmpty()) return
    var open by remember(text) { mutableStateOf(false) }
    Row(Modifier.rail(Tones.hairline)) {
        Text(
            words, fontSize = Design.Size.Note, lineHeight = Design.Line.Note, color = ChatColors.secondaryText,
            maxLines = if (open) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).clickable { open = !open }.padding(start = 14.dp, top = 3.dp, bottom = 3.dp, end = 8.dp),
        )
    }
}

/**
 * The thin rail the steps hang on. Drawn a little past each row's top and bottom, so the rows'
 * spacing in the chat list never breaks it.
 */
private fun Modifier.rail(color: androidx.compose.ui.graphics.Color): Modifier = padding(start = 7.dp).drawBehind {
    val x = 0.75.dp.toPx(); val over = 2.dp.toPx()
    drawLine(color, Offset(x, -over), Offset(x, size.height + over), strokeWidth = 1.5.dp.toPx())
}

/** Markdown marks that mean nothing in a gray aside. */
private val MARKS = Regex("\\*\\*|__|^#+\\s*|`", RegexOption.MULTILINE)

@Composable
private fun duration(seconds: Int): String =
    if (seconds < 60) stringResource(R.string.mo_steps_seconds, seconds)
    else stringResource(R.string.mo_steps_minutes, seconds / 60, seconds % 60)
