package com.example.evchargermanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.evchargermanager.ui.theme.EvColors

@Composable
internal fun SessionCard(
    startedAt: String,
    duration: String,
    energyAdded: String,
    averagePower: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(EvColors.Card)
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrendIcon(modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(20.dp))
            Text(
                text = "Charging Session",
                fontSize = 19.sp,
                fontWeight = FontWeight.Medium,
                color = EvColors.TextPrimary,
                modifier = Modifier.weight(1f)
            )
            ChevronRightIcon(modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(10.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(EvColors.Divider)
        )
        Spacer(Modifier.height(10.dp))
        SessionRow(label = "Session Started", value = startedAt)
        SessionRow(label = "Duration", value = duration)
        SessionRow(label = "Energy Added", value = energyAdded)
        SessionRow(label = "Average Power", value = averagePower)
    }
}

@Composable
private fun SessionRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = label,
            fontSize = 16.sp,
            color = EvColors.TextSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            fontSize = 16.sp,
            color = EvColors.TextSecondary
        )
    }
}
