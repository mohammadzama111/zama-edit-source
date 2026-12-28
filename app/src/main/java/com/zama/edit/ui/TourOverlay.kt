package com.zama.edit.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zama.edit.ui.theme.ZamaColors

@Composable
fun TourOverlay(
    step: Int = 1,
    total: Int = 4,
    title: String = "Yahan se shuru karo",
    body: String = "New project dabao, gallery se video chuno - baaki steps app khud guide karega.",
    onSkip: () -> Unit = {},
    onNext: () -> Unit = {}
) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xCC0B0D11))) {
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(18.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(ZamaColors.Panel)
                .border(1.dp, ZamaColors.PanelLine, RoundedCornerShape(20.dp))
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(ZamaColors.Accent, ZamaColors.AccentDeep))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("$step", color = ZamaColors.AccentInk, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.width(10.dp))
                Text("Step $step / $total", style = MaterialTheme.typography.labelMedium, color = ZamaColors.PanelMuted)
                Spacer(Modifier.weight(1f))
                Text("Skip", style = MaterialTheme.typography.labelLarge, color = ZamaColors.PanelMuted, modifier = Modifier.clickable { onSkip() })
            }
            Spacer(Modifier.height(14.dp))
            Text(title, style = MaterialTheme.typography.headlineMedium, color = ZamaColors.PanelText)
            Spacer(Modifier.height(6.dp))
            Text(body, style = MaterialTheme.typography.bodyLarge, color = ZamaColors.PanelMuted)
            Spacer(Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(total) { i ->
                    Box(
                        modifier = Modifier
                            .height(4.dp)
                            .width(if (i == step - 1) 26.dp else 10.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (i == step - 1) ZamaColors.Accent else ZamaColors.PanelLine)
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Brush.horizontalGradient(listOf(ZamaColors.Accent, ZamaColors.AccentDeep)))
                    .clickable { onNext() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text("Next", style = MaterialTheme.typography.labelLarge, color = ZamaColors.AccentInk)
            }
        }
    }
}
