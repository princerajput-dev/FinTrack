package com.example.fintrack.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SouthEast
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.R
import com.example.fintrack.data.preferences.AppThemeMode
import com.example.fintrack.ui.components.GradientPrimaryButton
import com.example.fintrack.ui.components.MerchantIconTile
import com.example.fintrack.ui.model.SupportedCurrency
import com.example.fintrack.ui.model.TransactionCategory
import com.example.fintrack.ui.theme.FinTrackBackground
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals
import kotlinx.coroutines.launch

private const val TOTAL_ONBOARDING_PAGES = 5

private enum class OnboardingGoal(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accent: Color
) {
    CashFlow(
        title = "Monitor cash flow",
        subtitle = "See income, expenses, and net balance over time",
        icon = Icons.AutoMirrored.Outlined.TrendingUp,
        accent = Color(0xFF3B5BDB)
    ),
    Subscriptions(
        title = "Track subscriptions",
        subtitle = "Never miss a renewal, bill, or free trial charge",
        icon = Icons.Outlined.EventRepeat,
        accent = Color(0xFF0F766E)
    ),
    Spending(
        title = "Control daily spending",
        subtitle = "Categorize every merchant and stay on budget",
        icon = Icons.Outlined.AccountBalanceWallet,
        accent = Color(0xFFD97706)
    ),
    Everything(
        title = "All of the above",
        subtitle = "The complete private finance toolkit on device",
        icon = Icons.Rounded.AutoAwesome,
        accent = Color(0xFF7C3AED)
    )
}

private val onboardingCurrencies = listOf(
    SupportedCurrency.USD,
    SupportedCurrency.INR,
    SupportedCurrency.EUR,
    SupportedCurrency.GBP,
    SupportedCurrency.JPY,
    SupportedCurrency.CAD,
    SupportedCurrency.AUD,
    SupportedCurrency.SGD,
    SupportedCurrency.AED,
    SupportedCurrency.BRL
)

private data class ReminderChoice(
    val hour: Int,
    val label: String
)

private val reminderChoices = listOf(
    ReminderChoice(8, "8:00 AM"),
    ReminderChoice(9, "9:00 AM"),
    ReminderChoice(18, "6:00 PM"),
    ReminderChoice(20, "8:00 PM")
)

@Composable
fun SplashFlowScreen(
    onFinished: () -> Unit,
    initialCurrencyCode: String = "USD",
    initialThemeMode: AppThemeMode = AppThemeMode.SYSTEM,
    onSelectCurrency: (String) -> Unit = {},
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSaveMonthlyBudget: (Double) -> Unit = {},
    onSelectReminderHour: (Int) -> Unit = {}
) {
    val palette = FinTrackTheme.palette
    val pagerState = rememberPagerState(pageCount = { TOTAL_ONBOARDING_PAGES })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == TOTAL_ONBOARDING_PAGES - 1
    val isFirstPage = pagerState.currentPage == 0

    // Interactive questionnaire state
    var selectedGoal by remember { mutableStateOf(OnboardingGoal.Everything) }
    var selectedCurrency by remember(initialCurrencyCode) { mutableStateOf(initialCurrencyCode.uppercase()) }
    var selectedBudgetPreset by remember { mutableStateOf<Double?>(null) }
    var selectedTheme by remember(initialThemeMode) { mutableStateOf(initialThemeMode) }
    var selectedReminderHour by remember { mutableIntStateOf(9) }

    val finishOnboarding: () -> Unit = {
        onSelectCurrency(selectedCurrency)
        onSelectThemeMode(selectedTheme)
        onSelectReminderHour(selectedReminderHour)
        selectedBudgetPreset?.let { onSaveMonthlyBudget(it) }
        onFinished()
    }

    FinTrackBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp)
        ) {
            // Top bar: brand mark / back + step progress + Skip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!isFirstPage) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(palette.surface)
                                .border(0.75.dp, palette.border, CircleShape)
                                .clickable(role = Role.Button) {
                                    scope.launch {
                                        pagerState.animateScrollToPage(pagerState.currentPage - 1)
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back",
                                tint = palette.primaryText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else {
                        Surface(
                            modifier = Modifier.size(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = palette.surface,
                            border = BorderStroke(1.dp, palette.border),
                            tonalElevation = 0.dp,
                            shadowElevation = 0.dp
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.ic_splash_logo),
                                    contentDescription = "FinTrack",
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = if (pagerState.currentPage < 2) "FinTrack" else "Step ${pagerState.currentPage - 1} of 3",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontSize = if (pagerState.currentPage < 2) 18.sp else 13.5.sp,
                            fontWeight = if (pagerState.currentPage < 2) FontWeight.Bold else FontWeight.SemiBold,
                            letterSpacing = (-0.2).sp
                        ),
                        color = if (pagerState.currentPage < 2) palette.primaryText else palette.secondaryText
                    )
                }

                if (!isLastPage) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.secondaryText,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button, onClick = finishOnboarding)
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                when (pageIndex) {
                    0 -> ShowcaseCurvePage()
                    1 -> ShowcaseSubscriptionsPage(currencyCode = selectedCurrency)
                    2 -> GoalQuestionPage(
                        selectedGoal = selectedGoal,
                        onSelectGoal = { selectedGoal = it }
                    )
                    3 -> CurrencyQuestionPage(
                        selectedCurrency = selectedCurrency,
                        onSelectCurrency = {
                            selectedCurrency = it
                            onSelectCurrency(it)
                        }
                    )
                    else -> PreferencesQuestionPage(
                        currencyCode = selectedCurrency,
                        selectedBudget = selectedBudgetPreset,
                        selectedTheme = selectedTheme,
                        selectedReminderHour = selectedReminderHour,
                        onSelectBudget = { selectedBudgetPreset = it },
                        onSelectTheme = {
                            selectedTheme = it
                            onSelectThemeMode(it)
                        },
                        onSelectReminderHour = { selectedReminderHour = it }
                    )
                }
            }

            // Bottom indicator + primary button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp, bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(TOTAL_ONBOARDING_PAGES) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 24.dp else 7.dp,
                        label = "onboardingDotWidth"
                    )
                    val color by animateColorAsState(
                        targetValue = if (selected) palette.primaryText else palette.border,
                        label = "onboardingDotColor"
                    )
                    Box(
                        modifier = Modifier
                            .height(6.dp)
                            .width(width)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }

            GradientPrimaryButton(
                text = when {
                    isLastPage -> "Start using FinTrack"
                    pagerState.currentPage == 1 -> "Personalize app"
                    else -> "Continue"
                },
                icon = if (isLastPage) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = {
                    if (isLastPage) {
                        finishOnboarding()
                    } else {
                        scope.launch {
                            pagerState.animateScrollToPage(pagerState.currentPage + 1)
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                height = 52.dp
            )
        }
    }
}

@Composable
private fun ShowcaseCurvePage() {
    val palette = FinTrackTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        TotalExpensesCurveCard()
        Spacer(modifier = Modifier.height(28.dp))
        Text(
            text = "PRIVATE EXPENSE ANALYTICS",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = palette.accentGreen
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "See your money\ntrend effortlessly",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 31.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            ),
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Explore smooth cash flow trends, switch timeframes in a tap, and export CSV backups — all stored offline on your device.",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
            color = palette.secondaryText
        )
    }
}

@Composable
private fun ShowcaseSubscriptionsPage(currencyCode: String) {
    val palette = FinTrackTheme.palette
    val currency = SupportedCurrency.fromCode(currencyCode)
    val sym = currency.symbol

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = palette.surface,
            border = BorderStroke(0.75.dp, palette.border),
            tonalElevation = 0.dp,
            shadowElevation = if (palette.isDark) 0.dp else 2.dp
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Upcoming Renewals",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.2).sp
                            ),
                            color = palette.primaryText
                        )
                        Text(
                            text = "4 active · ${sym}76.48 / mo",
                            style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp).withTabularNumerals(),
                            color = palette.secondaryText
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = palette.accentGreenTint
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(palette.accentGreen)
                            )
                            Text(
                                text = "Alerts on",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.sp
                                ),
                                color = if (palette.isDark) palette.accentGreen else Color(0xFF047857)
                            )
                        }
                    }
                }

                HorizontalDivider(thickness = 0.75.dp, color = palette.border)

                OnboardingSubscriptionRow(
                    name = "Figma",
                    category = TransactionCategory.Subscriptions,
                    dueLabel = "Tomorrow",
                    amount = "${sym}15.00",
                    isUrgent = true
                )
                OnboardingSubscriptionRow(
                    name = "Netflix",
                    category = TransactionCategory.Subscriptions,
                    dueLabel = "In 3 days",
                    amount = "${sym}15.49",
                    isUrgent = false
                )
                OnboardingSubscriptionRow(
                    name = "Spotify",
                    category = TransactionCategory.Subscriptions,
                    dueLabel = "In 9 days",
                    amount = "${sym}10.99",
                    isUrgent = false
                )
                OnboardingSubscriptionRow(
                    name = "Muni Transit",
                    category = TransactionCategory.Transportation,
                    dueLabel = "Monthly pass",
                    amount = "${sym}35.00",
                    isUrgent = false
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))
        Text(
            text = "RENEWALS & MERCHANTS",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = palette.accentGreen
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Catch every bill\nbefore it charges",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 31.sp,
                lineHeight = 37.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            ),
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = "Track subscriptions with recognizable brand tiles, gentle reminders, and one-tap Mark paid — never get surprised by a renewal.",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp, lineHeight = 21.sp),
            color = palette.secondaryText
        )
    }
}

@Composable
private fun OnboardingSubscriptionRow(
    name: String,
    category: TransactionCategory,
    dueLabel: String,
    amount: String,
    isUrgent: Boolean
) {
    val palette = FinTrackTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        MerchantIconTile(
            title = name,
            merchant = name,
            category = category,
            size = 42.dp,
            cornerRadius = 12.dp
        )
        Spacer(modifier = Modifier.width(12.dp))
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = palette.primaryText,
                    maxLines = 1
                )
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(palette.mutedTrack)
                        .border(0.75.dp, palette.border, CircleShape)
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "REPEATS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 0.4.sp
                        ),
                        color = palette.secondaryText
                    )
                }
            }
            Text(
                text = dueLabel,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 12.sp,
                    fontWeight = if (isUrgent) FontWeight.SemiBold else FontWeight.Normal
                ),
                color = if (isUrgent) Color(0xFFD97706) else palette.secondaryText
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold
            ).withTabularNumerals(),
            color = palette.primaryText
        )
    }
}

@Composable
private fun TotalExpensesCurveCard() {
    val palette = FinTrackTheme.palette
    val ranges = listOf("12 Months", "6 Months", "30 Days", "7 Days")
    var activeRange by remember { mutableIntStateOf(0) }

    val lineColor = if (palette.isDark) Color(0xFF748FFC) else Color(0xFF364FC7)
    val curveData = remember(activeRange) {
        when (activeRange) {
            0 -> Triple(
                listOf(0.24f, 0.36f, 0.30f, 0.42f, 0.28f, 0.56f, 0.48f, 0.68f, 0.59f, 0.52f, 0.86f, 0.78f, 0.94f, 0.87f),
                listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
                "July" to "$45,591"
            )
            1 -> Triple(
                listOf(0.32f, 0.48f, 0.41f, 0.66f, 0.58f, 0.76f, 0.71f, 0.88f),
                listOf("Jul", "Aug", "Sep", "Oct", "Nov", "Dec"),
                "Oct" to "$22,840"
            )
            2 -> Triple(
                listOf(0.18f, 0.45f, 0.36f, 0.54f, 0.49f, 0.74f, 0.62f, 0.82f),
                listOf("W1", "W2", "W3", "W4"),
                "Day 18" to "$3,878"
            )
            else -> Triple(
                listOf(0.25f, 0.55f, 0.32f, 0.64f, 0.46f, 0.72f, 0.58f),
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
                "Thu" to "$412"
            )
        }
    }
    val (points, labels, tooltip) = curveData
    val highlightIdx = (points.size / 2).coerceIn(1, points.lastIndex - 1)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.surface,
        border = BorderStroke(0.75.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = if (palette.isDark) 0.dp else 2.dp
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Total Expenses",
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    ),
                    color = palette.primaryText
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = palette.surface,
                    border = BorderStroke(0.75.dp, palette.border),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FileDownload,
                            contentDescription = null,
                            tint = lineColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Export CSV",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.sp
                            ),
                            color = palette.primaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive range tabs matching inspiration
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ranges.forEachIndexed { index, label ->
                    val selected = activeRange == index
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .border(
                                width = if (selected) 1.dp else 0.dp,
                                color = if (selected) lineColor else Color.Transparent,
                                shape = RoundedCornerShape(8.dp)
                            )
                            .clickable(role = Role.Tab) { activeRange = index }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                letterSpacing = 0.sp
                            ),
                            color = if (selected) lineColor else palette.secondaryText,
                            maxLines = 1
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 34.dp, bottom = 4.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    val coords = points.mapIndexed { idx, value ->
                        val x = idx.toFloat() / (points.size - 1) * w
                        val y = h * (1f - value * 0.88f) - 4f
                        Offset(x, y)
                    }

                    val curvePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.lastIndex) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val ctrlX = (p0.x + p1.x) / 2f
                            cubicTo(ctrlX, p0.y, ctrlX, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(curvePath)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = if (palette.isDark) 0.30f else 0.24f),
                                lineColor.copy(alpha = 0.02f),
                                Color.Transparent
                            )
                        )
                    )

                    val active = coords[highlightIdx]
                    drawLine(
                        color = palette.border,
                        start = Offset(active.x, 0f),
                        end = Offset(active.x, h),
                        strokeWidth = 2f
                    )

                    drawPath(
                        path = curvePath,
                        color = lineColor,
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )

                    drawCircle(color = palette.surface, radius = 6.5.dp.toPx(), center = active)
                    drawCircle(color = palette.primaryText, radius = 4.2.dp.toPx(), center = active)
                }

                // Floating tooltip bubble matching inspiration
                Surface(
                    modifier = Modifier.align(Alignment.TopCenter),
                    shape = RoundedCornerShape(12.dp),
                    color = palette.surface,
                    border = BorderStroke(0.75.dp, palette.border),
                    tonalElevation = 0.dp,
                    shadowElevation = if (palette.isDark) 0.dp else 3.dp
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = tooltip.first,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium,
                                letterSpacing = 0.sp
                            ),
                            color = palette.secondaryText
                        )
                        Text(
                            text = tooltip.second,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            ).withTabularNumerals(),
                            color = palette.primaryText
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                labels.forEach { label ->
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.sp
                        ),
                        color = palette.secondaryText,
                        modifier = Modifier.rotate(if (labels.size > 7) -55f else 0f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalQuestionPage(
    selectedGoal: OnboardingGoal,
    onSelectGoal: (OnboardingGoal) -> Unit
) {
    val palette = FinTrackTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "QUICK SETUP",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = palette.accentGreen
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "What's your main\ngoal with FinTrack?",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            ),
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Pick what matters most to you right now.",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
            color = palette.secondaryText
        )
        Spacer(modifier = Modifier.height(22.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OnboardingGoal.entries.forEach { goal ->
                val isSelected = goal == selectedGoal
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .clickable(role = Role.RadioButton) { onSelectGoal(goal) },
                    shape = RoundedCornerShape(18.dp),
                    color = palette.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 0.75.dp,
                        color = if (isSelected) palette.primaryText else palette.border
                    ),
                    tonalElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(goal.accent.copy(alpha = if (palette.isDark) 0.22f else 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = goal.icon,
                                contentDescription = null,
                                tint = if (palette.isDark) Color.White else goal.accent,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = goal.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.primaryText
                            )
                            Text(
                                text = goal.subtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 12.5.sp,
                                    lineHeight = 16.sp
                                ),
                                color = palette.secondaryText,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) palette.primaryText else Color.Transparent)
                                .border(
                                    width = if (isSelected) 0.dp else 1.5.dp,
                                    color = if (isSelected) Color.Transparent else palette.border,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = palette.onPrimaryCta,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CurrencyQuestionPage(
    selectedCurrency: String,
    onSelectCurrency: (String) -> Unit
) {
    val palette = FinTrackTheme.palette
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "CURRENCY",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = palette.accentGreen
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Which currency\ndo you use most?",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            ),
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "You can change this anytime in Settings.",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.5.sp),
            color = palette.secondaryText
        )
        Spacer(modifier = Modifier.height(22.dp))

        val rows = onboardingCurrencies.chunked(2)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { currency ->
                        val isSelected = currency.code.equals(selectedCurrency, ignoreCase = true)
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable(role = Role.RadioButton) { onSelectCurrency(currency.code) },
                            shape = RoundedCornerShape(16.dp),
                            color = if (isSelected) palette.primaryText else palette.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 0.75.dp,
                                color = if (isSelected) palette.primaryText else palette.border
                            ),
                            tonalElevation = 0.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = currency.symbol.trim(),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isSelected) palette.onPrimaryCta else palette.primaryText
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = currency.code,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = if (isSelected) palette.onPrimaryCta else palette.primaryText
                                    )
                                    Text(
                                        text = currency.currencyName,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                        color = if (isSelected) palette.onPrimaryCta.copy(alpha = 0.75f) else palette.secondaryText,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun PreferencesQuestionPage(
    currencyCode: String,
    selectedBudget: Double?,
    selectedTheme: AppThemeMode,
    selectedReminderHour: Int,
    onSelectBudget: (Double?) -> Unit,
    onSelectTheme: (AppThemeMode) -> Unit,
    onSelectReminderHour: (Int) -> Unit
) {
    val palette = FinTrackTheme.palette
    val currency = SupportedCurrency.fromCode(currencyCode)
    val budgetPresets = remember(currency) {
        when (currency) {
            SupportedCurrency.INR -> listOf(10000.0, 25000.0, 50000.0, 100000.0)
            SupportedCurrency.JPY -> listOf(50000.0, 100000.0, 200000.0, 350000.0)
            else -> listOf(1000.0, 2000.0, 3500.0, 5000.0)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "PREFERENCES",
            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
            color = palette.accentGreen
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Personalize your\nexperience",
            style = MaterialTheme.typography.displayLarge.copy(
                fontSize = 30.sp,
                lineHeight = 36.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.8).sp
            ),
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Saved privately on device. Change anytime in Settings.",
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
            color = palette.secondaryText
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Appearance selector (live theme preview!)
        Text(
            text = "Appearance",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                Triple(AppThemeMode.SYSTEM, "System", Icons.Outlined.SettingsBrightness),
                Triple(AppThemeMode.LIGHT, "Light", Icons.Outlined.LightMode),
                Triple(AppThemeMode.DARK, "Dark", Icons.Outlined.DarkMode)
            ).forEach { (mode, label, icon) ->
                val isSelected = selectedTheme == mode
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.RadioButton) { onSelectTheme(mode) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) palette.primaryText else palette.surface,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 0.75.dp,
                        color = if (isSelected) palette.primaryText else palette.border
                    ),
                    tonalElevation = 0.dp
                ) {
                    Column(
                        modifier = Modifier.padding(vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isSelected) palette.onPrimaryCta else palette.primaryText,
                            modifier = Modifier.size(19.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                            color = if (isSelected) palette.onPrimaryCta else palette.primaryText
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Monthly spending goal selector
        Text(
            text = "Monthly spending limit (optional)",
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
            color = palette.primaryText
        )
        Spacer(modifier = Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            budgetPresets.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { value ->
                        val isSelected = selectedBudget == value
                        val formatted = "${currency.symbol.trim()}${java.text.NumberFormat.getIntegerInstance().format(value.toLong())}"
                        PreferencePill(
                            label = formatted,
                            selected = isSelected,
                            onClick = { onSelectBudget(if (isSelected) null else value) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            PreferencePill(
                label = "Skip — I'll set this later",
                selected = selectedBudget == null,
                onClick = { onSelectBudget(null) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        // Daily renewal reminder time
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.NotificationsActive,
                contentDescription = null,
                tint = palette.primaryText,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = "Renewal reminder time",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold),
                color = palette.primaryText
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            reminderChoices.forEach { choice ->
                val isSelected = selectedReminderHour == choice.hour
                PreferencePill(
                    label = choice.label.replace(" ", ""),
                    selected = isSelected,
                    onClick = { onSelectReminderHour(choice.hour) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PreferencePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(if (selected) palette.primaryText else palette.surface)
            .border(
                width = if (selected) 1.5.dp else 0.75.dp,
                color = if (selected) palette.primaryText else palette.border,
                shape = CircleShape
            )
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            ).withTabularNumerals(),
            color = if (selected) palette.onPrimaryCta else palette.primaryText,
            maxLines = 1
        )
    }
}

@Preview(name = "Onboarding 1 - Curve Card", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingCurvePreview() {
    FinTrackTheme(darkTheme = false) {
        Surface(color = FinTrackTheme.palette.background) {
            Box(modifier = Modifier.padding(22.dp)) {
                ShowcaseCurvePage()
            }
        }
    }
}

@Preview(name = "Onboarding 2 - Renewals", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingSubscriptionsPreview() {
    FinTrackTheme(darkTheme = false) {
        Surface(color = FinTrackTheme.palette.background) {
            Box(modifier = Modifier.padding(22.dp)) {
                ShowcaseSubscriptionsPage(currencyCode = "USD")
            }
        }
    }
}

@Preview(name = "Onboarding 3 - Goal Question (Dark)", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun OnboardingGoalDarkPreview() {
    FinTrackTheme(darkTheme = true) {
        Surface(color = FinTrackTheme.palette.background) {
            Box(modifier = Modifier.padding(22.dp)) {
                GoalQuestionPage(
                    selectedGoal = OnboardingGoal.Everything,
                    onSelectGoal = {}
                )
            }
        }
    }
}
