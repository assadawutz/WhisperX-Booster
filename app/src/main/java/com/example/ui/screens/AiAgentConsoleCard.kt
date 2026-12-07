package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.AgentChatMessage
import com.example.data.AgentSkillId
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.components.SegmentedChoicePill
import com.example.ui.theme.LocalGtColors

private data class QuickAgentMission(
    val id: String,
    val labelEn: String,
    val labelTh: String,
    val promptEn: String,
    val promptTh: String
)

private val QUICK_MISSIONS = listOf(
    QuickAgentMission(
        id = "ranked_ready",
        labelEn = "Ranked Auto-Tune",
        labelTh = "จูนลงแรงค์ 144FPS",
        promptEn = "Scan GT 50 Pro telemetry, enable Esports Max 144 FPS boost, clear RAM & cache, and lock DND Total Lockdown.",
        promptTh = "สแกนสถานะเครื่อง GT 50 Pro เปิดโหมด Esports Max 144 FPS ล้างแคชและ RAM พร้อมเปิดห้ามรบกวนเต็มรูปแบบ"
    ),
    QuickAgentMission(
        id = "hayate_dual",
        labelEn = "Hayate Dual-Stage + Macro",
        labelTh = "เซ็ต Hayate L1/R1 + Macro",
        promptEn = "Configure R1 as Light/Heavy Dual-Stage (Normal Attack + Ultimate, Recoil Assist 7) and program L1 Skill 1 -> Flicker macro.",
        promptTh = "ตั้งค่า R1 แบบกดเบา/หนัก (โจมตีปกติ + อัลติ, Recoil Assist 7) และตั้ง Macro L1 เป็น Skill 1 -> Flicker"
    ),
    QuickAgentMission(
        id = "low_ping_probe",
        labelEn = "SEA Low-Ping Probe",
        labelTh = "เช็คปิง SEA + Dual Wi-Fi/5G",
        promptEn = "Switch to SEA_TH Dual-Channel Pro with DNS Optimizer and probe live ping & jitter.",
        promptTh = "สลับเครือข่ายเป็น SEA_TH Dual Wi-Fi+5G เปิด DNS Optimizer แล้วทดสอบค่าปิงจริง"
    ),
    QuickAgentMission(
        id = "crimson_theme",
        labelEn = "Crimson Sharp HUD",
        labelTh = "ธีมแดงทรง Tactical Sharp",
        promptEn = "Customize HUD to Phantom Crimson theme, Tactical Sharp corners, and 90% overlay opacity, then fire R1 test pulse.",
        promptTh = "เปลี่ยนธีมเป็น Phantom Crimson กรอบแบบ Tactical Sharp ความทึบ Overlay 90% แล้วทดสอบสั่น R1"
    )
)

@Composable
fun AiAgentConsoleCard(
    messages: List<AgentChatMessage>,
    isBusy: Boolean,
    errorMessage: String?,
    isTh: Boolean,
    onSendPrompt: (String) -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current
    var draftPrompt by remember { mutableStateOf("") }

    fun submitDraft() {
        val clean = draftPrompt.trim()
        if (clean.isNotEmpty() && !isBusy) {
            onSendPrompt(clean)
            draftPrompt = ""
        }
    }

    GtPanelCard(
        modifier = modifier,
        accentColor = MaterialTheme.colorScheme.primary,
        highlighted = true
    ) {
        GtSectionHeader(
            icon = Icons.Filled.AutoAwesome,
            title = if (isTh) "WhisperX AI Agent (Function Calling & Skills)" else "WhisperX AI Agent (8 Live Skills)",
            subtitle = if (isTh) {
                "สั่งงานด้วยภาษาธรรมชาติให้ AI เรียกใช้ฟังก์ชันปรับเครื่อง แมปปุ่ม และจูนสกิลอัตโนมัติ"
            } else {
                "Autonomous Gemini commander that executes live hardware, trigger, macro & theme skills"
            },
            accentColor = MaterialTheme.colorScheme.primary,
            trailing = {
                if (messages.isNotEmpty()) {
                    IconButton(
                        onClick = onClearChat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("clear_agent_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = "Clear agent conversation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (isTh) "สกิลที่ AI Agent เรียกใช้งานได้จริง (${AgentSkillId.entries.size} Skills)" else "Connected Agent Skills (${AgentSkillId.entries.size})",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(AgentSkillId.entries) { skill ->
                Surface(
                    shape = MaterialTheme.shapes.extraSmall,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${skill.badge} • ${skill.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = if (isTh) "คำสั่งด่วน 1-Tap" else "1-Tap Autonomous Missions",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(6.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(QUICK_MISSIONS, key = { it.id }) { mission ->
                SegmentedChoicePill(
                    label = if (isTh) mission.labelTh else mission.labelEn,
                    selected = false,
                    accentColor = gtColors.rightTriggerAccent,
                    onClick = {
                        if (!isBusy) {
                            onSendPrompt(if (isTh) mission.promptTh else mission.promptEn)
                        }
                    },
                    testTag = "agent_mission_${mission.id}"
                )
            }
        }

        if (messages.isNotEmpty()) {
            Spacer(modifier = Modifier.height(12.dp))
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                messages.takeLast(6).forEach { msg ->
                    val bubbleBg = if (msg.isUser) {
                        gtColors.rightTriggerContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    }
                    val borderColor = if (msg.isUser) {
                        gtColors.rightTriggerAccent.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag(if (msg.isUser) "agent_user_msg_${msg.id}" else "agent_reply_msg_${msg.id}"),
                        shape = MaterialTheme.shapes.small,
                        color = bubbleBg,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (msg.isUser) "YOU" else "XBOOST AGENT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (msg.isUser) gtColors.rightTriggerAccent else MaterialTheme.colorScheme.primary
                            )

                            if (msg.executedSkills.isNotEmpty()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    msg.executedSkills.forEach { exec ->
                                        Surface(
                                            shape = MaterialTheme.shapes.extraSmall,
                                            color = if (exec.success) {
                                                gtColors.telemetrySuccessContainer
                                            } else {
                                                MaterialTheme.colorScheme.errorContainer
                                            }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = if (exec.success) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                                                    contentDescription = null,
                                                    tint = if (exec.success) gtColors.telemetrySuccess else MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(
                                                    text = "${exec.skillName} → ${exec.summary}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (exec.success) gtColors.telemetrySuccess else MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Text(
                                text = msg.text,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        if (isBusy) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                Text(
                    text = if (isTh) "XBOOST Agent กำลังเรียกใช้ Skills..." else "XBOOST Agent invoking device skills...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        if (!errorMessage.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = draftPrompt,
                onValueChange = { draftPrompt = it },
                placeholder = {
                    Text(
                        text = if (isTh) {
                            "สั่ง Agent เช่น ตั้ง R1 เป็น Ultimate + เปิดโหมด 144 FPS..."
                        } else {
                            "Command Agent: e.g. Set L1 Flicker, R1 Dual-Stage & Boost 144FPS"
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { submitDraft() }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("agent_command_input")
            )
            Surface(
                shape = MaterialTheme.shapes.small,
                color = if (draftPrompt.isNotBlank() && !isBusy) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            ) {
                IconButton(
                    onClick = { submitDraft() },
                    enabled = draftPrompt.isNotBlank() && !isBusy,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("agent_send_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send command to XBOOST Agent",
                        tint = if (draftPrompt.isNotBlank() && !isBusy) {
                            MaterialTheme.colorScheme.background
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }
        }
    }
}
