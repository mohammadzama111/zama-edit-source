package com.zama.edit.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zama.edit.ui.theme.ZamaColors

@Composable
fun PrimaryButton(text: String, icon: ImageVector? = null, enabled: Boolean = true, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.7f, stiffness = 900f), label = "press")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .scale(scale)
            .shadow(if (enabled) 10.dp else 0.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x33F5A300), spotColor = Color(0x33F5A300))
            .clip(RoundedCornerShape(16.dp))
            .background(ZamaColors.Gold)
            .clickable(interactionSource = source, indication = null, enabled = enabled) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = ZamaColors.AccentInk, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = ZamaColors.AccentInk)
    }
}

@Composable
fun SecondaryButton(text: String, icon: ImageVector? = null, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.97f else 1f, spring(dampingRatio = 0.7f, stiffness = 900f), label = "press2")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .scale(scale)
            .shadow(4.dp, RoundedCornerShape(16.dp), ambientColor = Color(0x0F000000), spotColor = Color(0x14000000))
            .clip(RoundedCornerShape(16.dp))
            .background(ZamaColors.Surface)
            .border(1.dp, ZamaColors.Line, RoundedCornerShape(16.dp))
            .clickable(interactionSource = source, indication = null) { onClick() },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = ZamaColors.Ink, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = ZamaColors.Ink)
    }
}

@Composable
fun ZamaCard(modifier: Modifier = Modifier, padding: Int = 16, content: @Composable () -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(22.dp), ambientColor = Color(0x0A000000), spotColor = Color(0x10000000))
            .clip(RoundedCornerShape(22.dp))
            .background(ZamaColors.Surface)
            .border(1.dp, ZamaColors.Line, RoundedCornerShape(22.dp))
            .padding(padding.dp)
    ) {
        content()
    }
}

@Composable
fun PillChip(text: String, selected: Boolean = false, onClick: (() -> Unit)? = null) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) ZamaColors.AccentTint else ZamaColors.Surface)
            .border(1.dp, if (selected) ZamaColors.AccentBorder else ZamaColors.Line, RoundedCornerShape(16.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) Color(0xFF8A5A00) else ZamaColors.Muted,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
        )
    }
}

@Composable
fun ModeSwitch(beginner: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(ZamaColors.SurfaceAlt)
            .border(1.dp, ZamaColors.Line, RoundedCornerShape(18.dp))
            .padding(3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ModeChip("Beginner", beginner) { if (!beginner) onToggle() }
        ModeChip("Advanced", !beginner) { if (beginner) onToggle() }
    }
}

@Composable
private fun ModeChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(15.dp))
            .then(if (selected) Modifier.background(ZamaColors.Gold) else Modifier.background(Color.Transparent))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) ZamaColors.AccentInk else ZamaColors.Muted,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
fun IconBubble(icon: ImageVector, size: Int = 40, tint: Color = ZamaColors.Accent, background: Color = ZamaColors.AccentTint) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size / 2.8).dp))
            .background(background),
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size((size / 2.2).dp))
    }
}

@Composable
fun ZamaLogo(size: Int = 36) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .shadow(6.dp, RoundedCornerShape((size / 3.2).dp), ambientColor = Color(0x33F5A300), spotColor = Color(0x33F5A300))
            .clip(RoundedCornerShape((size / 3.2).dp))
            .background(ZamaColors.Gold),
        contentAlignment = Alignment.Center
    ) {
        Text("Z", color = ZamaColors.AccentInk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.titleLarge)
    }
}

@Composable
fun RoundIconButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(ZamaColors.Surface)
            .border(1.dp, ZamaColors.Line, CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = label, tint = ZamaColors.Ink, modifier = Modifier.size(20.dp))
    }
}
