package com.example.fintrack.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.ui.components.CategoryIconTile
import com.example.fintrack.ui.components.CurrencyPill
import com.example.fintrack.ui.components.DateRangePill
import com.example.fintrack.ui.components.FinTrackCard
import com.example.fintrack.ui.components.FinTrackTopHeader
import com.example.fintrack.ui.components.IncomeExpensesRow
import com.example.fintrack.ui.model.BudgetCategoryItem
import com.example.fintrack.ui.model.SupportedCurrency
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun AnalyticsScreen(
    selectedPeriodLabel: String,
    onOpenDateRange: () -> Unit,
    contentPadding: PaddingValues = PaddingValues(),
    incomeText: String = "$0",
    expensesText: String = "$0",
    spentText: String = "$0",
    budgetText: String = "$0",
    remainingText: String = "$0",
    overBudgetAmountText: String = "$0",
    dailyAverageText: String = "$0",
    savingsRateText: String = "0%",
    topCategoryText: String = "None",
    budgetProgress: Float = 0f,
    isOverBudget: Boolean = false,
    isNearBudgetLimit: Boolean = false,
    isBudgetSet: Boolean = false,
    categoryBreakdown: List<BudgetCategoryItem> = emptyList(),
    trendPoints: List<Float> = emptyList(),
    trendLabels: List<String> = emptyList(),
    trendPeriodLabel: String = selectedPeriodLabel,
    onSaveMonthlyBudget: (Double) -> Unit = {},
    onSaveCategoryBudget: (String, Double) -> Unit = { _, _ -> },
    currencyCode: String = "USD",
    onOpenCurrencySelection: () -> Unit = {},
    onOpenSettings: () -> Unit = {}
) {
    var monthlyBudgetText by remember(budgetText) {
        val digitsOnly = budgetText.replace(Regex("[^0-9.]"), "")
        mutableStateOf(if ((digitsOnly.toDoubleOrNull() ?: 0.0) > 0) digitsOnly else "")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = contentPadding.calculateBottomPadding() + 96.dp)
    ) {
        FinTrackTopHeader(title = "Financial Overview") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                CurrencyPill(currencyCode = currencyCode, onClick = onOpenCurrencySelection)
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenSettings),
                    shape = RoundedCornerShape(12.dp),
                    color = FinTrackTheme.palette.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, FinTrackTheme.palette.border),
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            tint = FinTrackTheme.palette.primaryText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Budget Ring Card with Over Budget / Warning Badge
        FinTrackCard(
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            if (isOverBudget || isNearBudgetLimit) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isOverBudget) FinTrackTheme.palette.accentRedTint else Color(0x26F59E0B))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = if (isOverBudget) "Warning: Over monthly budget limit by $overBudgetAmountText!" else "Notice: Approaching monthly budget limit (80%+)",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                        color = if (isOverBudget) FinTrackTheme.palette.accentRed else Color(0xFFD97706)
                    )
                }
            }

            val spentFontSize = when {
                spentText.length > 13 -> 12.sp
                spentText.length > 10 -> 14.sp
                spentText.length > 8 -> 17.sp
                else -> 22.sp
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(145.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BudgetDonutRing(progress = budgetProgress, isOverBudget = isOverBudget, isBudgetSet = isBudgetSet, modifier = Modifier.fillMaxSize())
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(horizontal = 14.dp)
                    ) {
                        Text(
                            text = "Budgeted spending",
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.sp),
                            color = FinTrackTheme.palette.secondaryText,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = spentText,
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontSize = spentFontSize,
                                fontWeight = FontWeight.Bold
                            ).withTabularNumerals(),
                            color = FinTrackTheme.palette.primaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.width(16.dp))

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(110.dp)
                        .background(FinTrackTheme.palette.border)
                )

                Spacer(modifier = Modifier.width(18.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    DateRangePill(
                        label = selectedPeriodLabel,
                        onClick = onOpenDateRange
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = if (!isBudgetSet) "--" else "${(budgetProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold
                        ).withTabularNumerals(),
                        color = if (isOverBudget) FinTrackTheme.palette.accentRed else FinTrackTheme.palette.primaryText,
                        maxLines = 1
                    )
                    Text(
                        text = if (!isBudgetSet) "No budget set" else "of monthly budget ($budgetText)",
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                        color = FinTrackTheme.palette.secondaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = when {
                            !isBudgetSet -> "Set monthly limit below"
                            isOverBudget -> "$overBudgetAmountText over limit"
                            else -> "$remainingText remaining"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.5.sp).withTabularNumerals(),
                        color = if (isOverBudget) FinTrackTheme.palette.accentRed
                               else if (!isBudgetSet) FinTrackTheme.palette.secondaryText
                               else FinTrackTheme.palette.accentGreen,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        IncomeExpensesRow(
            incomeText = incomeText,
            expensesText = expensesText
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Financial Insights Summary Card
        FinTrackCard(
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = "Period insights",
                style = MaterialTheme.typography.titleMedium,
                color = FinTrackTheme.palette.primaryText
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Daily avg spend", style = MaterialTheme.typography.bodySmall, color = FinTrackTheme.palette.secondaryText)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(dailyAverageText, style = MaterialTheme.typography.titleMedium.withTabularNumerals(), color = FinTrackTheme.palette.primaryText)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Savings rate", style = MaterialTheme.typography.bodySmall, color = FinTrackTheme.palette.secondaryText)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(savingsRateText, style = MaterialTheme.typography.titleMedium.withTabularNumerals(), color = FinTrackTheme.palette.accentGreen)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Top category", style = MaterialTheme.typography.bodySmall, color = FinTrackTheme.palette.secondaryText)
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(topCategoryText, style = MaterialTheme.typography.titleMedium, color = FinTrackTheme.palette.primaryText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Text(
            text = "Budget categories",
            style = MaterialTheme.typography.titleLarge,
            color = FinTrackTheme.palette.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(modifier = Modifier.height(12.dp))

        FinTrackCard(
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                categoryBreakdown.forEach { category ->
                    BudgetCategoryRow(
                        item = category,
                        onSaveTarget = { amount -> onSaveCategoryBudget(category.category.name, amount) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        FinTrackCard(cornerRadius = 20.dp, contentPadding = PaddingValues(18.dp)) {
            Text("Monthly budget limit", style = MaterialTheme.typography.titleMedium, color = FinTrackTheme.palette.primaryText)
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(FinTrackTheme.palette.mutedTrack)
                    .border(1.dp, FinTrackTheme.palette.border, RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                BasicTextField(
                    value = monthlyBudgetText,
                    onValueChange = { monthlyBudgetText = it.filter { char -> char.isDigit() || char == '.' } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f),
                    singleLine = true,
                    textStyle = TextStyle(color = FinTrackTheme.palette.primaryText, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    decorationBox = { inner ->
                        Box {
                            if (monthlyBudgetText.isEmpty()) Text("Enter amount (e.g. 500)", color = FinTrackTheme.palette.secondaryText, fontSize = 15.sp)
                            inner()
                        }
                    }
                )
                Text(
                    text = "Save",
                    modifier = Modifier.clickable {
                        val amount = monthlyBudgetText.toDoubleOrNull() ?: 0.0
                        onSaveMonthlyBudget(amount.coerceAtLeast(0.0))
                    },
                    color = FinTrackTheme.palette.accentGreen,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Spending trend card
        FinTrackCard(
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Spending trend",
                    style = MaterialTheme.typography.titleMedium,
                    color = FinTrackTheme.palette.primaryText,
                    maxLines = 1
                )
                Text(
                    text = trendPeriodLabel.uppercase(),
                    style = MaterialTheme.typography.labelSmall.withTabularNumerals(),
                    color = FinTrackTheme.palette.secondaryText,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SpendingTrendChart(
                points = trendPoints,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                trendLabels.forEach { day ->
                    Text(
                        text = day,
                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 11.5.sp),
                        color = FinTrackTheme.palette.secondaryText
                    )
                }
            }
        }
    }
}

@Composable
private fun BudgetDonutRing(
    progress: Float,
    isOverBudget: Boolean = false,
    isBudgetSet: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    Canvas(modifier = modifier) {
        val strokeWidth = 11.dp.toPx()
        val dotOuterRadius = 10.dp.toPx()
        val maxElementMargin = maxOf(strokeWidth / 2f, dotOuterRadius) + 2.dp.toPx()
        val sweep = if (!isBudgetSet) 0f else progress.coerceIn(0f, 1f) * 360f
        val startAngle = -90f

        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = (size.minDimension / 2f) - maxElementMargin

        drawCircle(
            color = palette.mutedTrack,
            radius = radius,
            center = center,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        if (isBudgetSet && sweep > 0f) {
            val arcRect = Rect(
                left = center.x - radius,
                top = center.y - radius,
                right = center.x + radius,
                bottom = center.y + radius
            )

            val ringColor = if (isOverBudget) palette.accentRed else palette.accentGreen

            drawArc(
                color = ringColor,
                startAngle = startAngle,
                sweepAngle = sweep,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                topLeft = arcRect.topLeft,
                size = arcRect.size
            )

            if (sweep in 5f..355f) {
                val endAngleRad = Math.toRadians((startAngle + sweep).toDouble())
                val cx = center.x + (radius * cos(endAngleRad)).toFloat()
                val cy = center.y + (radius * sin(endAngleRad)).toFloat()

                drawCircle(
                    color = ringColor.copy(alpha = 0.35f),
                    radius = 10.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = ringColor,
                    radius = 6.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = palette.surface,
                    radius = 3.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }
    }
}

@Composable
private fun BudgetCategoryRow(
    item: BudgetCategoryItem,
    onSaveTarget: (Double) -> Unit
) {
    val isOver = item.targetAmount > 0 && item.spentAmount > item.targetAmount
    var targetText by remember(item.category, item.targetText) {
        val digitsOnly = item.targetText.replace(Regex("[^0-9.]"), "")
        mutableStateOf(if ((digitsOnly.toDoubleOrNull() ?: 0.0) > 0) digitsOnly else "")
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryIconTile(category = item.category, size = 38.dp)
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
            color = FinTrackTheme.palette.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(0.32f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .weight(0.43f)
                .height(8.dp)
                .clip(CircleShape)
                .background(FinTrackTheme.palette.mutedTrack)
                .border(0.75.dp, FinTrackTheme.palette.border, CircleShape)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(item.progress.coerceIn(0f, 1f))
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(if (isOver) FinTrackTheme.palette.accentRed else FinTrackTheme.palette.accentGreen)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = item.amountText,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            ).withTabularNumerals(),
            color = if (isOver) FinTrackTheme.palette.accentRed else FinTrackTheme.palette.primaryText,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.25f)
        )
    }
    Row(
        modifier = Modifier.fillMaxWidth().padding(start = 50.dp, top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("Target", style = MaterialTheme.typography.bodySmall, color = FinTrackTheme.palette.secondaryText)
        BasicTextField(
            value = targetText,
            onValueChange = { targetText = it.filter { char -> char.isDigit() || char == '.' } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(8.dp))
                .background(FinTrackTheme.palette.mutedTrack)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            singleLine = true,
            textStyle = TextStyle(color = FinTrackTheme.palette.primaryText, fontSize = 13.sp),
            decorationBox = { inner ->
                Box {
                    if (targetText.isEmpty()) Text("No limit", color = FinTrackTheme.palette.secondaryText, fontSize = 13.sp)
                    inner()
                }
            }
        )
        Text(
            "Save",
            modifier = Modifier.clickable {
                val amount = targetText.toDoubleOrNull() ?: 0.0
                onSaveTarget(amount.coerceAtLeast(0.0))
            },
            color = FinTrackTheme.palette.accentGreen,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SpendingTrendChart(
    points: List<Float>,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas

        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 8f), 0f)
        for (i in 1..3) {
            val y = size.height * (i / 4f)
            drawLine(
                color = palette.border,
                start = Offset(0f, y),
                end = Offset(size.width, y),
                strokeWidth = 1.dp.toPx(),
                pathEffect = dashEffect
            )
        }

        val stepX = size.width / (points.size - 1)
        val coords = points.mapIndexed { idx, value ->
            val x = idx * stepX
            val y = size.height * (1f - value.coerceIn(0.05f, 0.95f))
            Offset(x, y)
        }

        val linePath = Path().apply {
            moveTo(coords.first().x, coords.first().y)
            for (i in 0 until coords.lastIndex) {
                val p0 = coords[i]
                val p1 = coords[i + 1]
                val midX = (p0.x + p1.x) / 2f
                cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
            }
        }

        val fillPath = Path().apply {
            addPath(linePath)
            lineTo(coords.last().x, size.height)
            lineTo(coords.first().x, size.height)
            close()
        }

        drawPath(
            path = fillPath,
            color = palette.accentGreenTint
        )

        drawPath(
            path = linePath,
            color = palette.accentGreen,
            style = Stroke(
                width = 2.5.dp.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        val last = coords.last()
        drawCircle(
            color = palette.accentGreen,
            radius = 5.dp.toPx(),
            center = last
        )
        drawCircle(
            color = palette.surface,
            radius = 2.5.dp.toPx(),
            center = last
        )
    }
}
