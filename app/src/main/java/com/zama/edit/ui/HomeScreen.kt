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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.zama.edit.ui.theme.ZamaColors

private data class Tool(val label: String, val hint: String, val icon: ImageVector, val key: String)

private val tools = listOf(
    Tool("Voice effects", "Robot, man, woman", Icons.Rounded.Mic, "voice"),
    Tool("AutoCut", "Beats par auto edit", Icons.Rounded.AutoAwesome, "autocut"),
    Tool("Enhance", "Detail aur resolution", Icons.Rounded.VideoLibrary, "enhance"),
    Tool("Background", "Cutout aur replace", Icons.Rounded.ContentCut, "bgremove"),
    Tool("Speech cleanup", "Filler aur silence", Icons.Rounded.LibraryMusic, "speech"),
    Tool("Collage", "Cutout layouts", Icons.Rounded.GridView, "collage"),
    Tool("Text to art", "Text se artwork", Icons.Rounded.TextFields, "textart"),
    Tool("Templates", "Ready styles", Icons.Rounded.GridView, "templates")
)

@Composable
fun HomeScreen(
    beginner: Boolean,
    onToggleMode: () -> Unit,
    onNewProject: () -> Unit,
    onOpenProject: () -> Unit,
    onSettings: () -> Unit,
    onFeature: (String) -> Unit = {},
    recentProjects: List<String> = emptyList()
) {
    Column(modifier = Modifier.fillMaxSize().background(ZamaColors.Bg).padding(bottom = navBarHeight())) {
        Box(modifier = Modifier.fillMaxWidth().height(34.dp).background(if (ZamaColors.dark) ZamaColors.Bg else Color.Black))
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ZamaLogo()
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Zama Edit", style = MaterialTheme.typography.titleLarge, color = ZamaColors.Ink)
                Text("Free video editor", style = MaterialTheme.typography.labelMedium, color = ZamaColors.Muted)
            }
            ModeSwitch(beginner = beginner, onToggle = onToggleMode)
            Spacer(Modifier.width(6.dp))
            RoundIconButton(Icons.Rounded.Settings, "Settings", onSettings)
        }

        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
        ) {
            Spacer(Modifier.height(10.dp))
            Text(
                if (beginner) "Pehli video banao" else "Naya project",
                style = MaterialTheme.typography.displayLarge,
                color = ZamaColors.Ink
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (beginner) "Gallery se video chuno, trim karo, text aur music lagao."
                else "Timeline, effects, keyframes - sab khula hai.",
                style = MaterialTheme.typography.bodyLarge,
                color = ZamaColors.Muted
            )
            Spacer(Modifier.height(18.dp))
            PrimaryButton("New project", Icons.Rounded.Add) { onNewProject() }
            Spacer(Modifier.height(10.dp))
            SecondaryButton("Open project", Icons.Rounded.VideoLibrary) { onOpenProject() }

            Spacer(Modifier.height(26.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                // Tools header hidden while no tools exist (nothing dead on screen)
                Spacer(Modifier.weight(1f))
                Text("" + tools.size, style = MaterialTheme.typography.labelMedium, color = ZamaColors.Faint)
            }
            Spacer(Modifier.height(12.dp))
            // Advanced tool cards are hidden until those tools exist (nothing dead on screen).

            Spacer(Modifier.height(10.dp))
            Text("Recent projects", style = MaterialTheme.typography.headlineSmall, color = ZamaColors.Ink)
            Spacer(Modifier.height(12.dp))
            if (recentProjects.isEmpty()) {
                EmptyProjects()
            } else {
                recentProjects.forEach { name ->
                    ZamaCard(modifier = Modifier.padding(bottom = 10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFF2A2A2E), Color(0xFF141416))))
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(name, style = MaterialTheme.typography.titleMedium, color = ZamaColors.Ink)
                                Text("Draft", style = MaterialTheme.typography.labelMedium, color = ZamaColors.Muted)
                            }
                            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = ZamaColors.Faint)
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun ToolCard(tool: Tool, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(20.dp), ambientColor = Color(0x0A000000), spotColor = Color(0x10000000))
            .clip(RoundedCornerShape(20.dp))
            .background(ZamaColors.Surface)
            .border(1.dp, ZamaColors.Line, RoundedCornerShape(20.dp))
            .clickable { onClick() }
            .padding(14.dp)
    ) {
        IconBubble(tool.icon)
        Spacer(Modifier.height(12.dp))
        Text(tool.label, style = MaterialTheme.typography.titleMedium, color = ZamaColors.Ink)
        Spacer(Modifier.height(2.dp))
        Text(tool.hint, style = MaterialTheme.typography.labelMedium, color = ZamaColors.Muted)
    }
}

@Composable
private fun EmptyProjects() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(ZamaColors.SurfaceAlt)
            .border(1.dp, ZamaColors.Line, RoundedCornerShape(22.dp))
            .padding(vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(ZamaColors.AccentTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.VideoLibrary, contentDescription = null, tint = ZamaColors.Accent, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(12.dp))
        Text("Abhi koi project nahi", style = MaterialTheme.typography.titleMedium, color = ZamaColors.Ink, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(4.dp))
        Text("New project dabao aur gallery se video chuno.", style = MaterialTheme.typography.bodyMedium, color = ZamaColors.Muted)
    }
}
