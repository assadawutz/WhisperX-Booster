package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.TriggerSide
import com.example.ui.UiState
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.theme.LocalGtColors

@Composable
fun InGameSandboxCard(
    state: UiState.Ready,
    isTh: Boolean,
    onFireTrigger: (TriggerSide) -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    var lastTriggerFired by remember { mutableStateOf<String?>(null) }
    var simulatedHits by remember { mutableIntStateOf(0) }
    var activeSkillEffect by remember { mutableStateOf("Ready for Combat") }

    val leftTrigger = state.activeProfile.leftTrigger
    val rightTrigger = state.activeProfile.rightTrigger

    GtPanelCard(
        modifier = modifier,
        accentColor = gtColors.rightTriggerAccent,
        highlighted = true
    ) {
        GtSectionHeader(
            icon = Icons.Filled.SportsEsports,
            title = if (isTh) "จำลองสนามแข่งจริง (In-App Arena Sandbox)" else "In-App Esports Practice Arena",
            subtitle = if (isTh) {
                "ทดสอบทริกเกอร์ L1/R1, มาโคร และปุ่มสกิลจำลองได้ทันทีภายในแอป"
            } else {
                "Test simulated ROV battle arena overlay, shoulder triggers & macro combos live"
            },
            accentColor = gtColors.rightTriggerAccent
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Simulated Game Screen Backdrop
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(210.dp)
                .testTag("in_game_sandbox_view"),
            shape = MaterialTheme.shapes.medium,
            color = Color(0xFF070913),
            border = BorderStroke(1.5.dp, gtColors.rightTriggerAccent.copy(alpha = 0.5f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF1B2341).copy(alpha = 0.6f),
                                Color(0xFF070913)
                            )
                        )
                    )
                    .padding(12.dp)
            ) {
                // Top Arena HUD Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(gtColors.telemetrySuccess))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "144 FPS • 18ms",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = "WHISPERX ARENA SIM",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = gtColors.rightTriggerAccent
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.Black.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                    ) {
                        Text(
                            text = "Hits: $simulatedHits",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Center Status Pill
                Box(
                    modifier = Modifier.align(Alignment.Center),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.Black.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, gtColors.rightTriggerAccent.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = activeSkillEffect,
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }

                // Bottom Simulated Triggers & Skill Pads
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Left Virtual Trigger Button (L1)
                    Button(
                        onClick = {
                            simulatedHits++
                            lastTriggerFired = "L1 (${leftTrigger.mappedButton.shortBadge})"
                            activeSkillEffect = "Executed L1: ${leftTrigger.mappedButton.displayName}"
                            onFireTrigger(TriggerSide.LEFT)
                        },
                        modifier = Modifier.size(72.dp, 56.dp).testTag("sandbox_trigger_l1"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = gtColors.leftTriggerAccent,
                            contentColor = MaterialTheme.colorScheme.background
                        )
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("L1", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(leftTrigger.mappedButton.shortBadge, style = MaterialTheme.typography.labelSmall)
                        }
                    }

                    // Right Virtual Trigger Button (R1)
                    Button(
                        onClick = {
                            simulatedHits++
                            lastTriggerFired = "R1 (${rightTrigger.mappedButton.shortBadge})"
                            activeSkillEffect = "Executed R1: ${rightTrigger.mappedButton.displayName} (${rightTrigger.pressType.label})"
                            onFireTrigger(TriggerSide.RIGHT)
                        },
                        modifier = Modifier.size(72.dp, 56.dp).testTag("sandbox_trigger_r1"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = gtColors.rightTriggerAccent,
                            contentColor = MaterialTheme.colorScheme.background
                        )
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("R1", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                            Text(rightTrigger.mappedButton.shortBadge, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                modifier = Modifier.weight(1f),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.TouchApp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (isTh) "ล่าสุด: ${lastTriggerFired ?: "ยังไม่มีการกด"}" else "Last: ${lastTriggerFired ?: "None"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
