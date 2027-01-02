package io.github.skavos.calmlauncher.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.core.designsystem.Dimens
import io.github.skavos.calmlauncher.data.focus.CurboxGroup
import io.github.skavos.calmlauncher.data.focus.CurboxProblem
import io.github.skavos.calmlauncher.feature.page.ActionRow
import io.github.skavos.calmlauncher.feature.page.ChoiceRow
import io.github.skavos.calmlauncher.feature.page.MainAction
import io.github.skavos.calmlauncher.feature.page.Note
import io.github.skavos.calmlauncher.feature.page.PageFrame
import io.github.skavos.calmlauncher.feature.page.section

/**
 * Short and only what applies now: the overnight case shows itself below the button, and length
 * and Curbox group, which only count for the next session, wait until this one is over.
 */
@Composable
internal fun FocusPage(
    focus: FocusUi,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onSetMinutes: (Int) -> Unit,
    onSelectGroup: (CurboxGroup?) -> Unit,
    onConnectCurbox: () -> Unit,
    onRetryCurbox: () -> Unit,
    onAddTile: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PageFrame(stringResource(R.string.settings_focus), onLeave = onBack, modifier, isSubPage = true) {
        if (focus.runningUntil != null) {
            item {
                Text(
                    text = stringResource(R.string.settings_focus_running, focus.runningUntil),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = Dimens.EdgeMargin, end = Dimens.EdgeMargin, top = 18.dp),
                )
            }
            item { Note(stringResource(R.string.settings_focus_intro)) }
            when {
                focus.curboxProblem != null -> item { ProblemRow(focus.curboxProblem, onConnectCurbox, onRetryCurbox) }
                focus.withCurbox -> item { Note(stringResource(R.string.settings_focus_with_curbox)) }
            }
            item { ActionRow(title = stringResource(R.string.settings_focus_stop), value = null, onClick = onStop) }
            if (focus.stopRefused) item { Note(stringResource(R.string.settings_focus_stop_refused)) }
        } else {
            item { Note(stringResource(R.string.settings_focus_intro)) }
            item { MainAction(stringResource(R.string.settings_focus_start), onStart) }
            item {
                Text(
                    text = focus.overnightUntil?.let { stringResource(R.string.settings_focus_start_overnight, it) }
                        ?: stringResource(R.string.settings_focus_summary, focus.minutes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Dimens.EdgeMargin),
                )
            }
            section { stringResource(R.string.settings_focus_length) }
            items(focus.minuteChoices, key = { "focus-$it" }) { minutes ->
                ChoiceRow(
                    label = stringResource(R.string.settings_focus_summary, minutes),
                    selected = minutes == focus.minutes,
                    onSelect = { onSetMinutes(minutes) },
                )
            }
        }
        if (!focus.tileAdded) {
            item {
                ActionRow(
                    title = stringResource(R.string.settings_tile_add),
                    value = stringResource(R.string.settings_focus_tile_value),
                    onClick = onAddTile,
                )
            }
        }
        if (focus.runningUntil == null) curboxSection(focus, onSelectGroup, onConnectCurbox)
    }
}

/** Calm's own focus runs; what is missing, why, and the one thing that may help. */
@Composable
private fun ProblemRow(problem: CurboxProblem, onConnect: () -> Unit, onRetry: () -> Unit) {
    val title = stringResource(
        if (problem == CurboxProblem.NoAnswer) R.string.settings_focus_curbox_silent else R.string.settings_focus_curbox_absent,
    )
    val reason = stringResource(problem.reason())
    when (problem) {
        // Nothing a tap in Calm could change while the session runs.
        CurboxProblem.NotInstalled, CurboxProblem.GroupGone -> Note("$title $reason")
        CurboxProblem.NotAllowed -> ActionRow(title, reason, onConnect)
        CurboxProblem.NotStarted, CurboxProblem.NoAnswer -> ActionRow(title, reason, onRetry)
    }
}

@StringRes
private fun CurboxProblem.reason(): Int = when (this) {
    CurboxProblem.NotInstalled -> R.string.settings_focus_problem_not_installed
    CurboxProblem.NotAllowed -> R.string.settings_focus_problem_not_allowed
    CurboxProblem.GroupGone -> R.string.settings_focus_problem_group_gone
    CurboxProblem.NotStarted -> R.string.settings_focus_problem_not_started
    CurboxProblem.NoAnswer -> R.string.settings_focus_problem_no_answer
}

private fun LazyListScope.curboxSection(focus: FocusUi, onSelectGroup: (CurboxGroup?) -> Unit, onConnectCurbox: () -> Unit) {
    section { stringResource(R.string.settings_focus_curbox) }
    when (focus.curbox) {
        CurboxState.Unknown -> Unit
        CurboxState.NotInstalled -> item { Note(stringResource(R.string.settings_focus_curbox_missing)) }
        CurboxState.NotAllowed -> item {
            ActionRow(
                title = stringResource(R.string.settings_focus_curbox_connect),
                value = stringResource(R.string.settings_focus_curbox_connect_hint),
                onClick = onConnectCurbox,
            )
        }
        CurboxState.Ready -> {
            item {
                ChoiceRow(
                    label = stringResource(R.string.settings_focus_curbox_none),
                    selected = focus.curboxGroupId == null,
                    onSelect = { onSelectGroup(null) },
                )
            }
            items(focus.curboxGroups, key = { "curbox-${it.id}" }) { group ->
                ChoiceRow(
                    label = group.name,
                    selected = group.id == focus.curboxGroupId,
                    onSelect = { onSelectGroup(group) },
                )
            }
            if (focus.curboxGroups.isEmpty()) item { Note(stringResource(R.string.settings_focus_curbox_no_groups)) }
        }
    }
}
