package com.example.fintrack.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.fintrack.data.preferences.AppThemeMode
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.ui.components.FinTrackCard
import com.example.fintrack.ui.model.SupportedCurrency
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    themeMode: AppThemeMode,
    currencyCode: String,
    notificationsEnabled: Boolean,
    activeSubscriptionsCount: Int,
    reminderHour: Int = SubscriptionCalculations.DEFAULT_REMINDER_HOUR,
    reminderMinute: Int = 0,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onSelectReminderTime: (hour: Int, minute: Int) -> Unit,
    onManageNotifications: () -> Unit,
    onReconcileReminders: () -> Unit,
    onOpenCurrencySelection: () -> Unit,
    onOpenSubscriptions: () -> Unit,
    onOpenAddCategory: () -> Unit,
    onExportFullBackup: () -> Unit,
    onRestoreFullBackup: () -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onBack: () -> Unit
) {
    val palette = FinTrackTheme.palette
    val currentCurrency = SupportedCurrency.fromCode(currencyCode)
    var showReminderTimeDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Fixed top bar so scrolled content never collides with the status bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = onBack),
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = palette.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = "Settings",
                style = MaterialTheme.typography.headlineMedium,
                color = palette.primaryText
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Appearance
            SettingsSection(title = "Appearance") {
                FinTrackCard(cornerRadius = 22.dp, contentPadding = PaddingValues(16.dp)) {
                    Text(
                        text = "Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.primaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Follow your device setting or choose light or dark.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppThemeMode.entries.forEach { mode ->
                            val selected = themeMode == mode
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable(role = Role.RadioButton) { onSelectThemeMode(mode) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) palette.primaryText else palette.mutedTrack,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) palette.primaryText else palette.border
                                ),
                                tonalElevation = 0.dp,
                                shadowElevation = 0.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        color = if (selected) palette.onPrimaryCta else palette.primaryText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Notifications & Reminders
            SettingsSection(title = "Notifications") {
                SettingsGroupCard {
                    SettingsRow(
                        icon = Icons.Outlined.Notifications,
                        title = "Manage notifications",
                        subtitle = if (notificationsEnabled) "Allowed for renewal alerts" else "Muted · tap to enable",
                        trailingDotColor = if (notificationsEnabled) palette.accentGreen else palette.accentRed,
                        onClick = onManageNotifications
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = palette.border
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Schedule,
                        title = "Preferred reminder time",
                        subtitle = SubscriptionCalculations.formatReminderTime(reminderHour, reminderMinute),
                        onClick = { showReminderTimeDialog = true }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = palette.border
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Sync,
                        title = "Resync reminders",
                        subtitle = "Refresh scheduled local alerts from saved items",
                        onClick = onReconcileReminders
                    )
                }
            }

            // Preferences
            SettingsSection(title = "Preferences") {
                SettingsGroupCard {
                    SettingsRow(
                        icon = Icons.Outlined.Payments,
                        title = "Currency",
                        subtitle = "${currentCurrency.symbol.trim()} ${currentCurrency.code} · ${currentCurrency.currencyName}",
                        onClick = onOpenCurrencySelection
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = palette.border
                    )
                    SettingsRow(
                        icon = Icons.Outlined.EventRepeat,
                        title = "Subscriptions & renewals",
                        subtitle = "$activeSubscriptionsCount active ${if (activeSubscriptionsCount == 1) "subscription" else "subscriptions"}",
                        onClick = onOpenSubscriptions
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = palette.border
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Category,
                        title = "Create custom category",
                        subtitle = "Add a custom label and color tag",
                        onClick = onOpenAddCategory
                    )
                }
            }

            // Full Backup & CSV
            SettingsSection(title = "Local backup") {
                SettingsGroupCard {
                    SettingsRow(
                        icon = Icons.Outlined.Upload,
                        title = "Export full backup (JSON)",
                        subtitle = "Subscriptions, trials, transactions, budgets & settings",
                        onClick = onExportFullBackup
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = palette.border
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Download,
                        title = "Restore full backup (JSON)",
                        subtitle = "Recover everything from a local backup file",
                        onClick = onRestoreFullBackup
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = palette.border
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Upload,
                        title = "Export transactions as CSV",
                        subtitle = "Spreadsheet copy of recorded transactions",
                        onClick = onExportCsv
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        thickness = 1.dp,
                        color = palette.border
                    )
                    SettingsRow(
                        icon = Icons.Outlined.Download,
                        title = "Import transactions from CSV backup",
                        subtitle = "Import transaction rows from a CSV file",
                        onClick = onImportCsv
                    )
                }
            }

            // About footer
            FinTrackCard(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                Text(
                    text = "FinTrack · On-device",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = palette.primaryText
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "All subscriptions, transactions, and preferences stay stored locally on this device. No cloud sync or account required.",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText
                )
            }
        }
    }

    if (showReminderTimeDialog) {
        val timeState = rememberTimePickerState(
            initialHour = reminderHour,
            initialMinute = reminderMinute,
            is24Hour = false
        )
        val presets = listOf(8 to 0, 9 to 0, 12 to 0, 18 to 0, 20 to 0)
        AlertDialog(
            onDismissRequest = { showReminderTimeDialog = false },
            containerColor = palette.surface,
            title = {
                Text(
                    text = "Preferred reminder time",
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.primaryText
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "Reminders target this local time. Actual delivery may vary slightly with Android battery optimization.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        presets.forEach { (h, m) ->
                            val selected = timeState.hour == h && timeState.minute == m
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable(role = Role.RadioButton) {
                                        onSelectReminderTime(h, m)
                                        showReminderTimeDialog = false
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.primaryText else palette.mutedTrack,
                                border = BorderStroke(1.dp, if (selected) palette.primaryText else palette.border)
                            ) {
                                Text(
                                    text = SubscriptionCalculations.formatReminderTime(h, m),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold).withTabularNumerals(),
                                    color = if (selected) palette.onPrimaryCta else palette.primaryText,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                    TimeInput(state = timeState)
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onSelectReminderTime(timeState.hour, timeState.minute)
                        showReminderTimeDialog = false
                    }
                ) {
                    Text("Save", fontWeight = FontWeight.SemiBold, color = palette.primaryText)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReminderTimeDialog = false }) {
                    Text("Cancel", color = palette.secondaryText)
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable () -> Unit
) {
    val palette = FinTrackTheme.palette
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = palette.secondaryText,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        content()
    }
}

@Composable
private fun SettingsGroupCard(
    content: @Composable () -> Unit
) {
    val palette = FinTrackTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column { content() }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingDotColor: androidx.compose.ui.graphics.Color? = null,
    onClick: () -> Unit
) {
    val palette = FinTrackTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 64.dp)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(palette.mutedTrack),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.primaryText,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                color = palette.secondaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailingDotColor != null) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(trailingDotColor)
            )
            Spacer(modifier = Modifier.width(8.dp))
        } else {
            Spacer(modifier = Modifier.width(8.dp))
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.secondaryText,
            modifier = Modifier.size(18.dp)
        )
    }
}
