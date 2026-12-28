package com.zama.edit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zama.edit.ui.theme.ZamaColors

/**
 * Reference layout: black status strip, white page, back arrow, centered bold title,
 * one feature per screen, rounded media card, dark bottom panel.
 */
@Composable
fun FeatureScaffold(
    title: String,
    onBack: () -> Unit,
    trailing: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val bottom = navBarHeight()
    Column(modifier = Modifier.fillMaxSize().background(ZamaColors.Page).padding(bottom = bottom)) {
        // status strip (edge to edge, black)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .background(Color.Black)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ArrowBack, contentDescription = "Back", tint = ZamaColors.Ink, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.weight(1f))
            trailing?.invoke()
        }
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = ZamaColors.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 34.dp, vertical = 6.dp)
        )
        Spacer(Modifier.height(10.dp))
        content()
    }
}

@Composable
fun MediaCard(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(ZamaColors.Panel)
    ) {
        content()
    }
}

@Composable
fun DarkPanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(ZamaColors.Panel)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        content()
    }
}

@Composable
fun PanelTab(label: String, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            label,
            style = MaterialTheme.typography.titleMedium,
            color = if (selected) ZamaColors.PanelText else ZamaColors.PanelMuted
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(2.dp)
                .background(if (selected) ZamaColors.Accent else Color.Transparent)
        )
    }
}

@Composable
fun ToolTile(
    label: String,
    selected: Boolean = false,
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ZamaColors.PanelAlt)
                .then(
                    if (selected) Modifier.borderGold() else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            icon()
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = if (selected) ZamaColors.Accent else ZamaColors.PanelMuted)
    }
}

private fun Modifier.borderGold(): Modifier = this.then(
    Modifier.border(1.5.dp, ZamaColors.Accent, RoundedCornerShape(12.dp))
)

/** Real system navigation-bar height, so nothing is ever drawn under it (works on every API). */
@Composable
fun navBarHeight(): androidx.compose.ui.unit.Dp {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val reported = com.zama.edit.LocalBottomInset.current
    val res = ctx.resources
    val id = res.getIdentifier("navigation_bar_height", "dimen", "android")
    val fromRes = if (id > 0) res.getDimensionPixelSize(id) else 0
    val px = maxOf(reported, fromRes)
    return with(androidx.compose.ui.platform.LocalDensity.current) { px.toDp() }
}
