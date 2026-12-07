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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.GtPanelCard
import com.example.ui.components.GtSectionHeader
import com.example.ui.theme.LocalGtColors

@Composable
fun GamingBoosterConfigGuideCard(
    isTh: Boolean,
    modifier: Modifier = Modifier
) {
    val gtColors = LocalGtColors.current

    GtPanelCard(
        modifier = modifier,
        accentColor = MaterialTheme.colorScheme.primary,
        highlighted = true
    ) {
        GtSectionHeader(
            icon = Icons.Filled.Tune,
            title = if (isTh) "คู่มือการตั้งค่า Gaming Booster ขั้นสูงสุด" else "Gaming Booster Pro Configuration Guide",
            subtitle = if (isTh) {
                "แนวทางปรับแต่ง Dynamic RAM, จัดลำดับเครือข่าย และระงับแอปพื้นหลังเพื่อดัน FPS สูงสุด"
            } else {
                "Master guide for dynamic RAM, packet prioritization & background freezing for competitive FPS"
            },
            accentColor = MaterialTheme.colorScheme.primary
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GuideSectionItem(
                icon = Icons.Filled.Memory,
                title = if (isTh) "1. ระบบจัดการ RAM แบบไดนามิก (Dynamic RAM Management)" else "1. Dynamic RAM Management",
                desc = if (isTh) {
                    "• เปิด Auto-Clear RAM ก่อนเข้าเกมเพื่อเคลียร์แคชระบบและปิดบริการเบื้องหลังที่ไม่จำเป็น\n• รักษาพื้นที่ RAM ว่างขั้นต่ำ 1,500 MB ป้องกันอาการเฟรมดรอป (Stuttering) ระหว่างไฟต์ใหญ่\n• ใช้ Thread Priority Boost สำหรับเธรดเกมโดยตรง"
                } else {
                    "• Enable Auto-Clear RAM before launching to purge background caches.\n• Maintain >1,500 MB free RAM to prevent garbage collection stutters during team fights.\n• Assign foreground thread priority to the game render loop."
                },
                accentColor = MaterialTheme.colorScheme.primary
            )

            GuideSectionItem(
                icon = Icons.Filled.NetworkCheck,
                title = if (isTh) "2. จัดลำดับความสำคัญแพ็กเกจเครือข่าย (Network Packet Prioritization)" else "2. Network Packet Prioritization",
                desc = if (isTh) {
                    "• เปิด Dual Channel Pro (Wi-Fi + 5G Bonding) เพื่อสลับลิงก์อัตโนมัติเมื่อค่าปิงพุ่ง\n• เปิดใช้งาน Esports DNS Route Lock เพื่อเลี่ยงเส้นทางโหนดที่มีความหน่วงสูง\n• ตรวจสอบ Ping/Jitter ก่อนลงแรงค์ทุกครั้งเพื่อให้ค่าความหน่วงต่ำกว่า 35ms"
                } else {
                    "• Enable Dual Channel Pro (Wi-Fi + 5G bonding) for instant failover on packet loss.\n• Activate Esports DNS Route Lock to bypass congested routing nodes.\n• Run live TCP ping probe to verify latency remains under 35ms."
                },
                accentColor = gtColors.rightTriggerAccent
            )

            GuideSectionItem(
                icon = Icons.Filled.Speed,
                title = if (isTh) "3. ระงับกระบวนการพื้นหลัง (Background Process Suspension)" else "3. Background Process Suspension",
                desc = if (isTh) {
                    "• เปิดโหมด DND Total Lockdown เพื่อบล็อกการแจ้งเตือนและป๊อปอัปทุกชนิด\n• ระงับบริการซิงก์และอัปเดตอัตโนมัติเพื่อคืนทรัพยากร CPU ให้ SoC เต็ม 100%\n• ล็อกเพดานความร้อนที่ 41°C–44°C พร้อมเปิด Vapor Chamber Cooling ควบคู่"
                } else {
                    "• Enable DND Total Lockdown to suppress all banner notifications and popups.\n• Freeze sync services and background daemons to dedicate 100% CPU to the SoC.\n• Set thermal ceiling to 41°C–44°C with active vapor chamber cooling curve."
                },
                accentColor = gtColors.telemetrySuccess
            )
        }
    }
}

@Composable
private fun GuideSectionItem(
    icon: ImageVector,
    title: String,
    desc: String,
    accentColor: androidx.compose.ui.graphics.Color
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                shape = MaterialTheme.shapes.extraSmall,
                color = accentColor.copy(alpha = 0.15f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.padding(8.dp).size(20.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
