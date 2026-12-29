package com.callisto.keys.feature.personalization.presentation

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.callisto.keys.core.designsystem.LocalCallistoPalette
import com.callisto.keys.core.personalization.domain.model.AdaptiveRecommendation
import com.callisto.keys.core.personalization.domain.model.RecommendationStatus

@Composable
fun AdaptiveRecommendationCard(
    recommendation: AdaptiveRecommendation,
    onApprove: () -> Unit,
    onDismiss: () -> Unit,
    onRevert: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalCallistoPalette.current
    val isApproved = recommendation.status == RecommendationStatus.APPROVED

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = if (isApproved) palette.accent.copy(alpha = 0.12f) else palette.surfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (isApproved) palette.accent.copy(alpha = 0.45f) else palette.borderSubtle,
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = recommendation.title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
            )
            Text(
                text = recommendation.reason,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary,
            )
            Text(
                text = if (isApproved) {
                    "Active: ${recommendation.currentValueLabel}"
                } else {
                    "Current: ${recommendation.currentValueLabel}  →  Suggested: ${recommendation.suggestedValueLabel}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (isApproved) {
                    if (recommendation.previousValueRaw != null) {
                        TextButton(onClick = onRevert) {
                            Text("Undo", color = palette.warning)
                        }
                    }
                } else {
                    TextButton(onClick = onDismiss) {
                        Text("Dismiss", color = palette.textSecondary)
                    }
                    TextButton(onClick = onApprove) {
                        Text("Apply", color = palette.accent)
                    }
                }
            }
        }
    }
}
