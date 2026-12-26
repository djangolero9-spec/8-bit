package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.ui.theme.RetroColors

@Composable
fun RetroToastBanner(
    message: String,
    modifier: Modifier = Modifier,
) {
    val palette = RetroColors
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .background(palette.primary)
            .border(2.dp, palette.onPrimary)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            text = ">> $message",
            style = MaterialTheme.typography.labelLarge,
            color = palette.onPrimary,
        )
    }
}
