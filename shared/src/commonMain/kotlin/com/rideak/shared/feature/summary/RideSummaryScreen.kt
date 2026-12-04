package com.rideak.shared.feature.summary

import com.rideak.shared.designsystem.manga.CapsText
import com.rideak.shared.designsystem.manga.panel
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rideak.shared.designsystem.RideakTheme
import com.rideak.shared.designsystem.components.RevealBanner
import com.rideak.shared.feature.places.NewPlaces
import com.rideak.shared.feature.progress.RideRewards
import com.rideak.shared.feature.map.RideMap
import com.rideak.shared.designsystem.icons.RideakIcons
import com.rideak.shared.format.formatClock
import com.rideak.shared.format.formatDurationShort
import com.rideak.shared.format.formatKilometers
import com.rideak.shared.format.formatKmh
import com.rideak.shared.format.formatRideTitle
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

// Purple of the mockup's climb icon; decorative only (never carries text).
private val ClimbPurple = Color(0xFFB45CFF)

/** End of ride, laid out after mockup "5. FIN DE SORTIE". */
@Composable
fun RideSummaryScreen(rideId: String, onBack: () -> Unit, fresh: Boolean = false) {
    val viewModel: RideSummaryViewModel = koinViewModel(key = rideId) { parametersOf(rideId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val ride = state.ride
    Box(Modifier.fillMaxSize().background(RideakTheme.colors.background)) {
        when {
            state.loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
            ride == null -> Text("Sortie introuvable.", color = RideakTheme.colors.textSecondary, modifier = Modifier.align(Alignment.Center))
            else -> Summary(state, onBack, fresh)
        }
    }
}

@Composable
private fun Summary(state: RideSummaryUiState, onBack: () -> Unit, fresh: Boolean) {
    val ride = requireNotNull(state.ride)
    val c = RideakTheme.colors
    val spacing = RideakTheme.spacing
    var tab by rememberSaveable { mutableIntStateOf(0) }
    // Played once, right after the ride: rotating or coming back shows the rewards at rest.
    var celebrated by rememberSaveable { mutableStateOf(!fresh) }
    val celebrate = !celebrated
    LaunchedEffect(Unit) {
        if (celebrate) {
            delay(3_000)
            celebrated = true
        }
    }

    Column(
        Modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars),
    ) {
        // Header: back, round thumbnail, title + time range.
        Row(Modifier.padding(horizontal = spacing.s, vertical = spacing.s), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(RideakIcons.Back, contentDescription = "Retour", tint = c.textPrimary)
            }
            Box(Modifier.size(52.dp).panel(c, fill = c.exploration), contentAlignment = Alignment.Center) {
                Icon(RideakIcons.Bike, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(30.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.semantics(mergeDescendants = true) { heading() }) {
                Text(formatRideTitle(ride.startedAtEpochMillis), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = c.textPrimary)
                Text(
                    formatClock(ride.startedAtEpochMillis) + (ride.endedAtEpochMillis?.let { " – " + formatClock(it) } ?: ""),
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
            }
        }

        // The map sits in its own panel: the ink frame is the only thing drawn around it.
        Box(Modifier.padding(horizontal = spacing.m).fillMaxWidth().height(280.dp).panel(c, shadow = true).padding(spacing.panelBorder)) {
            RideMap(
                track = state.segments,
                spots = state.spots.map { it.position },
                modifier = Modifier.fillMaxSize(),
            )
        }

        Column(Modifier.padding(spacing.m), verticalArrangement = Arrangement.spacedBy(spacing.m)) {
            // Right under the map, above what they switch: the spots list is visible without scrolling.
            Tabs(selected = tab, spotCount = state.spots.size, onSelect = { tab = it })
            if (tab == 0) {
                if (fresh) {
                    Staged(step = 0, animate = celebrate) {
                        Text(
                            "SORTIE TERMINÉE !",
                            // Ink lettering with a hard yellow shadow, like a sound effect on the panel.
                            style = RideakTheme.typography.impact.copy(fontSize = 40.sp, lineHeight = 44.sp, shadow = Shadow(c.reward, Offset(5f, 5f), 0f)),
                            color = c.textPrimary,
                            modifier = Modifier.graphicsLayer(rotationZ = -3f).semantics { heading() },
                        )
                    }
                }
                // Cascade after a ride: zones, then places, then XP and badges.
                Staged(step = 1, animate = celebrate) { RevealBanner(revealed = state.cellsRevealed, traversed = state.cellsTraversed) }
                Staged(step = 2, animate = celebrate) { NewPlaces(state.newPlaces) }
                Staged(step = 3, animate = celebrate) { RideRewards(state.xpGained, state.newBadges, celebrate = celebrate) }
                StatsPanel(state)
                Text(
                    "${formatDurationShort(ride.movingMillis)} en mouvement",
                    style = MaterialTheme.typography.bodyMedium,
                    color = c.textSecondary,
                )
                ElevationChart(state.profile, Modifier.fillMaxWidth())
            } else {
                SpotsList(state)
            }
        }
    }
}

@Composable
private fun StatsPanel(state: RideSummaryUiState) {
    val ride = requireNotNull(state.ride)
    val c = RideakTheme.colors
    val left = listOf(
        Stat(RideakIcons.Stopwatch, c.nature, "${formatKilometers(ride.distanceMeters)} km", "Distance"),
        Stat(RideakIcons.Speedometer, c.reward, "${formatKmh(ride.averageMovingSpeedMps)} km/h", "Moyenne"),
        // Both climb values come from the replay of the stored points (single source of truth).
        Stat(RideakIcons.Mountain, ClimbPurple, "${state.metrics.elevationGainMeters.toInt()} m", "Dénivelé +"),
    )
    val right = listOf(
        Stat(RideakIcons.Timer, c.exploration, formatDurationShort(ride.activeDurationMillis), "Durée"),
        Stat(RideakIcons.Speedometer, c.action, "${formatKmh(ride.maxSpeedMps)} km/h", "Max"),
        Stat(RideakIcons.Descent, c.nature, "${state.metrics.elevationLossMeters.toInt()} m", "Dénivelé -"),
    )
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min)
            .panel(c)
            .padding(vertical = RideakTheme.spacing.m),
    ) {
        StatColumn(left, Modifier.weight(1f))
        // The gutter between the two halves: an ink rule, as between two panels.
        Box(Modifier.width(RideakTheme.spacing.panelBorder).fillMaxHeight().background(c.line))
        StatColumn(right, Modifier.weight(1f))
    }
}

private data class Stat(val icon: ImageVector, val tint: Color, val value: String, val label: String)

@Composable
private fun StatColumn(stats: List<Stat>, modifier: Modifier) {
    Column(modifier.padding(horizontal = RideakTheme.spacing.m), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        stats.forEach { stat ->
            Row(
                Modifier.clearAndSetSemantics { contentDescription = "${stat.label} : ${stat.value}" },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Flat palette fill, ink icon: the colour is a cue, never the only one (the label says it).
                Box(Modifier.size(42.dp).panel(RideakTheme.colors, fill = stat.tint, border = 2.dp), contentAlignment = Alignment.Center) {
                    Icon(stat.icon, contentDescription = null, tint = RideakTheme.colors.onAccent, modifier = Modifier.size(26.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        stat.value,
                        style = RideakTheme.typography.impact.copy(fontSize = 22.sp, lineHeight = 24.sp),
                        color = RideakTheme.colors.textPrimary,
                        maxLines = 1,
                        softWrap = false,
                    )
                    CapsText(stat.label, color = RideakTheme.colors.textSecondary, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun SpotsList(state: RideSummaryUiState) {
    val c = RideakTheme.colors
    if (state.spots.isEmpty()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(RideakIcons.Heart, contentDescription = null, tint = c.action, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text("Aucun spot pendant cette sortie.", style = MaterialTheme.typography.bodyLarge, color = c.textSecondary)
        }
        return
    }
    state.spots.forEachIndexed { i, spot ->
        Row(
            Modifier.fillMaxWidth().panel(c).padding(RideakTheme.spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(36.dp).panel(c, fill = c.action, border = 2.dp), contentAlignment = Alignment.Center) {
                Icon(RideakIcons.Heart, contentDescription = null, tint = c.onAccent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            // Named by when and where, rather than "Spot 1".
            val place = state.spotPlaces.getOrNull(i)
            Column {
                Text(formatClock(spot.createdAtEpochMillis), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.textPrimary)
                Text(place?.let { "Près de ${it.name}" } ?: "Spot ${i + 1}", style = MaterialTheme.typography.bodyMedium, color = c.textSecondary)
            }
        }
    }
}

/** Tabs as two small panels (mockup: "Aperçu / Lieux / Photos"); Photos arrives with its feature. */
@Composable
private fun Tabs(selected: Int, spotCount: Int, onSelect: (Int) -> Unit) {
    val c = RideakTheme.colors
    Row(
        Modifier.fillMaxWidth().panel(c).padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        listOf("Aperçu", "Spots ($spotCount)").forEachIndexed { index, label ->
            val isSelected = index == selected
            Box(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    // Selected: a yellow ink-framed cartouche AND a heavier label, not colour alone.
                    .then(if (isSelected) Modifier.panel(c, fill = c.reward, border = 2.dp) else Modifier)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) }),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Normal,
                    color = if (isSelected) c.onAccent else c.textSecondary,
                )
            }
        }
    }
}

/** Enters [step] × 350 ms after the screen when [animate], fading and rising; otherwise shown at rest. */
@Composable
private fun Staged(step: Int, animate: Boolean, content: @Composable () -> Unit) {
    val visible = remember { MutableTransitionState(!animate) }
    visible.targetState = true
    AnimatedVisibility(
        visibleState = visible,
        enter = fadeIn(tween(400, delayMillis = step * 350)) + slideInVertically(tween(400, delayMillis = step * 350)) { it / 3 },
    ) { content() }
}
