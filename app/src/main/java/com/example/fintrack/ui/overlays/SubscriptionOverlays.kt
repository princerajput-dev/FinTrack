package com.example.fintrack.ui.overlays

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PauseCircle
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.BillingCycle
import com.example.fintrack.domain.ReminderLeadTime
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.domain.SubscriptionStatus
import com.example.fintrack.ui.components.DestructiveOutlineButton
import com.example.fintrack.ui.components.GradientPrimaryButton
import com.example.fintrack.ui.components.MerchantIconTile
import com.example.fintrack.ui.components.SecondaryOutlineButton
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.SupportedCurrency
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.model.formatCurrencyAmount
import com.example.fintrack.ui.model.formatTimestamp
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
private fun SheetCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(24.dp)
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(modifier = Modifier.padding(20.dp)) {
            content()
        }
    }
}

@Composable
private fun SelectionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Surface(
        modifier = modifier
            .defaultMinSize(minHeight = 40.dp)
            .clip(shape)
            .clickable(role = Role.RadioButton, onClick = onClick),
        shape = shape,
        color = if (selected) palette.primaryText else palette.mutedTrack,
        border = BorderStroke(1.dp, if (selected) palette.primaryText else palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) palette.onPrimaryCta else palette.primaryText,
                maxLines = 1
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SubscriptionEditorDialog(
    existing: RecurringEntity? = null,
    defaultCurrencyCode: String = "USD",
    onSave: (
        id: String?,
        title: String,
        amount: Double,
        currencyCode: String,
        billingCycle: BillingCycle,
        nextDueDate: LocalDate,
        category: TransactionCategory,
        paymentMethod: PaymentMethod,
        reminderLeadTime: ReminderLeadTime,
        notes: String,
        isFreeTrial: Boolean,
        trialEndDate: LocalDate?
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val palette = FinTrackTheme.palette
    var title by remember(existing?.id) { mutableStateOf(existing?.title ?: "") }
    var amountText by remember(existing?.id) {
        mutableStateOf(existing?.let { if (it.amount % 1.0 == 0.0) it.amount.toInt().toString() else it.amount.toString() } ?: "")
    }
    var currencyCode by remember(existing?.id) { mutableStateOf(existing?.currencyCode ?: defaultCurrencyCode) }
    var billingCycle by remember(existing?.id) {
        mutableStateOf(existing?.let { BillingCycle.fromString(it.frequency) } ?: BillingCycle.MONTHLY)
    }
    var nextDueDate by remember(existing?.id) {
        mutableStateOf(
            existing?.let { SubscriptionCalculations.dueDateOf(it) } ?: LocalDate.now().plusDays(1)
        )
    }
    var isFreeTrial by remember(existing?.id) { mutableStateOf(existing?.isFreeTrial ?: false) }
    var trialEndDate by remember(existing?.id) {
        mutableStateOf(
            existing?.let { SubscriptionCalculations.trialEndDateOf(it) }
                ?: existing?.let { SubscriptionCalculations.dueDateOf(it) }
                ?: LocalDate.now().plusDays(7)
        )
    }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: TransactionCategory.Subscriptions) }
    var paymentMethod by remember(existing?.id) { mutableStateOf(existing?.paymentMethod ?: PaymentMethod.CreditCard) }
    var reminderLeadTime by remember(existing?.id) {
        mutableStateOf(
            existing?.let { ReminderLeadTime.fromDays(it.reminderLeadDays) } ?: ReminderLeadTime.ONE_DAY
        )
    }
    var notes by remember(existing?.id) { mutableStateOf(existing?.notes ?: "") }
    var titleError by remember { mutableStateOf<String?>(null) }
    var amountError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTrialDatePicker by remember { mutableStateOf(false) }
    var showCurrencyMenu by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showPaymentMenu by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = palette.primaryText,
        unfocusedBorderColor = palette.border,
        focusedTextColor = palette.primaryText,
        unfocusedTextColor = palette.primaryText,
        focusedLabelColor = palette.primaryText,
        unfocusedLabelColor = palette.secondaryText,
        focusedContainerColor = palette.surface,
        unfocusedContainerColor = palette.surface,
        cursorColor = palette.primaryText
    )

    SheetCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (existing == null) "Add subscription" else "Edit subscription",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primaryText
                    )
                    Text(
                        text = "Tracked locally on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = palette.secondaryText
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it
                    if (titleError != null) titleError = null
                },
                label = { Text("Name") },
                placeholder = { Text("Netflix, iCloud, Rent") },
                singleLine = true,
                isError = titleError != null,
                supportingText = titleError?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { input ->
                        amountText = input
                        if (amountError != null) amountError = null
                    },
                    label = { Text("Amount") },
                    placeholder = { Text("0.00") },
                    singleLine = true,
                    isError = amountError != null,
                    supportingText = amountError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = MaterialTheme.typography.bodyLarge.withTabularNumerals(),
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.weight(1f)
                )

                Box(modifier = Modifier.padding(top = 8.dp)) {
                    Surface(
                        modifier = Modifier
                            .height(54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { showCurrencyMenu = true },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.mutedTrack,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = currencyCode,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                color = palette.primaryText
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showCurrencyMenu,
                        onDismissRequest = { showCurrencyMenu = false }
                    ) {
                        SupportedCurrency.entries.forEach { currency ->
                            DropdownMenuItem(
                                text = { Text("${currency.code} (${currency.symbol.trim()}) · ${currency.currencyName}") },
                                onClick = {
                                    currencyCode = currency.code
                                    showCurrencyMenu = false
                                }
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Billing cycle",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryText
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BillingCycle.entries.forEach { cycle ->
                        SelectionPill(
                            label = cycle.label,
                            selected = billingCycle == cycle,
                            onClick = { billingCycle = cycle },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Next expected charge date",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryText
                )
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button) { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    color = palette.surface,
                    border = BorderStroke(1.dp, palette.border)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = nextDueDate.format(DateTimeFormatter.ofPattern("EEEE, MMM d, yyyy", Locale.getDefault())),
                            style = MaterialTheme.typography.bodyLarge.withTabularNumerals(),
                            color = palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = "Pick next charge date",
                            tint = palette.secondaryText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Reminder lead time",
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.secondaryText
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReminderLeadTime.entries.forEach { lead ->
                        SelectionPill(
                            label = lead.label,
                            selected = reminderLeadTime == lead,
                            onClick = { reminderLeadTime = lead }
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = palette.border)

            Text(
                text = "Optional details",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.secondaryText
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { showCategoryMenu = true },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("Category", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                            Text(
                                category.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showCategoryMenu,
                        onDismissRequest = { showCategoryMenu = false }
                    ) {
                        TransactionCategory.entries
                            .filter { it != TransactionCategory.Income }
                            .forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        category = option
                                        showCategoryMenu = false
                                    }
                                )
                            }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(role = Role.Button) { showPaymentMenu = true },
                        shape = RoundedCornerShape(14.dp),
                        color = palette.surface,
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("Payment", style = MaterialTheme.typography.bodySmall, color = palette.secondaryText)
                            Text(
                                paymentMethod.label,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    DropdownMenu(
                        expanded = showPaymentMenu,
                        onDismissRequest = { showPaymentMenu = false }
                    ) {
                        PaymentMethod.entries.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method.label) },
                                onClick = {
                                    paymentMethod = method
                                    showPaymentMenu = false
                                }
                            )
                        }
                    }
                }
            }

            // Free trial toggle
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.mutedTrack,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Free trial",
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.primaryText
                            )
                            Text(
                                text = "Remind before trial converts to paid",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.secondaryText
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = isFreeTrial,
                            onCheckedChange = { checked ->
                                isFreeTrial = checked
                                if (checked) {
                                    trialEndDate = nextDueDate
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = palette.onPrimaryCta,
                                checkedTrackColor = palette.primaryText,
                                uncheckedThumbColor = palette.secondaryText,
                                uncheckedTrackColor = palette.surface,
                                uncheckedBorderColor = palette.border
                            )
                        )
                    }
                    if (isFreeTrial) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button) { showTrialDatePicker = true },
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.border)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Cancel before / trial ends",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.secondaryText
                                    )
                                    Text(
                                        text = trialEndDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())),
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold).withTabularNumerals(),
                                        color = palette.primaryText
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Outlined.CalendarToday,
                                    contentDescription = "Pick trial end date",
                                    tint = palette.secondaryText,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("Notes (optional)") },
                placeholder = { Text("Plan tier, cancellation instructions, etc.") },
                maxLines = 3,
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(4.dp))

            GradientPrimaryButton(
                text = if (existing == null) "Save subscription" else "Save changes",
                icon = Icons.Rounded.Check,
                onClick = {
                    val trimmedTitle = title.trim()
                    val parsedAmount = amountText.trim().replace(",", "").toDoubleOrNull()
                    var valid = true
                    if (trimmedTitle.isEmpty()) {
                        titleError = "Enter a subscription name."
                        valid = false
                    }
                    if (parsedAmount == null || !parsedAmount.isFinite() || parsedAmount <= 0.0) {
                        amountError = "Enter a valid amount greater than 0."
                        valid = false
                    }
                    if (!valid || parsedAmount == null) return@GradientPrimaryButton

                    onSave(
                        existing?.id,
                        trimmedTitle,
                        parsedAmount,
                        currencyCode,
                        billingCycle,
                        nextDueDate,
                        category,
                        paymentMethod,
                        reminderLeadTime,
                        notes.trim(),
                        isFreeTrial,
                        if (isFreeTrial) trialEndDate else null
                    )
                },
                modifier = Modifier.fillMaxWidth()
            )

            SecondaryOutlineButton(
                text = "Cancel",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = nextDueDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            val picked = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                            nextDueDate = picked
                            if (isFreeTrial && existing == null) {
                                trialEndDate = picked
                            }
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showTrialDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = trialEndDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showTrialDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            trialEndDate = Instant.ofEpochMilli(millis).atZone(ZoneId.of("UTC")).toLocalDate()
                        }
                        showTrialDatePicker = false
                    }
                ) {
                    Text("Select", fontWeight = FontWeight.SemiBold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTrialDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
fun SubscriptionDetailsDialog(
    subscription: RecurringEntity,
    onMarkPaid: () -> Unit,
    onSnooze: () -> Unit,
    onEdit: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onMarkCancelled: () -> Unit,
    onRequestDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = FinTrackTheme.palette
    val today = LocalDate.now()
    val dueDate = SubscriptionCalculations.dueDateOf(subscription)
    val daysUntil = SubscriptionCalculations.daysUntilDue(dueDate, today)
    val status = SubscriptionStatus.fromString(subscription.status)
    val cycle = BillingCycle.fromString(subscription.frequency)
    val leadTime = ReminderLeadTime.fromDays(subscription.reminderLeadDays)
    val isActive = status == SubscriptionStatus.ACTIVE
    val isUrgent = isActive && SubscriptionCalculations.isUrgent(daysUntil)
    val amountText = formatCurrencyAmount(subscription.amount, subscription.currencyCode)
    val monthlyEq = formatCurrencyAmount(
        SubscriptionCalculations.monthlyEquivalent(subscription.amount, cycle),
        subscription.currencyCode
    )

    SheetCard {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MerchantIconTile(
                    title = subscription.title,
                    merchant = subscription.merchant.ifBlank { subscription.title },
                    category = subscription.category,
                    isIncome = subscription.isIncome,
                    size = 48.dp,
                    cornerRadius = 14.dp
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subscription.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.primaryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$amountText ${cycle.shortInterval}",
                        style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                        color = palette.secondaryText
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = palette.secondaryText
                    )
                }
            }

            // Status pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeBg = when {
                    status == SubscriptionStatus.ACTIVE && isUrgent -> palette.accentRedTint
                    status == SubscriptionStatus.ACTIVE -> palette.accentGreenTint
                    else -> palette.mutedTrack
                }
                val badgeFg = when {
                    status == SubscriptionStatus.ACTIVE && isUrgent -> palette.accentRed
                    status == SubscriptionStatus.ACTIVE -> palette.accentGreen
                    else -> palette.secondaryText
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(badgeFg)
                        )
                        Text(
                            text = if (isActive) SubscriptionCalculations.renewalTimingLabel(daysUntil) else status.label,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold).withTabularNumerals(),
                            color = badgeFg
                        )
                    }
                }
                if (cycle != BillingCycle.MONTHLY && isActive) {
                    Text(
                        text = "≈ $monthlyEq/mo",
                        style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                        color = palette.secondaryText
                    )
                }
            }

            // Detail rows
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = palette.mutedTrack,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DetailLine(
                        label = "Next expected date",
                        value = dueDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
                    )
                    if (subscription.isFreeTrial) {
                        val trialDate = SubscriptionCalculations.trialEndDateOf(subscription) ?: dueDate
                        DetailLine(
                            label = "Free trial ends",
                            value = trialDate.format(DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault()))
                        )
                    }
                    DetailLine(label = "Reminder", value = leadTime.label)
                    DetailLine(label = "Category", value = subscription.category.label)
                    DetailLine(label = "Payment method", value = subscription.paymentMethod.label)
                    if (subscription.lastProcessedDate > 0L) {
                        DetailLine(
                            label = "Last paid",
                            value = formatTimestamp(subscription.lastProcessedDate, "MMM d, yyyy")
                        )
                    }
                    if (subscription.cancelledDate != null) {
                        DetailLine(
                            label = "Cancelled on",
                            value = formatTimestamp(subscription.cancelledDate, "MMM d, yyyy")
                        )
                    }
                    if (subscription.snoozedUntil > System.currentTimeMillis()) {
                        DetailLine(
                            label = "Snoozed until",
                            value = formatTimestamp(subscription.snoozedUntil, "MMM d, h:mm a")
                        )
                    }
                    if (subscription.notes.isNotBlank()) {
                        HorizontalDivider(thickness = 1.dp, color = palette.border)
                        Text(
                            text = subscription.notes,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.secondaryText
                        )
                    }
                }
            }

            if (isActive) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onMarkPaid),
                    shape = CircleShape,
                    color = palette.accentGreen,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Mark paid",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
                Text(
                    text = if (subscription.isFreeTrial) {
                        "Logs one actual expense, ends trial status, and advances the next due date."
                    } else {
                        "Logs one actual expense and advances the next due date."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecondaryOutlineButton(
                        text = "Snooze",
                        icon = Icons.Outlined.Snooze,
                        onClick = onSnooze,
                        modifier = Modifier.weight(1f),
                        height = 46.dp
                    )
                    SecondaryOutlineButton(
                        text = "Edit",
                        icon = Icons.Outlined.Edit,
                        onClick = onEdit,
                        modifier = Modifier.weight(1f),
                        height = 46.dp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SecondaryOutlineButton(
                        text = "Pause",
                        icon = Icons.Outlined.PauseCircle,
                        onClick = onPause,
                        modifier = Modifier.weight(1f),
                        height = 46.dp
                    )
                    SecondaryOutlineButton(
                        text = "Cancel",
                        icon = Icons.Outlined.Block,
                        onClick = onMarkCancelled,
                        modifier = Modifier.weight(1f),
                        height = 46.dp
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    GradientPrimaryButton(
                        text = "Resume",
                        icon = Icons.Outlined.PlayCircle,
                        onClick = onResume,
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryOutlineButton(
                        text = "Edit",
                        icon = Icons.Outlined.Edit,
                        onClick = onEdit,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (status == SubscriptionStatus.PAUSED) {
                    SecondaryOutlineButton(
                        text = "Mark cancelled",
                        icon = Icons.Outlined.Block,
                        onClick = onMarkCancelled,
                        modifier = Modifier.fillMaxWidth(),
                        height = 46.dp
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = palette.border)

            DestructiveOutlineButton(
                text = "Delete subscription",
                icon = Icons.Outlined.Delete,
                onClick = onRequestDelete,
                modifier = Modifier.fillMaxWidth(),
                height = 46.dp
            )
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    val palette = FinTrackTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.secondaryText
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold).withTabularNumerals(),
            color = palette.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun DeleteSubscriptionDialog(
    subscription: RecurringEntity,
    onKeep: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    val palette = FinTrackTheme.palette
    SheetCard {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(palette.accentRedTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = palette.accentRed,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = "Delete ${subscription.title}?",
                style = MaterialTheme.typography.titleLarge,
                color = palette.primaryText
            )
            Text(
                text = "This removes the subscription and cancels any scheduled reminders. Previously recorded payment expenses will remain in your Activity history.",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.secondaryText
            )
            GradientPrimaryButton(
                text = "Keep subscription",
                onClick = onKeep,
                modifier = Modifier.fillMaxWidth()
            )
            DestructiveOutlineButton(
                text = "Delete subscription",
                icon = Icons.Outlined.Delete,
                onClick = onConfirmDelete,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
