package com.example.fintrack.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.fintrack.ui.components.CategoryIconTile
import com.example.fintrack.ui.components.DestructiveOutlineButton
import com.example.fintrack.ui.components.FinTrackCard
import com.example.fintrack.ui.components.GradientPrimaryButton
import com.example.fintrack.ui.model.TransactionItem
import com.example.fintrack.ui.theme.FinTrackTheme
import com.example.fintrack.ui.theme.withTabularNumerals

@Composable
fun ExpenseDetailsScreen(
    transaction: TransactionItem,
    onBack: () -> Unit,
    onDeleteClick: () -> Unit,
    onEditClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val backShape = RoundedCornerShape(14.dp)
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(backShape)
                        .background(FinTrackTheme.palette.mutedTrack)
                        .border(1.dp, FinTrackTheme.palette.border, backShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = FinTrackTheme.palette.primaryText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "ACTIVITY",
                        style = MaterialTheme.typography.labelSmall,
                        color = FinTrackTheme.palette.secondaryText,
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Transaction details",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 20.sp),
                        color = FinTrackTheme.palette.primaryText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Hero Expense Card
            val heroShape = RoundedCornerShape(22.dp)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(heroShape)
                    .background(FinTrackTheme.palette.surface)
                    .border(1.dp, FinTrackTheme.palette.border, heroShape)
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CategoryIconTile(
                        category = transaction.category,
                        size = 46.dp
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = FinTrackTheme.palette.mutedTrack,
                        border = BorderStroke(1.dp, FinTrackTheme.palette.border)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ReceiptLong,
                                contentDescription = null,
                                tint = FinTrackTheme.palette.accentGreen,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (transaction.isIncome) "Income" else "Expense",
                                style = MaterialTheme.typography.bodyMedium,
                                color = FinTrackTheme.palette.primaryText,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = transaction.formattedSignedAmount,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold
                    ).withTabularNumerals(),
                    color = if (transaction.isIncome) FinTrackTheme.palette.accentGreen else FinTrackTheme.palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = transaction.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = FinTrackTheme.palette.primaryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = transaction.fullDate,
                    style = MaterialTheme.typography.bodyMedium.withTabularNumerals(),
                    color = FinTrackTheme.palette.secondaryText,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Transaction information",
                style = MaterialTheme.typography.titleLarge,
                color = FinTrackTheme.palette.primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            FinTrackCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)
            ) {
                InfoRow(label = "Merchant / Title", value = transaction.merchant)
                HorizontalDivider(thickness = 0.75.dp, color = FinTrackTheme.palette.border)
                InfoRow(label = "Category", value = transaction.category.label)
                HorizontalDivider(thickness = 0.75.dp, color = FinTrackTheme.palette.border)
                InfoRow(label = "Payment method", value = transaction.paymentMethod.label)
                HorizontalDivider(thickness = 0.75.dp, color = FinTrackTheme.palette.border)
                InfoRow(label = "Date", value = transaction.shortDate, isNumeric = true)
            }

            Spacer(modifier = Modifier.height(14.dp))

            FinTrackCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = "Note",
                    style = MaterialTheme.typography.titleMedium,
                    color = FinTrackTheme.palette.primaryText,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = transaction.note.ifBlank { "No note added" },
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
                    color = if (transaction.note.isBlank()) FinTrackTheme.palette.secondaryText else FinTrackTheme.palette.primaryText
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = FinTrackTheme.palette.accentGreen,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Stored on this device",
                    style = MaterialTheme.typography.bodyMedium,
                    color = FinTrackTheme.palette.secondaryText,
                    maxLines = 1
                )
            }
        }

        // Bottom pinned action bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DestructiveOutlineButton(
                text = "Delete",
                icon = Icons.Outlined.Delete,
                onClick = onDeleteClick,
                modifier = Modifier.weight(0.85f),
                height = 48.dp
            )
            GradientPrimaryButton(
                text = "Edit entry",
                icon = Icons.Outlined.Edit,
                onClick = onEditClick,
                modifier = Modifier.weight(1.35f),
                height = 48.dp
            )
        }
    }
}

@Composable
private fun InfoRow(
    label: String,
    value: String,
    isNumeric: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp),
            color = FinTrackTheme.palette.secondaryText,
            maxLines = 1
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = if (isNumeric) {
                MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp).withTabularNumerals()
            } else {
                MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp)
            },
            color = FinTrackTheme.palette.primaryText,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
