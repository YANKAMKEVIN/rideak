package com.rideak.shared.designsystem.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rideak.shared.designsystem.RideakTheme
import com.rideak.shared.designsystem.manga.CapsText
import com.rideak.shared.designsystem.manga.panel
import com.rideak.shared.designsystem.manga.screentone
import com.rideak.shared.designsystem.manga.tone
import com.rideak.shared.feature.territory.TerritoryProgress
import kotlin.math.floor

/** Exploration milestones: the bar always shows progress toward the next one. */
private val milestones = listOf(10, 25, 50, 100, 250, 500, 1_000, 2_500, 5_000, 10_000)

/**
 * "Mon territoire", as two panels: the share in a flat blue panel, the explored cells in a screentoned
 * one, then the growing bar. With a [territory] (the rider explored part of a known region) the bar is the
 * real share of its rideable cells; otherwise it shows progress toward the next cell milestone.
 */
@Composable
fun TerritoryCard(exploredCells: Int, modifier: Modifier = Modifier, territory: TerritoryProgress? = null) {
    val colors = RideakTheme.colors
    val title: String
    val subtitle: String
    val badge: String
    val fraction: Float
    val description: String
    val stage: Int
    if (territory != null) {
        val percent = formatPercent(territory.fraction)
        title = territory.name
        subtitle = "${territory.explored} / ${territory.total} zones praticables"
        badge = percent
        fraction = territory.fraction.coerceIn(0f, 1f)
        description = "Mon territoire, ${territory.name} explorée à $percent, $subtitle"
        // Every 10 % of the region is a step worth a flash.
        stage = floor(territory.fraction * 10).toInt()
    } else {
        val next = milestones.firstOrNull { it > exploredCells } ?: (exploredCells + 1)
        val previous = milestones.lastOrNull { it <= exploredCells } ?: 0
        title = "Mon territoire"
        subtitle = if (exploredCells == 0) "Ta première sortie dévoilera ta carte" else "$exploredCells zones explorées"
        badge = "$exploredCells / $next"
        fraction = ((exploredCells - previous).toFloat() / (next - previous)).coerceIn(0f, 1f)
        description = "Mon territoire, $subtitle, prochain palier $next zones"
        stage = milestones.count { it <= exploredCells }
    }
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .panel(colors, shadow = true)
                .padding(10.dp)
                .clearAndSetSemantics {
                    contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f)
                },
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // The share of the territory: a flat blue panel, the figure in Bangers.
            Column(Modifier.weight(SHARE_WEIGHT).fillMaxHeight().panel(colors, fill = colors.exploration).padding(8.dp)) {
                Figure(badge, colors.onAccent)
                CapsText(title, color = colors.onAccent, fit = true)
            }
            // The explored cells: a screentoned panel.
            Column(
                Modifier.weight(1f).fillMaxHeight().panel(colors).screentone(colors.tone).padding(8.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                if (territory != null) {
                    Figure("${territory.explored} / ${territory.total}", colors.textPrimary)
                    CapsText("zones praticables", fit = true)
                } else {
                    Text(subtitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.ExtraBold, color = colors.textPrimary)
                }
            }
        }
        GrowingBar(fraction, colors.nature, stage)
    }
}

@Composable
private fun Figure(
    value: String,
    color: Color,
) {
    BasicText(
        value,
        style = RideakTheme.typography.impact.copy(fontSize = 32.sp, lineHeight = 34.sp, color = color),
        maxLines = 1,
        softWrap = false,
        autoSize = TextAutoSize.StepBased(16.sp, 32.sp, 1.sp),
    )
}

private const val SHARE_WEIGHT = 0.8f

/** Floored so 100 % only shows when every cell is done; anything started shows at least "< 1 %". */
internal fun formatPercent(fraction: Float): String {
    val percent = floor(fraction * 100).toInt()
    return when {
        fraction > 0f && percent == 0 -> "< 1 %"
        else -> "$percent %"
    }
}
