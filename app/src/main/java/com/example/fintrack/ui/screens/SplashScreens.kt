package com.example.fintrack.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.R
import com.example.fintrack.ui.components.GradientPrimaryButton
import com.example.fintrack.ui.theme.FinTrackBackground
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals
import kotlinx.coroutines.launch

private data class OnboardingPageData(
    val eyebrow: String,
    val title: String,
    val subtitle: String
)

private val onboardingPages = listOf(
    OnboardingPageData(
        eyebrow = "MONTHLY OVERVIEW",
        title = "See where your\nmoney renews",
        subtitle = "Track recurring bills and subscriptions with clear monthly totals and upcoming weekly spend."
    ),
    OnboardingPageData(
        eyebrow = "TIMELY REMINDERS",
        title = "Catch renewals\nbefore they charge",
        subtitle = "Get gentle alerts before a bill or free trial ends. Snooze anytime, or mark paid in one tap."
    ),
    OnboardingPageData(
        eyebrow = "SPENDING INSIGHTS",
        title = "Stay ahead of\nyour budget",
        subtitle = "Compare expected renewals with your actual spending — privately on your phone, with no sign-up."
    )
)

@Composable
fun SplashFlowScreen(
    onFinished: () -> Unit
) {
    val palette = FinTrackTheme.palette
    val pagerState = rememberPagerState(pageCount = { onboardingPages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == onboardingPages.lastIndex

    FinTrackBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 18.dp)
        ) {
            // Minimal Brand Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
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
                                modifier = Modifier.size(32.dp)
                            )
                        }
                    }
                    Text(
                        text = "FinTrack",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.3).sp
                        ),
                        color = palette.primaryText
                    )
                }

                if (!isLastPage) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = palette.secondaryText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(role = Role.Button, onClick = onFinished)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { pageIndex ->
                val page = onboardingPages[pageIndex]
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center
                ) {
                    when (pageIndex) {
                        0 -> MonthlySpendStatsCard()
                        1 -> RenewalTimelineStatsCard()
                        else -> BudgetOverviewStatsCard()
                    }

                    Spacer(modifier = Modifier.height(34.dp))

                    Text(
                        text = page.eyebrow,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.accentGreen
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = page.title,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 34.sp,
                            lineHeight = 40.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.9).sp
                        ),
                        color = palette.primaryText
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = page.subtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.secondaryText
                    )
                }
            }

            // Bottom indicator dots + primary button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(onboardingPages.size) { index ->
                    val selected = pagerState.currentPage == index
                    val width by animateDpAsState(
                        targetValue = if (selected) 24.dp else 8.dp,
                        label = "indicatorWidth"
                    )
                    val color by animateColorAsState(
                        targetValue = if (selected) palette.primaryText else palette.border,
                        label = "indicatorColor"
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

            Spacer(modifier = Modifier.height(18.dp))

            GradientPrimaryButton(
                text = if (isLastPage) "Get started" else "Continue",
                icon = if (isLastPage) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                onClick = {
                    if (isLastPage) {
                        onFinished()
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
private fun OnboardingStatCard(content: @Composable () -> Unit) {
    val palette = FinTrackTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = palette.surface,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            content()
        }
    }
}

@Composable
private fun MiniMetricTile(
    label: String,
    value: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = palette.mutedTrack,
        border = BorderStroke(1.dp, palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = palette.secondaryText,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold
                ).withTabularNumerals(),
                color = accentColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun MonthlySpendStatsCard() {
    val palette = FinTrackTheme.palette
    val bars = listOf(0.42f, 0.58f, 0.48f, 0.72f, 0.64f, 0.88f, 1.0f)
    val months = listOf("J", "J", "A", "S", "O", "N", "D")

    OnboardingStatCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column {
                Text(
                    text = "Expected monthly spend",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.secondaryText
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$142.80",
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 34.sp,
                        lineHeight = 40.sp,
                        fontWeight = FontWeight.ExtraBold
                    ).withTabularNumerals(),
                    color = palette.primaryText
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = palette.accentGreenTint
            ) {
                Text(
                    text = "6 active",
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold).withTabularNumerals(),
                    color = palette.accentGreen,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        // Clean minimal bar statistics chart
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            bars.forEachIndexed { index, fraction ->
                val isCurrent = index == bars.lastIndex
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .width(20.dp)
                            .fillMaxHeight(fraction * 0.82f)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isCurrent) palette.accentGreen else palette.mutedTrack)
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = months[index],
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (isCurrent) palette.primaryText else palette.secondaryText
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiniMetricTile(
                label = "Due next 7 days",
                value = "$27.98",
                accentColor = palette.primaryText,
                modifier = Modifier.weight(1f)
            )
            MiniMetricTile(
                label = "Avg. per bill",
                value = "$23.80",
                accentColor = palette.accentGreen,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun RenewalTimelineStatsCard() {
    val palette = FinTrackTheme.palette

    OnboardingStatCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            MiniMetricTile(
                label = "Due this week",
                value = "2 bills",
                accentColor = palette.primaryText,
                modifier = Modifier.weight(1f)
            )
            MiniMetricTile(
                label = "Free trials",
                value = "1 ending",
                accentColor = palette.accentRed,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(thickness = 1.dp, color = palette.border)
        Spacer(modifier = Modifier.height(14.dp))

        PreviewRenewalLine(
            initials = "CL",
            title = "Cloud Storage",
            timing = "Trial ends tomorrow",
            amount = "$9.99",
            urgent = true
        )
        Spacer(modifier = Modifier.height(12.dp))
        PreviewRenewalLine(
            initials = "MU",
            title = "Music Plan",
            timing = "Renews in 5 days",
            amount = "$11.99",
            urgent = false
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PreviewActionChip(
                label = "Mark paid",
                icon = Icons.Outlined.CheckCircle,
                filled = true,
                modifier = Modifier.weight(1f)
            )
            PreviewActionChip(
                label = "Snooze",
                icon = Icons.Outlined.Snooze,
                filled = false,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BudgetOverviewStatsCard() {
    val palette = FinTrackTheme.palette
    val sparkPoints = listOf(0.28f, 0.44f, 0.36f, 0.62f, 0.50f, 0.78f, 0.68f)

    OnboardingStatCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Box(
                modifier = Modifier.size(98.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val stroke = 10.dp.toPx()
                    val inset = stroke / 2f
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(
                        color = palette.mutedTrack,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = palette.accentGreen,
                        startAngle = -90f,
                        sweepAngle = 230f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "64%",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.ExtraBold
                        ).withTabularNumerals(),
                        color = palette.primaryText
                    )
                    Text(
                        text = "used",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.secondaryText
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                StatPairRow(label = "Spent this month", value = "$512.40", valueColor = palette.primaryText)
                StatPairRow(label = "Remaining", value = "$287.60", valueColor = palette.accentGreen)
                StatPairRow(label = "Monthly target", value = "$800.00", valueColor = palette.secondaryText)
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        HorizontalDivider(thickness = 1.dp, color = palette.border)
        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = "7-day spending trend",
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = palette.secondaryText
        )
        Spacer(modifier = Modifier.height(8.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        ) {
            val stepX = size.width / (sparkPoints.size - 1)
            val coords = sparkPoints.mapIndexed { idx, value ->
                Offset(idx * stepX, size.height * (1f - value.coerceIn(0.1f, 0.9f)))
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
            drawPath(path = fillPath, color = palette.accentGreenTint)
            drawPath(
                path = linePath,
                color = palette.accentGreen,
                style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawCircle(color = palette.accentGreen, radius = 4.dp.toPx(), center = coords.last())
        }
    }
}

@Composable
private fun StatPairRow(label: String, value: String, valueColor: Color) {
    val palette = FinTrackTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = palette.secondaryText,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold).withTabularNumerals(),
            color = valueColor,
            maxLines = 1
        )
    }
}

@Composable
private fun PreviewRenewalLine(
    initials: String,
    title: String,
    timing: String,
    amount: String,
    urgent: Boolean
) {
    val palette = FinTrackTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(if (urgent) palette.accentRedTint else palette.mutedTrack),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = if (urgent) palette.accentRed else palette.primaryText
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                color = palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = timing,
                style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                color = if (urgent) palette.accentRed else palette.secondaryText
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp).withTabularNumerals(),
            color = palette.primaryText
        )
    }
}

@Composable
private fun PreviewActionChip(
    label: String,
    icon: ImageVector,
    filled: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = FinTrackTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (filled) palette.primaryText else palette.mutedTrack,
        border = BorderStroke(1.dp, if (filled) palette.primaryText else palette.border),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (filled) palette.onPrimaryCta else palette.primaryText,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = if (filled) palette.onPrimaryCta else palette.primaryText,
                maxLines = 1
            )
        }
    }
}
