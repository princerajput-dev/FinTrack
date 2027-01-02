package com.example.fintrack.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.ArrowDropUp
import androidx.compose.material.icons.rounded.EventRepeat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.data.local.entity.RecurringEntity
import com.example.fintrack.domain.ReminderLeadTime
import com.example.fintrack.domain.SubscriptionCalculations
import com.example.fintrack.ui.components.NotificationPermissionBanner
import com.example.fintrack.ui.model.PaymentMethod
import com.example.fintrack.ui.model.SupportedCurrency
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.model.TransactionItem
import com.example.fintrack.ui.model.formatCurrencyAmount
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val CashFlowAmber = Color(0xFFD9931E)
private val CashFlowEmerald = Color(0xFF10B981)
private val DonutPalette = listOf(
    Color(0xFFE59E1A), // Amber
    Color(0xFFEF5A45), // Coral
    Color(0xFF1CC4C4), // Teal
    Color(0xFF12B06B), // Emerald
    Color(0xFFB5B2AA)  // Neutral "Everything else"
)

private enum class DashboardTimeframe(val label: String) {
    Week("Week"),
    Month("Month"),
    Year("Year")
}

private data class CashFlowPoint(
    val label: String,
    val cumulativeValue: Double
)

private data class CategorySlice(
    val label: String,
    val amount: Double,
    val percentage: Int,
    val color: Color
)

private data class DashboardSnapshot(
    val eyebrowLabel: String,
    val shortPeriodLabel: String,
    val prevPeriodLabel: String,
    val totalIncome: Double,
    val totalExpenses: Double,
    val netCashFlow: Double,
    val deltaPercent: Int?,
    val hasData: Boolean,
    val points: List<CashFlowPoint>,
    val peakPointIndex: Int,
    val slices: List<CategorySlice>
)

@Composable
fun HomeScreen(
    activeSubscriptions: List<RecurringEntity>,
    pausedOrCancelledCount: Int = 0,
    expectedMonthlySpendByCurrency: Map<String, Double> = emptyMap(),
    expectedDueNext7DaysByCurrency: Map<String, Double> = emptyMap(),
    recentTransactions: List<TransactionItem> = emptyList(),
    allTransactions: List<TransactionItem> = recentTransactions,
    selectedPeriodLabel: String = "This month",
    expensesText: String = "$0.00",
    monthlyBudget: Double = 0.0,
    budgetProgress: Float = 0f,
    isOverBudget: Boolean = false,
    currencyCode: String = "USD",
    notificationsEnabled: Boolean = true,
    onRequestNotificationPermission: () -> Unit = {},
    onOpenCurrencySelection: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onAddSubscription: () -> Unit = {},
    onLogExpense: () -> Unit = {},
    onSubscriptionClick: (RecurringEntity) -> Unit = {},
    onNavigateToSubscriptions: () -> Unit = {},
    onNavigateToActivity: () -> Unit = {},
    onNavigateToAnalytics: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues()
) {
    val palette = FinTrackTheme.palette
    val sourceTransactions = if (allTransactions.isNotEmpty()) allTransactions else recentTransactions
    var selectedTimeframe by remember { mutableStateOf(DashboardTimeframe.Month) }

    val snapshot = remember(sourceTransactions, selectedTimeframe) {
        computeDashboardSnapshot(sourceTransactions, selectedTimeframe)
    }

    var inspectedIndex by remember(selectedTimeframe, snapshot.points.size) {
        mutableStateOf<Int?>(null)
    }
    val activePointIndex = (inspectedIndex ?: snapshot.peakPointIndex)
        .coerceIn(0, (snapshot.points.size - 1).coerceAtLeast(0))

    val dueWithin7DaysCount = remember(activeSubscriptions) {
        val today = LocalDate.now()
        activeSubscriptions.count { sub ->
            val due = SubscriptionCalculations.dueDateOf(sub)
            !due.isBefore(today) && !due.isAfter(today.plusDays(7))
        }
    }
    val hasActiveReminder = activeSubscriptions.any {
        ReminderLeadTime.fromDays(it.reminderLeadDays) != ReminderLeadTime.OFF
    }
    val showBellBadge = (!notificationsEnabled && hasActiveReminder) || dueWithin7DaysCount > 0

    val statusText = when {
        activeSubscriptions.isNotEmpty() -> {
            val count = activeSubscriptions.size
            val noun = if (count == 1) "active sub" else "active subs"
            "$count $noun · Stored on device"
        }
        else -> "Stored offline on device · Local"
    }

    // Reset inspection index if user switches timeframe or data shrinks
    LaunchedEffect(selectedTimeframe) {
        inspectedIndex = null
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.background)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 18.dp,
                end = 18.dp,
                top = 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 96.dp
            ),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header: Brand + truthful offline status + Bell & Settings circular buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "FinTrack",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.6).sp
                    ),
                    color = palette.primaryText,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(CashFlowEmerald)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = if (palette.isDark) palette.secondaryText else Color(0xFF5A626D),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeaderCircleButton(
                    icon = Icons.Outlined.Notifications,
                    contentDescription = if (dueWithin7DaysCount > 0) {
                        "$dueWithin7DaysCount upcoming renewals"
                    } else {
                        "Notifications and renewals"
                    },
                    showBadgeDot = showBellBadge,
                    onClick = {
                        if (!notificationsEnabled && hasActiveReminder) {
                            onRequestNotificationPermission()
                        } else {
                            onNavigateToSubscriptions()
                        }
                    }
                )
                HeaderCircleButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = "Open settings",
                    showBadgeDot = false,
                    onClick = onOpenSettings
                )
            }
        }

        if (!notificationsEnabled && hasActiveReminder) {
            NotificationPermissionBanner(
                onEnableClick = onRequestNotificationPermission
            )
        }

        // Hero Net Cash Flow block (editorial, open on background like inspiration)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "NET CASH FLOW · ${snapshot.eyebrowLabel}",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp
                ),
                color = if (palette.isDark) palette.secondaryText else Color(0xFF5A626D)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val formattedNet = formatSignedHeroAmount(snapshot.netCashFlow, currencyCode)
                Text(
                    text = formattedNet,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-1.1).sp
                    ).withTabularNumerals(),
                    color = palette.primaryText,
                    maxLines = 1
                )
                snapshot.deltaPercent?.let { delta ->
                    DeltaPill(
                        deltaPercent = delta,
                        prevPeriodLabel = snapshot.prevPeriodLabel
                    )
                }
            }
        }

        // Interactive Amber Area Chart with floating callout pill
        CashFlowAreaChart(
            points = snapshot.points,
            activeIndex = activePointIndex,
            currencyCode = currencyCode,
            hasData = snapshot.hasData,
            onInspectIndex = { idx -> inspectedIndex = idx },
            modifier = Modifier
                .fillMaxWidth()
                .height(178.dp)
        )

        // Segmented Timeframe Pill Switcher (Week | Month | Year)
        TimeframeSegmentedControl(
            selected = selectedTimeframe,
            onSelect = { selectedTimeframe = it }
        )

        // Side-by-side IN / OUT Stat Cards
        val inRatio = if (snapshot.totalIncome + snapshot.totalExpenses > 0.0) {
            (snapshot.totalIncome / (snapshot.totalIncome + snapshot.totalExpenses)).toFloat()
        } else {
            0f
        }
        val outRatio = when {
            snapshot.totalIncome > 0.0 -> (snapshot.totalExpenses / snapshot.totalIncome).toFloat().coerceIn(0f, 1f)
            snapshot.totalExpenses > 0.0 -> 1f
            else -> 0f
        }
        val outBarColor = if (snapshot.totalExpenses > snapshot.totalIncome && snapshot.totalIncome > 0.0) {
            palette.accentRed
        } else {
            CashFlowAmber
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CashFlowStatCard(
                label = "IN · ${snapshot.shortPeriodLabel}",
                amount = formatCompactCurrency(snapshot.totalIncome, currencyCode),
                progress = inRatio,
                barColor = CashFlowEmerald,
                onClick = onNavigateToActivity,
                modifier = Modifier.weight(1f)
            )
            CashFlowStatCard(
                label = "OUT · ${snapshot.shortPeriodLabel}",
                amount = formatCompactCurrency(snapshot.totalExpenses, currencyCode),
                progress = outRatio,
                barColor = outBarColor,
                onClick = onNavigateToActivity,
                modifier = Modifier.weight(1f)
            )
        }

        // Category Breakdown Donut Card (matching inspiration)
        CategoryDonutCard(
            slices = snapshot.slices,
            totalSpentText = formatCompactCurrency(snapshot.totalExpenses, currencyCode),
            hasExpenses = snapshot.totalExpenses > 0.0,
            onClick = onNavigateToAnalytics
        )

        // Subtle, non-duplicate Quick Actions strip
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onLogExpense),
                shape = CircleShape,
                color = palette.primaryText,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = palette.onPrimaryCta,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Log transaction",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = palette.onPrimaryCta,
                        maxLines = 1
                    )
                }
            }
            Surface(
                modifier = Modifier
                    .height(46.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onNavigateToSubscriptions),
                shape = CircleShape,
                color = palette.surface,
                border = BorderStroke(0.75.dp, palette.border),
                tonalElevation = 0.dp,
                shadowElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EventRepeat,
                        contentDescription = null,
                        tint = palette.primaryText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (activeSubscriptions.isNotEmpty()) {
                            "${activeSubscriptions.size} renewals"
                        } else {
                            "Renewals"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        color = palette.primaryText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun HeaderCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    showBadgeDot: Boolean,
    onClick: () -> Unit
) {
    val palette = FinTrackTheme.palette
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(palette.surface)
            .border(0.75.dp, palette.border, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.primaryText,
            modifier = Modifier.size(20.dp)
        )
        if (showBadgeDot) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 9.dp)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFEA580C))
                    .border(1.5.dp, palette.surface, CircleShape)
            )
        }
    }
}

@Composable
private fun DeltaPill(
    deltaPercent: Int,
    prevPeriodLabel: String
) {
    val palette = FinTrackTheme.palette
    val isPositive = deltaPercent >= 0
    val bgColor = if (isPositive) palette.accentGreenTint else palette.accentRedTint
    val fgColor = if (isPositive) {
        if (palette.isDark) CashFlowEmerald else Color(0xFF047857)
    } else {
        if (palette.isDark) palette.accentRed else Color(0xFFB91C1C)
    }
    val sign = if (isPositive) "+" else ""

    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(bgColor)
            .padding(horizontal = 9.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = if (isPositive) Icons.Rounded.ArrowDropUp else Icons.Rounded.ArrowDropDown,
            contentDescription = null,
            tint = fgColor,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = "$sign$deltaPercent% vs $prevPeriodLabel",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.sp
            ).withTabularNumerals(),
            color = fgColor,
            maxLines = 1
        )
    }
}

@Composable
private fun CashFlowAreaChart(
    points: List<CashFlowPoint>,
    activeIndex: Int,
    currencyCode: String,
    hasData: Boolean,
    onInspectIndex: (Int?) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val density = LocalDensity.current

    if (!hasData || points.size < 2) {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(18.dp))
                .background(palette.surface.copy(alpha = 0.55f))
                .border(0.75.dp, palette.border, RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "No transactions yet",
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                    color = palette.primaryText
                )
                Text(
                    text = "Log income or expenses to see your cash flow curve.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    color = palette.secondaryText
                )
            }
        }
        return
    }

    val safeIndex = activeIndex.coerceIn(0, points.lastIndex)
    val highlighted = points[safeIndex]
    val calloutText = "${highlighted.label} · ${formatCompactCurrency(highlighted.cumulativeValue, currencyCode)}"

    BoxWithConstraints(modifier = modifier) {
        val widthPx = with(density) { maxWidth.toPx() }
        val chartTopPadPx = with(density) { 40.dp.toPx() }
        val chartBottomPadPx = with(density) { 10.dp.toPx() }
        val xFraction = if (points.size > 1) safeIndex.toFloat() / (points.size - 1) else 0.5f
        val calloutWidthPx = with(density) { 126.dp.toPx() }
        val desiredX = (widthPx * xFraction) - (calloutWidthPx / 2f)
        val clampedX = desiredX.coerceIn(0f, (widthPx - calloutWidthPx).coerceAtLeast(0f))

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val idx = (fraction * (points.size - 1)).roundToInt()
                        onInspectIndex(idx)
                    }
                }
                .pointerInput(points) {
                    detectHorizontalDragGestures { change, _ ->
                        val fraction = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val idx = (fraction * (points.size - 1)).roundToInt()
                        onInspectIndex(idx)
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val usableH = (h - chartTopPadPx - chartBottomPadPx).coerceAtLeast(10f)
            val minVal = points.minOf { it.cumulativeValue }
            val maxVal = points.maxOf { it.cumulativeValue }
            val rawSpan = (maxVal - minVal)
            val paddedSpan = if (rawSpan < 1.0) 100.0 else rawSpan * 1.18
            val baselineMin = if (rawSpan < 1.0) minVal - 50.0 else minVal - (rawSpan * 0.12)

            val coords = points.mapIndexed { idx, pt ->
                val x = if (points.size > 1) (idx.toFloat() / (points.size - 1)) * w else w / 2f
                val normalized = ((pt.cumulativeValue - baselineMin) / paddedSpan).toFloat().coerceIn(0f, 1f)
                val y = chartTopPadPx + usableH * (1f - normalized)
                Offset(x, y)
            }

            // Build line path
            val linePath = Path().apply {
                moveTo(coords.first().x, coords.first().y)
                for (i in 1 until coords.size) {
                    lineTo(coords[i].x, coords[i].y)
                }
            }

            // Build area fill path
            val fillPath = Path().apply {
                addPath(linePath)
                lineTo(coords.last().x, h)
                lineTo(coords.first().x, h)
                close()
            }

            drawPath(
                path = fillPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        CashFlowAmber.copy(alpha = if (palette.isDark) 0.28f else 0.24f),
                        CashFlowAmber.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    startY = chartTopPadPx,
                    endY = h
                )
            )

            // Subtle vertical guide at active point
            val activeCoord = coords[safeIndex]
            drawLine(
                color = palette.border,
                start = Offset(activeCoord.x, chartTopPadPx - 8f),
                end = Offset(activeCoord.x, h),
                strokeWidth = 1.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
            )

            // Crisp amber stroke
            drawPath(
                path = linePath,
                color = CashFlowAmber,
                style = Stroke(
                    width = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round
                )
            )

            // Highlight dot on inspected/peak point
            drawCircle(
                color = palette.surface,
                radius = 6.dp.toPx(),
                center = activeCoord
            )
            drawCircle(
                color = CashFlowAmber,
                radius = 4.dp.toPx(),
                center = activeCoord
            )
        }

        // Floating pill callout above the chart
        Surface(
            modifier = Modifier
                .offset { IntOffset(clampedX.roundToInt(), 0) },
            shape = CircleShape,
            color = palette.surface,
            border = BorderStroke(0.75.dp, palette.border),
            tonalElevation = 0.dp,
            shadowElevation = if (palette.isDark) 0.dp else 1.dp
        ) {
            Text(
                text = calloutText,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.3.sp
                ).withTabularNumerals(),
                color = palette.primaryText,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
            )
        }
    }
}

@Composable
private fun TimeframeSegmentedControl(
    selected: DashboardTimeframe,
    onSelect: (DashboardTimeframe) -> Unit
) {
    val palette = FinTrackTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = CircleShape,
        color = palette.surface,
        border = BorderStroke(0.75.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DashboardTimeframe.entries.forEach { timeframe ->
                val isSelected = selected == timeframe
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) palette.primaryText else Color.Transparent,
                    animationSpec = tween(durationMillis = 160),
                    label = "timeframeBg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) palette.onPrimaryCta else {
                        if (palette.isDark) palette.secondaryText else Color(0xFF5A626D)
                    },
                    animationSpec = tween(durationMillis = 160),
                    label = "timeframeText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable(role = Role.Tab, onClick = { onSelect(timeframe) })
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = timeframe.label,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 13.5.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                        ),
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun CashFlowStatCard(
    label: String,
    amount: String,
    progress: Float,
    barColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(20.dp)
    Surface(
        modifier = modifier
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = palette.surface,
        border = BorderStroke(0.75.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp
                ),
                color = if (palette.isDark) palette.secondaryText else Color(0xFF5A626D),
                maxLines = 1
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 23.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp
                ).withTabularNumerals(),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(palette.mutedTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
private fun CategoryDonutCard(
    slices: List<CategorySlice>,
    totalSpentText: String,
    hasExpenses: Boolean,
    onClick: () -> Unit
) {
    val palette = FinTrackTheme.palette
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = shape,
        color = palette.surface,
        border = BorderStroke(0.75.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 16.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    val topLeft = Offset(inset, inset)

                    if (!hasExpenses || slices.isEmpty()) {
                        drawArc(
                            color = palette.mutedTrack,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokePx)
                        )
                    } else {
                        val totalAmount = slices.sumOf { it.amount }.coerceAtLeast(0.01)
                        var startAngle = -90f
                        slices.forEach { slice ->
                            val sweep = ((slice.amount / totalAmount) * 360.0).toFloat()
                            drawArc(
                                color = slice.color,
                                startAngle = startAngle,
                                sweepAngle = sweep.coerceAtLeast(1f),
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Butt)
                            )
                            startAngle += sweep
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "SPENT",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.6.sp
                        ),
                        color = if (palette.isDark) palette.secondaryText else Color(0xFF5A626D)
                    )
                    Text(
                        text = totalSpentText,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ).withTabularNumerals(),
                        color = palette.primaryText,
                        maxLines = 1
                    )
                }
            }

            if (!hasExpenses || slices.isEmpty()) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "No spending yet",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                        color = palette.primaryText
                    )
                    Text(
                        text = "Your top expense categories will appear here.",
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                        color = palette.secondaryText
                    )
                }
            } else {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    slices.forEach { slice ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(RoundedCornerShape(2.5.dp))
                                        .background(slice.color)
                                )
                                Text(
                                    text = slice.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = palette.primaryText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${slice.percentage}%",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium
                                ).withTabularNumerals(),
                                color = if (palette.isDark) palette.secondaryText else Color(0xFF5A626D)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun computeDashboardSnapshot(
    allTransactions: List<TransactionItem>,
    timeframe: DashboardTimeframe
): DashboardSnapshot {
    val zoneId = ZoneId.systemDefault()
    val today = LocalDate.now(zoneId)
    val locale = Locale.getDefault()

    fun dateOf(item: TransactionItem): LocalDate =
        Instant.ofEpochMilli(item.timestamp).atZone(zoneId).toLocalDate()

    val currentRange: ClosedRange<LocalDate>
    val previousRange: ClosedRange<LocalDate>
    val eyebrowLabel: String
    val shortPeriodLabel: String
    val prevPeriodLabel: String
    val points: List<CashFlowPoint>

    when (timeframe) {
        DashboardTimeframe.Week -> {
            val start = today.minusDays(6)
            currentRange = start..today
            previousRange = start.minusDays(7)..start.minusDays(1)
            eyebrowLabel = "THIS WEEK"
            shortPeriodLabel = "7D"
            prevPeriodLabel = "prev 7d"
            val txByDay = allTransactions
                .filter { dateOf(it) in currentRange }
                .groupBy { dateOf(it) }
            val labelFmt = DateTimeFormatter.ofPattern("MMM d", locale)
            var running = 0.0
            points = (0..6).map { offset ->
                val day = start.plusDays(offset.toLong())
                val delta = txByDay[day].orEmpty().sumOf { if (it.isIncome) it.amount else -it.amount }
                running += delta
                CashFlowPoint(day.format(labelFmt).uppercase(locale), running)
            }
        }

        DashboardTimeframe.Month -> {
            val ym = YearMonth.from(today)
            val prevYm = ym.minusMonths(1)
            currentRange = ym.atDay(1)..ym.atEndOfMonth()
            previousRange = prevYm.atDay(1)..prevYm.atEndOfMonth()
            eyebrowLabel = ym.month.getDisplayName(TextStyle.FULL, locale).uppercase(locale)
            shortPeriodLabel = ym.month.getDisplayName(TextStyle.SHORT, locale).uppercase(locale)
            prevPeriodLabel = prevYm.month.getDisplayName(TextStyle.SHORT, locale)
            // On the first few days of a month, show a trailing 30-day trend curve
            // so the chart always has meaningful shape instead of a 2-point diagonal.
            val chartStart = if (today.dayOfMonth < 7) today.minusDays(29) else ym.atDay(1)
            val chartTxByDay = allTransactions
                .filter { dateOf(it) in chartStart..today }
                .groupBy { dateOf(it) }
            val labelFmt = DateTimeFormatter.ofPattern("MMM d", locale)
            var running = 0.0
            val totalDays = java.time.temporal.ChronoUnit.DAYS.between(chartStart, today).toInt()
            points = (0..totalDays).map { offset ->
                val day = chartStart.plusDays(offset.toLong())
                val delta = chartTxByDay[day].orEmpty().sumOf { if (it.isIncome) it.amount else -it.amount }
                running += delta
                CashFlowPoint(day.format(labelFmt).uppercase(locale), running)
            }
        }

        DashboardTimeframe.Year -> {
            val year = today.year
            currentRange = LocalDate.of(year, 1, 1)..LocalDate.of(year, 12, 31)
            previousRange = LocalDate.of(year - 1, 1, 1)..LocalDate.of(year - 1, 12, 31)
            eyebrowLabel = year.toString()
            shortPeriodLabel = year.toString()
            prevPeriodLabel = (year - 1).toString()
            val txByMonth = allTransactions
                .filter { dateOf(it) in currentRange }
                .groupBy { dateOf(it).monthValue }
            var running = 0.0
            val lastMonth = maxOf(today.monthValue, 2)
            points = (1..lastMonth).map { monthVal ->
                val ym = YearMonth.of(year, monthVal)
                val delta = txByMonth[monthVal].orEmpty().sumOf { if (it.isIncome) it.amount else -it.amount }
                running += delta
                CashFlowPoint(ym.month.getDisplayName(TextStyle.SHORT, locale).uppercase(locale), running)
            }
        }
    }

    val currentTx = allTransactions.filter { dateOf(it) in currentRange }
    val previousTx = allTransactions.filter { dateOf(it) in previousRange }
    val totalIncome = currentTx.filter { it.isIncome }.sumOf { it.amount }
    val totalExpenses = currentTx.filterNot { it.isIncome }.sumOf { it.amount }
    val netFlow = totalIncome - totalExpenses

    val prevNet = previousTx.sumOf { if (it.isIncome) it.amount else -it.amount }
    val deltaPercent = if (previousTx.isNotEmpty() && abs(prevNet) >= 1.0) {
        (((netFlow - prevNet) / abs(prevNet)) * 100.0).roundToInt().coerceIn(-999, 999)
    } else {
        null
    }

    val peakIndex = points.indices.maxByOrNull { points[it].cumulativeValue } ?: 0
    val slices = buildCategorySlices(currentTx.filterNot { it.isIncome }, totalExpenses)

    return DashboardSnapshot(
        eyebrowLabel = eyebrowLabel,
        shortPeriodLabel = shortPeriodLabel,
        prevPeriodLabel = prevPeriodLabel,
        totalIncome = totalIncome,
        totalExpenses = totalExpenses,
        netCashFlow = netFlow,
        deltaPercent = deltaPercent,
        hasData = currentTx.isNotEmpty(),
        points = points,
        peakPointIndex = peakIndex,
        slices = slices
    )
}

private fun buildCategorySlices(
    expenses: List<TransactionItem>,
    totalExpenses: Double
): List<CategorySlice> {
    if (expenses.isEmpty() || totalExpenses <= 0.0) return emptyList()
    val grouped = expenses
        .groupBy { it.category }
        .map { (cat, list) -> cat.shortDashboardLabel() to list.sumOf { it.amount } }
        .sortedByDescending { it.second }

    val topEntries = if (grouped.size > 4) {
        val top4 = grouped.take(4)
        val otherSum = grouped.drop(4).sumOf { it.second }
        top4 + ("Everything else" to otherSum)
    } else {
        grouped
    }

    val rawPercents = topEntries.map { ((it.second / totalExpenses) * 100.0).roundToInt() }.toMutableList()
    val diff = 100 - rawPercents.sum()
    if (rawPercents.isNotEmpty() && diff != 0) {
        rawPercents[0] = (rawPercents[0] + diff).coerceAtLeast(0)
    }

    return topEntries.mapIndexed { index, (label, amount) ->
        val color = if (label == "Everything else") {
            DonutPalette.last()
        } else {
            DonutPalette[index % (DonutPalette.size - 1)]
        }
        CategorySlice(
            label = label,
            amount = amount,
            percentage = rawPercents[index],
            color = color
        )
    }
}

private fun TransactionCategory.shortDashboardLabel(): String = when (this) {
    TransactionCategory.Food -> "Dining"
    TransactionCategory.Transportation -> "Transport"
    TransactionCategory.Bills -> "Bills"
    TransactionCategory.Digital -> "Digital"
    TransactionCategory.Personal -> "Personal"
    else -> label
}

private fun formatCompactCurrency(amount: Double, currencyCode: String): String {
    val currency = SupportedCurrency.fromCode(currencyCode)
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 0
    }
    val sign = if (amount < 0.0) "-" else ""
    return "$sign${currency.symbol}${nf.format(abs(amount).roundToInt())}"
}

private fun formatSignedHeroAmount(amount: Double, currencyCode: String): String {
    val formatted = formatCurrencyAmount(abs(amount), currencyCode)
    return if (amount < 0.0) "-$formatted" else formatted
}

private fun previewHomeTransactions(): List<TransactionItem> {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    fun millis(date: LocalDate): Long = date.atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
    val startOfMonth = today.withDayOfMonth(1)
    val prevMonth = startOfMonth.minusMonths(1)

    return listOf(
        // Previous month (distributed realistically for the trailing curve & delta pill)
        TransactionItem("pm1", "Salary", "Northlight", TransactionCategory.Income, 3200.0, isIncome = true, timestamp = millis(prevMonth.plusDays(1))),
        TransactionItem("pm2", "Rent", "Apartments", TransactionCategory.Housing, 1860.0, timestamp = millis(prevMonth.plusDays(4))),
        TransactionItem("pm3", "Dining", "Sweetgreen", TransactionCategory.Food, 620.0, timestamp = millis(prevMonth.plusDays(10))),
        TransactionItem("pm4", "Bonus", "Northlight", TransactionCategory.Income, 2700.0, isIncome = true, timestamp = millis(prevMonth.plusDays(16))),
        TransactionItem("pm5", "Shopping", "Target", TransactionCategory.Shopping, 780.0, timestamp = millis(prevMonth.plusDays(21))),
        TransactionItem("pm6", "Groceries", "Whole Foods", TransactionCategory.Food, 472.0, timestamp = millis(prevMonth.plusDays(26))),
        // Current month
        TransactionItem("m1", "Payroll", "Northlight", TransactionCategory.Income, 6240.0, isIncome = true, paymentMethod = PaymentMethod.BankTransfer, timestamp = millis(startOfMonth)),
        TransactionItem("m2", "Rent", "Home Lease", TransactionCategory.Housing, 1860.0, paymentMethod = PaymentMethod.BankTransfer, timestamp = millis(startOfMonth)),
        TransactionItem("m3", "Dining", "Sweetgreen", TransactionCategory.Food, 620.0, paymentMethod = PaymentMethod.CreditCard, timestamp = millis(today)),
        TransactionItem("m4", "Shopping", "Target", TransactionCategory.Shopping, 504.0, paymentMethod = PaymentMethod.CreditCard, timestamp = millis(today)),
        TransactionItem("m5", "Transit", "Metro", TransactionCategory.Transportation, 426.0, paymentMethod = PaymentMethod.DebitCard, timestamp = millis(today)),
        TransactionItem("m6", "Health", "Gym", TransactionCategory.Health, 268.0, paymentMethod = PaymentMethod.CreditCard, timestamp = millis(today)),
        TransactionItem("m7", "Subs", "Figma", TransactionCategory.Subscriptions, 200.0, paymentMethod = PaymentMethod.CreditCard, timestamp = millis(today))
    )
}

@Preview(name = "Home Dashboard Light", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenLightPreview() {
    FinTrackTheme(darkTheme = false) {
        HomeScreen(
            activeSubscriptions = emptyList(),
            allTransactions = previewHomeTransactions()
        )
    }
}

@Preview(name = "Home Dashboard Dark", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun HomeScreenDarkPreview() {
    FinTrackTheme(darkTheme = true) {
        HomeScreen(
            activeSubscriptions = emptyList(),
            allTransactions = previewHomeTransactions()
        )
    }
}
