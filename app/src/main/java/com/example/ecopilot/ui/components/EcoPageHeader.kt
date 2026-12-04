package com.example.ecopilot.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ecopilot.ui.theme.EcoGreen
import com.example.ecopilot.ui.theme.EcoGreenLight
import com.example.ecopilot.ui.theme.EcoMuted
import com.example.ecopilot.ui.theme.EcoText

@Composable
fun EcoPageHeader(
    eyebrow: String,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Text(
            text = eyebrow.uppercase(),
            modifier = Modifier
                .clip(CircleShape)
                .background(EcoGreen.copy(alpha = 0.14f))
                .padding(horizontal = 11.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelSmall,
            color = EcoGreenLight,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = EcoText,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = EcoMuted
        )
    }
}
