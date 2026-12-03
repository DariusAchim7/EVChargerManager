package com.example.evchargermanager.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.evchargermanager.ui.theme.EvColors

@Composable
internal fun StatItem(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    showInfo: Boolean = false,
) {
    Column(modifier = modifier) {
        Text(
            text = value,
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = EvColors.TextPrimary
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = label,
                fontSize = 17.sp,
                color = EvColors.TextSecondary
            )
            if (showInfo) {
                Spacer(Modifier.width(10.dp))
                InfoIcon(
                    modifier = Modifier.size(20.dp),
                    color = EvColors.TextSecondary
                )
            }
        }
    }
}

@Composable
internal fun StatDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(48.dp)
            .background(EvColors.Divider)
    )
}
