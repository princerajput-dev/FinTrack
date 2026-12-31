package com.example.fintrack.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.FlightTakeoff
import androidx.compose.material.icons.outlined.Laptop
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.ui.components.CurrencyPill
import com.example.fintrack.ui.components.FinTrackCard
import com.example.fintrack.ui.components.FinTrackTopHeader
import com.example.fintrack.ui.components.GradientPrimaryButton
import com.example.fintrack.ui.components.OnDeviceBadge
import com.example.fintrack.ui.components.SecondaryOutlineButton
import com.example.fintrack.ui.model.SupportedCurrency
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals
import java.util.Locale

data class SavingsGoalItem(
    val id: String,
    val name: String,
    val savedAmount: Double,
    val targetAmount: Double,
    val icon: ImageVector,
    val colorTag: Color
) {
    val progress: Float get() = if (targetAmount > 0) (savedAmount / targetAmount).toFloat().coerceIn(0f, 1f) else 0f
    val percentText: String get() = "${(progress * 100).toInt()}%"
}

@Composable
fun GoalsScreen(
    currencyCode: String = "USD",
    onOpenCurrencySelection: () -> Unit = {},
    contentPadding: PaddingValues = PaddingValues()
) {
    val currency = SupportedCurrency.fromCode(currencyCode)
    val goals = remember {
        mutableStateListOf(
            SavingsGoalItem("1", "Emergency Fund", 3200.0, 5000.0, Icons.Outlined.Shield, Color(0xFF10B981)),
            SavingsGoalItem("2", "New Work Laptop", 1350.0, 1800.0, Icons.Outlined.Laptop, Color(0xFF3B82F6)),
            SavingsGoalItem("3", "Summer Vacation", 1000.0, 2500.0, Icons.Outlined.FlightTakeoff, Color(0xFFF59E0B)),
            SavingsGoalItem("4", "Investment Fund", 2000.0, 5000.0, Icons.Outlined.AccountBalanceWallet, Color(0xFF8B5CF6))
        )
    }

    var showAddGoalDialog by remember { mutableStateOf(false) }

    val totalSaved = goals.sumOf { it.savedAmount }
    val totalTarget = goals.sumOf { it.targetAmount }
    val overallProgress = if (totalTarget > 0) (totalSaved / totalTarget).toFloat().coerceIn(0f, 1f) else 0f

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .statusBarsPadding()
            .padding(horizontal = 20.dp)
            .padding(top = 14.dp, bottom = contentPadding.calculateBottomPadding() + 96.dp)
    ) {
        FinTrackTopHeader(title = "Savings Goals") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                CurrencyPill(currencyCode = currencyCode, onClick = onOpenCurrencySelection)
                OnDeviceBadge()
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Total Savings Hero Card
        FinTrackCard(
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Total savings progress",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FinTrackTheme.palette.secondaryText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${currency.symbol}${String.format(Locale.US, "%,.2f", totalSaved)}",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold
                        ).withTabularNumerals(),
                        color = FinTrackTheme.palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "of ${currency.symbol}${String.format(Locale.US, "%,.2f", totalTarget)} total goal",
                        style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                        color = FinTrackTheme.palette.secondaryText
                    )
                }

                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(FinTrackTheme.palette.accentGreenTint),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${(overallProgress * 100).toInt()}%",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        ).withTabularNumerals(),
                        color = FinTrackTheme.palette.accentGreen
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Overall Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape)
                    .background(FinTrackTheme.palette.mutedTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(overallProgress)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(FinTrackTheme.palette.accentGreen)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Active goals (${goals.size})",
                style = MaterialTheme.typography.titleLarge,
                color = FinTrackTheme.palette.primaryText
            )
            GradientPrimaryButton(
                text = "+ Add goal",
                onClick = { showAddGoalDialog = true },
                height = 36.dp,
                modifier = Modifier
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        goals.forEach { goal ->
            SavingsGoalRow(
                goal = goal,
                currencySymbol = currency.symbol,
                onAddDeposit = { depositAmount ->
                    val index = goals.indexOfFirst { it.id == goal.id }
                    if (index != -1) {
                        val current = goals[index]
                        goals[index] = current.copy(
                            savedAmount = (current.savedAmount + depositAmount).coerceAtMost(current.targetAmount)
                        )
                    }
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SavingsGoalRow(
    goal: SavingsGoalItem,
    currencySymbol: String,
    onAddDeposit: (Double) -> Unit
) {
    FinTrackCard(
        cornerRadius = 18.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(goal.colorTag.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = goal.icon,
                        contentDescription = null,
                        tint = goal.colorTag,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = goal.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = FinTrackTheme.palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "$currencySymbol${String.format(Locale.US, "%,.2f", goal.savedAmount)} of $currencySymbol${String.format(Locale.US, "%,.2f", goal.targetAmount)}",
                        style = MaterialTheme.typography.bodySmall.withTabularNumerals(),
                        color = FinTrackTheme.palette.secondaryText
                    )
                }

                Text(
                    text = goal.percentText,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold).withTabularNumerals(),
                    color = FinTrackTheme.palette.primaryText
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Progress Bar
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(FinTrackTheme.palette.mutedTrack)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(goal.progress)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(goal.colorTag)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                SecondaryOutlineButton(
                    text = "+ ${currencySymbol}50 Deposit",
                    onClick = { onAddDeposit(50.0) },
                    height = 32.dp
                )
            }
        }
    }
}
