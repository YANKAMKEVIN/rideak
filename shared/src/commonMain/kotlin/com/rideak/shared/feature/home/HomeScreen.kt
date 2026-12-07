package com.rideak.shared.feature.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rideak.shared.designsystem.RideakTheme
import com.rideak.shared.designsystem.components.AdventureButton
import com.rideak.shared.designsystem.components.TerritoryCard
import com.rideak.shared.designsystem.icons.RideakIcons
import com.rideak.shared.designsystem.manga.CapsText
import com.rideak.shared.designsystem.manga.StatPanel
import com.rideak.shared.designsystem.manga.panel
import com.rideak.shared.feature.map.Counter
import com.rideak.shared.feature.ride.rideButtonLabel
import com.rideak.shared.format.formatKilometersShort
import com.rideak.shared.resources.Res
import com.rideak.shared.resources.category_cities
import com.rideak.shared.resources.category_hills
import com.rideak.shared.resources.category_parks
import com.rideak.shared.resources.category_rivers
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Home, laid out as a manga page after mockup "2. HOME": the opening panel, then a strip of panels
 * (map, the four place counters, the territory, the stats) and the "GO !" button under the thumb.
 */
@Composable
fun HomeScreen(
    onRide: () -> Unit,
    onOpenMap: () -> Unit = {},
    onOpenCategory: (HomeCategory) -> Unit = {},
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    HomeContent(state, onRide, onOpenMap, onOpenCategory)
}

/** The page itself, without its ViewModel: what the 320 dp and landscape tests lay out. */
@Composable
fun HomeContent(
    state: HomeUiState,
    onRide: () -> Unit,
    onOpenMap: () -> Unit = {},
    onOpenCategory: (HomeCategory) -> Unit = {},
) {
    val spacing = RideakTheme.spacing
    BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars), contentAlignment = Alignment.TopCenter) {
        // A lying phone keeps the opening panel short so the strip below shows up at once.
        val heroHeight = if (maxWidth > maxHeight) HERO_LYING.dp else HERO_STANDING.dp
        Column(
            Modifier
                .widthIn(max = PAGE_MAX.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = spacing.m, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(spacing.gutter),
        ) {
            HeroPanel(episode = state.rideCount + 1, height = heroHeight)
            MapShortcut(onOpenMap)
            CategoryRow(state.categories, onOpenCategory)
            TerritoryCard(state.exploredCells, territory = state.territory)
            StatsRow(state)
            Spacer(Modifier.height(2.dp))
            AdventureButton(
                text = rideButtonLabel(state.activeRide),
                icon = RideakIcons.Bike,
                minHeight = 64.dp,
                shout = "GO !",
                onClick = onRide,
            )
            Spacer(Modifier.height(spacing.s))
        }
    }
}

/** Shortcut to "Ma carte" where the mockup had a search field (there is no place search yet). */
@Composable
private fun MapShortcut(onClick: () -> Unit) {
    val colors = RideakTheme.colors
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .panel(colors, shadow = true)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(Modifier.size(34.dp).panel(colors, fill = colors.exploration, border = 2.dp), contentAlignment = Alignment.Center) {
            Icon(RideakIcons.Map, contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
        }
        Text(
            "Voir ma carte",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = colors.textPrimary,
            modifier = Modifier.weight(1f),
        )
        Text("›", style = RideakTheme.typography.impact.copy(fontSize = 30.sp, lineHeight = 30.sp), color = colors.textPrimary)
    }
}

@Composable
private fun CategoryRow(
    counters: Map<HomeCategory, Counter>,
    onOpen: (HomeCategory) -> Unit,
) {
    val c = RideakTheme.colors
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        // Illustrated icons generated from the board (prompt in docs/assets/category_icons.prompt.txt).
        val cell = Modifier.weight(1f).fillMaxHeight()
        Category(HomeCategory.PARKS, Res.drawable.category_parks, c.nature, counters[HomeCategory.PARKS], cell, onOpen)
        Category(HomeCategory.RIVERS, Res.drawable.category_rivers, c.exploration, counters[HomeCategory.RIVERS], cell, onOpen)
        Category(HomeCategory.CITIES, Res.drawable.category_cities, c.action, counters[HomeCategory.CITIES], cell, onOpen)
        Category(HomeCategory.HILLS, Res.drawable.category_hills, c.reward, counters[HomeCategory.HILLS], cell, onOpen)
    }
}

/**
 * One small panel of the strip: the category's colour band, its icon, "found/total" in Bangers and its
 * name in capitals. Opens "Lieux" on this category.
 */
@Composable
private fun Category(
    category: HomeCategory,
    icon: DrawableResource,
    band: Color,
    counter: Counter?,
    modifier: Modifier,
    onOpen: (HomeCategory) -> Unit,
) {
    val colors = RideakTheme.colors
    val label = category.label
    Column(
        modifier
            .panel(colors)
            .clickable(role = Role.Button, onClickLabel = "Voir les lieux") { onOpen(category) }
            .semantics(mergeDescendants = true) {
                if (counter != null) contentDescription = "$label : ${counter.found} sur ${counter.total} découverts"
            }.padding(bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(BAND.dp).panel(colors, fill = band, border = RideakTheme.spacing.panelBorder))
        Image(painterResource(icon), contentDescription = null, modifier = Modifier.padding(top = 2.dp).size(34.dp))
        if (counter != null) {
            BasicText(
                "${counter.found}/${counter.total}",
                style = RideakTheme.typography.impact.copy(fontSize = 22.sp, lineHeight = 24.sp, color = colors.textPrimary, textAlign = TextAlign.Center),
                maxLines = 1,
                softWrap = false,
                autoSize = TextAutoSize.StepBased(14.sp, 22.sp, 1.sp),
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
        CapsText(label, fit = true, style = RideakTheme.typography.caps.copy(fontSize = 11.sp), modifier = Modifier.padding(horizontal = 4.dp))
    }
}

@Composable
private fun StatsRow(state: HomeUiState) {
    val c = RideakTheme.colors
    val km = formatKilometersShort(state.totalDistanceMeters)
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val cell = Modifier.weight(1f).fillMaxHeight()
        StatPanel(km, "km parcourus", "$km kilomètres parcourus", cell, toned = true)
        StatPanel("${state.rideCount}", "sorties", "${state.rideCount} sorties", cell, fill = c.nature)
        // Drawn, not an emoji: the same heart on every phone.
        StatPanel("${state.spotCount}", "spots", "${state.spotCount} spots favoris", cell, fill = c.action, icon = RideakIcons.Heart)
    }
}

private const val HERO_STANDING = 300
private const val HERO_LYING = 220
private const val PAGE_MAX = 560
private const val BAND = 9
