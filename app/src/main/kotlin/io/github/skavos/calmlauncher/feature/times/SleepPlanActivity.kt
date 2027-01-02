package io.github.skavos.calmlauncher.feature.times

import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import io.github.skavos.calmlauncher.CalmApplication
import io.github.skavos.calmlauncher.R
import io.github.skavos.calmlauncher.data.rest.NightRest
import io.github.skavos.calmlauncher.data.settings.SleepPlan
import io.github.skavos.calmlauncher.data.settings.SleepPlanLink
import io.github.skavos.calmlauncher.feature.settings.dayNames
import io.github.skavos.calmlauncher.feature.stage.CalmScreen
import kotlinx.coroutines.launch

/**
 * Takes over the times from Siebenschläfer (`calm://zeiten`, see [SleepPlanLink]). Any web page
 * could send such a link, so nothing changes before "Übernehmen". In its own task: afterwards
 * one is back in the browser where the link was tapped.
 */
class SleepPlanActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val link = intent.data
        val plan = if (link != null && link.isHierarchical) SleepPlanLink.parse(link::getQueryParameter) else null
        if (plan == null) {
            Toast.makeText(this, R.string.plan_unreadable, Toast.LENGTH_LONG).show()
            finish()
            return
        }
        setContent {
            val settings by (application as CalmApplication).container.currentSettings.collectAsStateWithLifecycle()
            CalmScreen(settings) {
                SleepPlanDialog(plan = plan, onAccept = { accept(plan) }, onDismiss = ::finish)
            }
        }
    }

    private fun accept(plan: SleepPlan) {
        lifecycleScope.launch {
            (application as CalmApplication).container.settingsRepository.setSleepPlan(plan)
            Toast.makeText(this@SleepPlanActivity, R.string.plan_accepted, Toast.LENGTH_SHORT).show()
            finish()
        }
    }
}

@Composable
private fun SleepPlanDialog(plan: SleepPlan, onAccept: () -> Unit, onDismiss: () -> Unit) {
    val usual = stringResource(
        R.string.plan_times,
        NightRest.format(plan.usual.bedtimeMinute),
        NightRest.format(plan.usual.wakeMinute),
    )
    val free = if (plan.freeDays.isEmpty()) {
        ""
    } else {
        "\n" + stringResource(
            R.string.plan_free_days,
            dayNames(plan.freeDays),
            NightRest.format(plan.free.bedtimeMinute),
            NightRest.format(plan.free.wakeMinute),
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.plan_title)) },
        text = {
            Text(
                text = usual + free,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        confirmButton = { TextButton(onClick = onAccept) { Text(stringResource(R.string.plan_accept)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.settings_cancel)) } },
    )
}
