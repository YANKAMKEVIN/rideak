package com.rideak.shared.designsystem.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rideak.shared.designsystem.RideakTheme
import com.rideak.shared.designsystem.manga.panel

data class BottomBarItem(val label: String, val icon: ImageVector)

/**
 * The bottom strip of the page, under a thick ink rule. Labels are always shown: an icon alone is not
 * enough to understand a destination. The selected tab is marked by a yellow ink-framed cartouche
 * around its icon AND a heavier label (never by colour alone), instead of Material's pill.
 */
@Composable
fun RideakBottomBar(
    items: List<BottomBarItem>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = RideakTheme.colors
    NavigationBar(
        modifier =
            modifier.drawBehind {
                val rule = RULE.toPx()
                drawLine(colors.line, Offset(0f, rule / 2), Offset(size.width, rule / 2), rule)
            },
        containerColor = colors.background,
    ) {
        items.forEachIndexed { index, item ->
            val selected = index == selectedIndex
            NavigationBarItem(
                selected = selected,
                onClick = { onSelect(index) },
                icon = {
                    Box(
                        (if (selected) Modifier.panel(colors, fill = colors.reward, border = 2.dp) else Modifier)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) { Icon(item.icon, contentDescription = null) }
                },
                label = { Text(item.label, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium) },
                alwaysShowLabel = true,
                colors =
                    NavigationBarItemDefaults.colors(
                        selectedIconColor = colors.onAccent,
                        selectedTextColor = colors.textPrimary,
                        indicatorColor = Color.Transparent,
                        unselectedIconColor = colors.textSecondary,
                        unselectedTextColor = colors.textSecondary,
                    ),
            )
        }
    }
}

private val RULE = 3.dp
