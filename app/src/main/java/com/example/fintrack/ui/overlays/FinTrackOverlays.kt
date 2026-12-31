package com.example.fintrack.ui.overlays

import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogWindowProvider
import com.example.fintrack.ui.components.DestructiveOutlineButton
import com.example.fintrack.ui.components.GradientPrimaryButton
import com.example.fintrack.ui.components.SecondaryOutlineButton
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.SupportedCurrency
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.model.TransactionItem
import com.example.fintrack.ui.model.formatTimestamp
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals
import com.example.fintrack.ui.viewmodel.ExpensePeriod
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
private fun OverlayContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window
        if (window != null) {
            window.setDimAmount(0.65f)
        }
    }

    val shape = RoundedCornerShape(24.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 24.dp,
                shape = shape,
                ambientColor = Color(0x66000000),
                spotColor = Color(0x99000000)
            )
            .clip(shape)
            .background(FinTrackTheme.palette.surface)
            .border(1.dp, FinTrackTheme.palette.border, shape)
            .padding(20.dp)
    ) {
        content()
    }
}

@Composable
private fun OverlayFieldRow(
    label: String,
    value: String,
    onValueChange: ((String) -> Unit)? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    placeholder: String = "",
    readOnly: Boolean = false
) {
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(FinTrackTheme.palette.mutedTrack)
            .border(1.dp, FinTrackTheme.palette.border, shape)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp).withTabularNumerals(),
            color = FinTrackTheme.palette.secondaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.width(12.dp))
        if (onValueChange != null) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                readOnly = readOnly,
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                textStyle = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 14.sp,
                    color = FinTrackTheme.palette.primaryText,
                    textAlign = TextAlign.End
                ).withTabularNumerals(),
                cursorBrush = SolidColor(FinTrackTheme.palette.accentGreen),
                modifier = Modifier.weight(1f),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterEnd) {
                        if (value.isBlank() && placeholder.isNotEmpty()) {
                            Text(
                                text = placeholder,
                                color = FinTrackTheme.palette.secondaryText,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        innerTextField()
                    }
                }
            )
        } else {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp).withTabularNumerals(),
                color = FinTrackTheme.palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CustomChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(50)
    val bgColor = if (selected) FinTrackTheme.palette.accentGreenTint else FinTrackTheme.palette.mutedTrack
    val borderColor = if (selected) FinTrackTheme.palette.accentGreen else FinTrackTheme.palette.border
    val textColor = if (selected) FinTrackTheme.palette.accentGreen else FinTrackTheme.palette.secondaryText
    val fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium

    Box(
        modifier = modifier
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp),
            color = textColor,
            fontWeight = fontWeight
        )
    }
}

@Composable
fun DateRangeOverlay(
    selectedPeriod: ExpensePeriod,
    onSelectPeriod: (ExpensePeriod) -> Unit,
    onDismiss: () -> Unit
) {
    val now = LocalDate.now()
    val thisMonth = ExpensePeriod.currentMonth()
    val lastMonthDate = now.minusMonths(1)
    val lastMonth = ExpensePeriod(
        lastMonthDate.withDayOfMonth(1),
        lastMonthDate.withDayOfMonth(lastMonthDate.lengthOfMonth())
    )
    val thisYear = ExpensePeriod(LocalDate.of(now.year, 1, 1), LocalDate.of(now.year, 12, 31))
    var customStart by remember(selectedPeriod) { mutableStateOf(selectedPeriod.start) }
    var customEnd by remember(selectedPeriod) { mutableStateOf(selectedPeriod.endInclusive) }
    var pickStart by remember { mutableStateOf(false) }
    var pickEnd by remember { mutableStateOf(false) }
    OverlayContainer {
        Column {
            Text(
                text = "REPORTING PERIOD",
                style = MaterialTheme.typography.labelSmall,
                color = FinTrackTheme.palette.secondaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Date range",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = FinTrackTheme.palette.primaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Choose a reporting period for your dashboard and activity.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = FinTrackTheme.palette.secondaryText
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("This month" to thisMonth, "Last month" to lastMonth, "This year" to thisYear)
                    .forEach { (label, value) ->
                        CustomChip(
                            selected = selectedPeriod == value,
                            onClick = { onSelectPeriod(value) },
                            label = label,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "From ${customStart.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy"))}",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FinTrackTheme.palette.mutedTrack)
                        .clickable { pickStart = true }
                        .padding(10.dp),
                    color = FinTrackTheme.palette.primaryText,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "To ${customEnd.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy"))}",
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(FinTrackTheme.palette.mutedTrack)
                        .clickable { pickEnd = true }
                        .padding(10.dp),
                    color = FinTrackTheme.palette.primaryText,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                "Use custom range",
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        onSelectPeriod(ExpensePeriod(
                            minOf(customStart, customEnd),
                            maxOf(customStart, customEnd)
                        ))
                    }
                    .padding(8.dp),
                color = FinTrackTheme.palette.accentGreen,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(18.dp))

            GradientPrimaryButton(
                text = "Done",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
        }
    }
    if (pickStart) {
        TransactionDatePicker(
            timestamp = customStart.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            onDismiss = { pickStart = false },
            onSelect = {
                customStart = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                pickStart = false
            }
        )
    }
    if (pickEnd) {
        TransactionDatePicker(
            timestamp = customEnd.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli(),
            onDismiss = { pickEnd = false },
            onSelect = {
                customEnd = Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate()
                pickEnd = false
            }
        )
    }
}

@Composable
fun CurrencySelectionOverlay(
    selectedCurrencyCode: String,
    onSelectCurrency: (String) -> Unit,
    onDismiss: () -> Unit
) {
    OverlayContainer {
        Column {
            Text(
                text = "CURRENCY & REGION",
                style = MaterialTheme.typography.labelSmall,
                color = FinTrackTheme.palette.secondaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Select currency",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = FinTrackTheme.palette.primaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Choose your preferred currency symbol for all income, expenses, and budgets.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = FinTrackTheme.palette.secondaryText
            )
            Spacer(modifier = Modifier.height(16.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SupportedCurrency.entries.forEach { currency ->
                    val isSelected = currency.code.equals(selectedCurrencyCode, ignoreCase = true)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (isSelected) FinTrackTheme.palette.accentGreenTint else FinTrackTheme.palette.mutedTrack)
                            .border(1.dp, if (isSelected) FinTrackTheme.palette.accentGreen else FinTrackTheme.palette.border, RoundedCornerShape(14.dp))
                            .clickable {
                                onSelectCurrency(currency.code)
                                onDismiss()
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(FinTrackTheme.palette.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = currency.symbol,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = FinTrackTheme.palette.accentGreen
                                )
                            }
                            Column {
                                Text(
                                    text = currency.currencyName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                                    color = FinTrackTheme.palette.primaryText
                                )
                                Text(
                                    text = currency.code,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = FinTrackTheme.palette.secondaryText
                                )
                            }
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = FinTrackTheme.palette.accentGreen,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            SecondaryOutlineButton(
                text = "Close",
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
        }
    }
}

@Composable
fun AddRecurringOverlay(
    onSave: (title: String, merchant: String, category: TransactionCategory, amount: Double, isIncome: Boolean, paymentMethod: PaymentMethod, frequency: String, nextDueDate: Long) -> Unit,
    onCancel: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TransactionCategory.Subscriptions) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.CreditCard) }
    var frequency by remember { mutableStateOf("MONTHLY") }
    var nextDueDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var isIncome by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showPaymentMenu by remember { mutableStateOf(false) }

    OverlayContainer {
        Column {
            Text(
                text = "RECURRING & SUBSCRIPTION",
                style = MaterialTheme.typography.labelSmall,
                color = FinTrackTheme.palette.secondaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Add recurring bill",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = FinTrackTheme.palette.primaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Schedule automatic logging and renewal reminders.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = FinTrackTheme.palette.secondaryText
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomChip(selected = !isIncome, onClick = { isIncome = false }, label = "Expense")
                    CustomChip(selected = isIncome, onClick = { isIncome = true }, label = "Income")
                }
                OverlayFieldRow(label = "Subscription / Title", value = title, onValueChange = { title = it }, placeholder = "e.g. Netflix, Rent, Salary")
                OverlayFieldRow(
                    label = "Amount",
                    value = amountText,
                    onValueChange = { amountText = it },
                    keyboardType = KeyboardType.Decimal,
                    placeholder = "0.00"
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomChip(selected = frequency == "MONTHLY", onClick = { frequency = "MONTHLY" }, label = "Monthly")
                    CustomChip(selected = frequency == "WEEKLY", onClick = { frequency = "WEEKLY" }, label = "Weekly")
                    CustomChip(selected = frequency == "YEARLY", onClick = { frequency = "YEARLY" }, label = "Yearly")
                }
                Box {
                    OverlayFieldRow(label = "Category", value = category.label, onValueChange = { }, readOnly = true)
                    Box(Modifier.matchParentSize().clickable { showCategoryMenu = true })
                    DropdownMenu(expanded = showCategoryMenu, onDismissRequest = { showCategoryMenu = false }) {
                        TransactionCategory.entries.filter { it != TransactionCategory.Income }.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = { category = option; showCategoryMenu = false }
                            )
                        }
                    }
                }
                Box {
                    OverlayFieldRow(label = "Payment method", value = paymentMethod.label, onValueChange = { }, readOnly = true)
                    Box(Modifier.matchParentSize().clickable { showPaymentMenu = true })
                    DropdownMenu(expanded = showPaymentMenu, onDismissRequest = { showPaymentMenu = false }) {
                        PaymentMethod.entries.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method.label) },
                                onClick = { paymentMethod = method; showPaymentMenu = false }
                            )
                        }
                    }
                }
                Box {
                    OverlayFieldRow(
                        label = "First due date",
                        value = formatTimestamp(nextDueDate, "MMM d, yyyy"),
                        onValueChange = { },
                        readOnly = true
                    )
                    Box(Modifier.matchParentSize().clickable { showDatePicker = true })
                }
            }

            validationError?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(it, color = FinTrackTheme.palette.accentRed, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(18.dp))

            GradientPrimaryButton(
                text = "Save recurring item",
                icon = Icons.Rounded.Check,
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0.0 || title.isBlank()) {
                        validationError = "Enter a valid title and amount."
                        return@GradientPrimaryButton
                    }
                    validationError = null
                    onSave(
                        title.trim(),
                        merchant.ifBlank { title.trim() },
                        category,
                        amount,
                        isIncome,
                        paymentMethod,
                        frequency,
                        nextDueDate
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            SecondaryOutlineButton(
                text = "Cancel",
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
        }
    }
    if (showDatePicker) {
        TransactionDatePicker(
            timestamp = nextDueDate,
            onDismiss = { showDatePicker = false },
            onSelect = { nextDueDate = it; showDatePicker = false }
        )
    }
}

@Composable
fun AddCategoryOverlay(
    onSave: (name: String, colorHex: String, isIncome: Boolean) -> Unit,
    onCancel: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var isIncome by remember { mutableStateOf(false) }
    var selectedColor by remember { mutableStateOf("#10B981") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val colors = listOf("#10B981", "#3B82F6", "#F59E0B", "#8B5CF6", "#EF4444", "#06B6D4", "#EC4899", "#6366F1")

    OverlayContainer {
        Column {
            Text(
                text = "CUSTOM CATEGORY",
                style = MaterialTheme.typography.labelSmall,
                color = FinTrackTheme.palette.secondaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "New category",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = FinTrackTheme.palette.primaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Create a custom category with a name and color tag.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = FinTrackTheme.palette.secondaryText
            )

            Spacer(modifier = Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomChip(selected = !isIncome, onClick = { isIncome = false }, label = "Expense Category")
                    CustomChip(selected = isIncome, onClick = { isIncome = true }, label = "Income Category")
                }
                OverlayFieldRow(
                    label = "Category name",
                    value = name,
                    onValueChange = { name = it },
                    placeholder = "e.g. Freelance, Pets, Gaming"
                )

                Text("Color tag", style = MaterialTheme.typography.bodyMedium, color = FinTrackTheme.palette.secondaryText)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    colors.forEach { hex ->
                        val color = Color(android.graphics.Color.parseColor(hex))
                        val isSelected = selectedColor == hex
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) FinTrackTheme.palette.primaryText else Color.Transparent,
                                    shape = CircleShape
                                )
                                .clickable { selectedColor = hex }
                        )
                    }
                }
            }

            validationError?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(it, color = FinTrackTheme.palette.accentRed, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(20.dp))

            GradientPrimaryButton(
                text = "Save category",
                icon = Icons.Rounded.Check,
                onClick = {
                    if (name.isBlank()) {
                        validationError = "Enter a valid category name."
                        return@GradientPrimaryButton
                    }
                    validationError = null
                    onSave(name.trim(), selectedColor, isIncome)
                },
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            SecondaryOutlineButton(
                text = "Cancel",
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
        }
    }
}

@Composable
fun LogExpenseOverlay(
    onSave: (TransactionItem) -> Unit,
    onCancel: () -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TransactionCategory.Food) }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.Cash) }
    var timestamp by remember { mutableStateOf(System.currentTimeMillis()) }
    var isIncome by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showPaymentMenu by remember { mutableStateOf(false) }

    OverlayContainer {
        Column {
            Text(
                text = "LOCAL TRANSACTION ENTRY",
                style = MaterialTheme.typography.labelSmall,
                color = FinTrackTheme.palette.secondaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isIncome) "Log income" else "Log expense",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = FinTrackTheme.palette.primaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Record an income or expense.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = FinTrackTheme.palette.secondaryText
            )

            Spacer(modifier = Modifier.height(18.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomChip(selected = !isIncome, onClick = { isIncome = false }, label = "Expense")
                    CustomChip(selected = isIncome, onClick = { isIncome = true }, label = "Income")
                }
                OverlayFieldRow(
                    label = "Amount",
                    value = amountText,
                    onValueChange = { amountText = it },
                    keyboardType = KeyboardType.Decimal,
                    placeholder = "0.00"
                )
                OverlayFieldRow(label = "Merchant / Title", value = merchant, onValueChange = { merchant = it }, placeholder = "Required")
                Box {
                    OverlayFieldRow(label = "Category", value = category.label, onValueChange = { }, readOnly = true)
                    Box(Modifier.matchParentSize().clickable { showCategoryMenu = true })
                    DropdownMenu(expanded = showCategoryMenu, onDismissRequest = { showCategoryMenu = false }) {
                        TransactionCategory.entries.filter { it != TransactionCategory.Income }.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = { category = option; showCategoryMenu = false }
                            )
                        }
                    }
                }
                Box {
                    OverlayFieldRow(label = "Payment method", value = paymentMethod.label, onValueChange = { }, readOnly = true)
                    Box(Modifier.matchParentSize().clickable { showPaymentMenu = true })
                    DropdownMenu(expanded = showPaymentMenu, onDismissRequest = { showPaymentMenu = false }) {
                        PaymentMethod.entries.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method.label) },
                                onClick = { paymentMethod = method; showPaymentMenu = false }
                            )
                        }
                    }
                }
                Box {
                    OverlayFieldRow(
                        label = "Date",
                        value = formatTimestamp(timestamp, "MMM d, yyyy"),
                        onValueChange = { },
                        readOnly = true
                    )
                    Box(Modifier.matchParentSize().clickable { showDatePicker = true })
                }
            }
            validationError?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(it, color = FinTrackTheme.palette.accentRed, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(20.dp))

            GradientPrimaryButton(
                text = "Save transaction",
                icon = Icons.Rounded.Check,
                onClick = {
                    val parsedAmount = amountText.trim().toDoubleOrNull()
                    if (parsedAmount == null || parsedAmount <= 0.0 || merchant.isBlank()) {
                        validationError = "Enter a valid amount and merchant/title."
                        return@GradientPrimaryButton
                    }
                    validationError = null
                    onSave(
                        TransactionItem(
                            id = "new_${System.currentTimeMillis()}",
                            title = merchant.trim(),
                            merchant = merchant.trim(),
                            category = category,
                            amount = parsedAmount,
                            isIncome = isIncome,
                            paymentMethod = paymentMethod,
                            timestamp = timestamp
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            SecondaryOutlineButton(
                text = "Cancel",
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
        }
    }
    if (showDatePicker) {
        TransactionDatePicker(
            timestamp = timestamp,
            onDismiss = { showDatePicker = false },
            onSelect = { timestamp = it; showDatePicker = false }
        )
    }
}

@Composable
fun EditExpenseOverlay(
    transaction: TransactionItem,
    onSaveChanges: (TransactionItem) -> Unit,
    onCancel: () -> Unit
) {
    var noteText by remember(transaction.id) { mutableStateOf(transaction.note) }
    var amountText by remember(transaction.id) { mutableStateOf(transaction.amount.toString()) }
    var merchant by remember(transaction.id) { mutableStateOf(transaction.merchant) }
    var category by remember(transaction.id) { mutableStateOf(transaction.category) }
    var paymentMethod by remember(transaction.id) { mutableStateOf(transaction.paymentMethod) }
    var timestamp by remember(transaction.id) { mutableStateOf(transaction.timestamp) }
    var isIncome by remember(transaction.id) { mutableStateOf(transaction.isIncome) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showCategoryMenu by remember { mutableStateOf(false) }
    var showPaymentMenu by remember { mutableStateOf(false) }

    OverlayContainer {
        Column {
            Text(
                text = "LOCAL EXPENSE ENTRY",
                style = MaterialTheme.typography.labelSmall,
                color = FinTrackTheme.palette.secondaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Edit transaction",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = FinTrackTheme.palette.primaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Update the transaction details.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = FinTrackTheme.palette.secondaryText
            )

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CustomChip(selected = !isIncome, onClick = { isIncome = false }, label = "Expense")
                    CustomChip(selected = isIncome, onClick = { isIncome = true }, label = "Income")
                }
                OverlayFieldRow(
                    label = "Amount",
                    value = amountText,
                    onValueChange = { amountText = it },
                    keyboardType = KeyboardType.Decimal
                )
                OverlayFieldRow(label = "Merchant / Title", value = merchant, onValueChange = { merchant = it })
                Box {
                    OverlayFieldRow(label = "Category", value = category.label, onValueChange = { }, readOnly = true)
                    Box(Modifier.matchParentSize().clickable { showCategoryMenu = true })
                    DropdownMenu(expanded = showCategoryMenu, onDismissRequest = { showCategoryMenu = false }) {
                        TransactionCategory.entries.filter { it != TransactionCategory.Income }.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = { category = option; showCategoryMenu = false }
                            )
                        }
                    }
                }
                Box {
                    OverlayFieldRow(label = "Payment method", value = paymentMethod.label, onValueChange = { }, readOnly = true)
                    Box(Modifier.matchParentSize().clickable { showPaymentMenu = true })
                    DropdownMenu(expanded = showPaymentMenu, onDismissRequest = { showPaymentMenu = false }) {
                        PaymentMethod.entries.forEach { method ->
                            DropdownMenuItem(
                                text = { Text(method.label) },
                                onClick = { paymentMethod = method; showPaymentMenu = false }
                            )
                        }
                    }
                }
                Box {
                    OverlayFieldRow(
                        label = "Date",
                        value = formatTimestamp(timestamp, "MMM d, yyyy"),
                        onValueChange = { },
                        readOnly = true
                    )
                    Box(Modifier.matchParentSize().clickable { showDatePicker = true })
                }
                OverlayFieldRow(label = "Note", value = noteText, onValueChange = { noteText = it }, placeholder = "No note added")
            }
            validationError?.let {
                Spacer(modifier = Modifier.height(8.dp))
                Text(it, color = FinTrackTheme.palette.accentRed, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(modifier = Modifier.height(12.dp))

            val chipShape = RoundedCornerShape(50)
            Row(
                modifier = Modifier
                    .clip(chipShape)
                    .background(FinTrackTheme.palette.mutedTrack)
                    .border(1.dp, FinTrackTheme.palette.border, chipShape)
                    .clickable { noteText = "Monthly renewal" }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = null,
                    tint = FinTrackTheme.palette.accentGreen,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Add “Monthly renewal”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FinTrackTheme.palette.primaryText,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            GradientPrimaryButton(
                text = "Save changes",
                icon = Icons.Rounded.Check,
                onClick = {
                    val amount = amountText.toDoubleOrNull()
                    if (amount == null || amount <= 0.0 || merchant.isBlank()) {
                        validationError = "Enter a valid amount and merchant."
                        return@GradientPrimaryButton
                    }
                    validationError = null
                    onSaveChanges(
                        transaction.copy(
                            title = merchant.trim(),
                            merchant = merchant.trim(),
                            category = category,
                            amount = amount,
                            timestamp = timestamp,
                            isIncome = isIncome,
                            paymentMethod = paymentMethod,
                            note = noteText
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            SecondaryOutlineButton(
                text = "Cancel",
                onClick = onCancel,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
        }
    }
    if (showDatePicker) {
        TransactionDatePicker(
            timestamp = timestamp,
            onDismiss = { showDatePicker = false },
            onSelect = { timestamp = it; showDatePicker = false }
        )
    }
}

@Composable
private fun TransactionDatePicker(
    timestamp: Long,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit
) {
    val selectedLocalDate = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = selectedLocalDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Text(
                text = "Select",
                modifier = Modifier.clickable {
                    pickerState.selectedDateMillis?.let { selected ->
                        val localDate = Instant.ofEpochMilli(selected).atZone(ZoneId.of("UTC")).toLocalDate()
                        onSelect(localDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli())
                    }
                }.padding(16.dp),
                color = FinTrackTheme.palette.accentGreen,
                fontWeight = FontWeight.Bold
            )
        },
        dismissButton = {
            Text("Cancel", color = FinTrackTheme.palette.secondaryText, modifier = Modifier.clickable(onClick = onDismiss).padding(16.dp))
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
fun DeleteExpenseOverlay(
    transaction: TransactionItem,
    onKeep: () -> Unit,
    onConfirmDelete: () -> Unit
) {
    OverlayContainer {
        Column {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(FinTrackTheme.palette.accentRedTint),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = null,
                    tint = FinTrackTheme.palette.accentRed,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Delete transaction?",
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                color = FinTrackTheme.palette.primaryText,
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${transaction.title} (${transaction.formattedSignedAmount}) will be removed from this device. This can't be undone.",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                color = FinTrackTheme.palette.secondaryText
            )

            Spacer(modifier = Modifier.height(22.dp))

            SecondaryOutlineButton(
                text = "Keep transaction",
                onClick = onKeep,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )

            Spacer(modifier = Modifier.height(10.dp))

            DestructiveOutlineButton(
                text = "Delete transaction",
                icon = Icons.Outlined.Delete,
                onClick = onConfirmDelete,
                modifier = Modifier.fillMaxWidth(),
                height = 48.dp
            )
        }
    }
}
