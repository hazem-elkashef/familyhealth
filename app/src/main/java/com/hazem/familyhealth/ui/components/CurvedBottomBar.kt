package com.hazem.familyhealth.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hazem.familyhealth.R
import androidx.compose.ui.unit.sp

data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
)

private val BarHeight = 68.dp
private val FabSize = 60.dp
private val FabRadius = FabSize / 2
private val CutoutRadius = FabRadius + 7.dp
private val TopCornerRadius = 22.dp

/**
 * Bottom navigation with a curved notch in the middle that cradles the + button.
 * Expects exactly four items: two are placed on each side of the button.
 * Row order follows the layout direction, so in Arabic the first item sits on the right.
 */
@Composable
fun CurvedBottomBar(
    items: List<BottomNavItem>,
    selectedRoute: String?,
    onItemSelected: (BottomNavItem) -> Unit,
    onFabClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    require(items.size == 4) { "CurvedBottomBar expects 4 items" }
    val barShape = remember { NotchedTopShape(CutoutRadius, TopCornerRadius) }
    val barColor = MaterialTheme.colorScheme.surfaceContainerLowest

    Box(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(top = FabRadius)
                .fillMaxWidth()
                .shadow(elevation = 14.dp, shape = barShape, clip = false)
                .background(barColor, barShape)
                .navigationBarsPadding()
                .height(BarHeight),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NavEntry(items[0], selectedRoute, onItemSelected)
                NavEntry(items[1], selectedRoute, onItemSelected)
                Spacer(Modifier.width(CutoutRadius * 2 + 8.dp))
                NavEntry(items[2], selectedRoute, onItemSelected)
                NavEntry(items[3], selectedRoute, onItemSelected)
            }
        }

        FloatingActionButton(
            onClick = onFabClick,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .size(FabSize),
            shape = CircleShape,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp, pressedElevation = 10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = stringResource(R.string.action_add_record),
                modifier = Modifier.size(32.dp),
            )
        }
    }
}

@Composable
private fun RowScope.NavEntry(
    item: BottomNavItem,
    selectedRoute: String?,
    onItemSelected: (BottomNavItem) -> Unit,
) {
    val selected = item.route == selectedRoute
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        label = "navColor",
    )
    val pillColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f) else Color.Transparent,
        label = "navPill",
    )
    Column(
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Tab,
                onClick = { onItemSelected(item) },
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier
                .background(pillColor, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = if (selected) item.selectedIcon else item.icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(24.dp),
            )
        }
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 3.dp),
        )
    }
}

/**
 * Rectangle with rounded top corners and a smooth U-shaped notch centred on the top edge.
 * The notch is deep enough to hold a circle of [cutoutRadius] whose centre lies on the top edge.
 */
private class NotchedTopShape(
    private val cutoutRadius: Dp,
    private val cornerRadius: Dp,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { cutoutRadius.toPx() }
        val corner = with(density) { cornerRadius.toPx() }
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val depth = r * 0.98f
        val shoulder = r * 1.55f // where the curve leaves the flat top edge
        val pull = r * 1.02f     // horizontal position of the inner control points

        val path = Path().apply {
            moveTo(0f, corner)
            quadraticBezierTo(0f, 0f, corner, 0f)
            lineTo(cx - shoulder, 0f)
            cubicTo(cx - pull, 0f, cx - pull, depth, cx, depth)
            cubicTo(cx + pull, depth, cx + pull, 0f, cx + shoulder, 0f)
            lineTo(w - corner, 0f)
            quadraticBezierTo(w, 0f, w, corner)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        return Outline.Generic(path)
    }
}
