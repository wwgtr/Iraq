package com.quran.techcsl.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.quran.techcsl.data.user.UserDataRepository
import com.quran.techcsl.telegram.TelegramLinks
import com.quran.techcsl.ui.theme.themeSeeds
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val userRepo = remember { UserDataRepository(context) }
    val scope = rememberCoroutineScope()
    val settings by userRepo.themeSettingsFlow().collectAsState(initial = null)
    val current = settings ?: return

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("المظهر", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(16.dp))

            Text("اللون", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                themeSeeds.forEach { seed ->
                    val selected = current.seedId == seed.id
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(seed.lightPrimary)
                            .border(
                                width = if (selected) 3.dp else 0.dp,
                                color = MaterialTheme.colorScheme.onSurface,
                                shape = CircleShape,
                            )
                            .clickable { scope.launch { userRepo.saveThemeSettings(current.copy(seedId = seed.id)) } },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Text("الوضع الليلي", fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = listOf("system" to "تلقائي", "light" to "فاتح", "dark" to "داكن")
                options.forEach { (value, label) ->
                    FilterChip(
                        selected = current.darkMode == value,
                        onClick = { scope.launch { userRepo.saveThemeSettings(current.copy(darkMode = value)) } },
                        label = { Text(label) },
                    )
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("خط المصحف العثماني", fontWeight = FontWeight.Bold)
                    Text(
                        "عرض آيات القراءة برسم المصحف الحقيقي بدل النص العادي",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
                Switch(
                    checked = current.useMushafFont,
                    onCheckedChange = { scope.launch { userRepo.saveThemeSettings(current.copy(useMushafFont = it)) } },
                )
            }

            Spacer(Modifier.height(20.dp))
            HorizontalDivider()
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth().clickable { TelegramLinks.openChannel(context) },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Default.Send, contentDescription = null)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("تابعنا على تليجرام", fontWeight = FontWeight.Bold)
                    Text(
                        "تحديثات التطبيق والدعم الفني",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.outline,
                    )
                }
            }
        }
    }
}
