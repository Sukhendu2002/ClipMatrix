package com.sukhendu.clipmatrix.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ClipMatrixColors = darkColorScheme(
    primary = MatrixRed,
    onPrimary = MatrixBlack,
    background = MatrixBlack,
    onBackground = MatrixWhite,
    surface = MatrixSurface,
    onSurface = MatrixWhite,
    onSurfaceVariant = MatrixMuted,
)

@Composable
fun ClipMatrixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ClipMatrixColors,
        typography = Typography,
        content = content,
    )
}
