package com.sukhendu.clipmatrix

import android.graphics.Color.red
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
internal fun GlyphFaceCard(
    title: String,
    value: String,
    pixels: IntArray,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = onClick,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, style = MaterialTheme.typography.labelLarge)
                Text(
                    value,
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                )
            }
            GlyphFacePreview(
                pixels = pixels,
                contentDescription = stringResource(
                    R.string.face_preview_description,
                    title,
                    value,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f),
            )
            Text(
                text = stringResource(R.string.customize_face),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.align(Alignment.End),
            )
        }
    }
}

@Composable
internal fun GlyphFacePreview(
    pixels: IntArray,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    val background = MaterialTheme.colorScheme.background
    val inactive = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.09f)
    val active = MaterialTheme.colorScheme.onSurface

    Canvas(modifier.semantics { this.contentDescription = contentDescription }) {
        val diameter = size.minDimension
        val origin = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
        drawCircle(
            color = background,
            radius = diameter / 2f,
            center = origin + Offset(diameter / 2f, diameter / 2f),
        )

        val cell = diameter / 13f
        val ledSize = cell * 0.72f
        val inset = (cell - ledSize) / 2f
        VALID_COLUMNS.forEachIndexed { y, columns ->
            for (x in columns[0]..columns[1]) {
                val pixel = pixels.getOrElse(y * 13 + x) { 0 }
                val color = if (pixel == 0) {
                    inactive
                } else {
                    active.copy(alpha = (red(pixel) / 255f).coerceIn(0.35f, 1f))
                }
                drawRoundRect(
                    color = color,
                    topLeft = origin + Offset(x * cell + inset, y * cell + inset),
                    size = Size(ledSize, ledSize),
                    cornerRadius = CornerRadius(cell * 0.14f),
                )
            }
        }
    }
}

private val VALID_COLUMNS = arrayOf(
    intArrayOf(4, 8),
    intArrayOf(2, 10),
    intArrayOf(1, 11),
    intArrayOf(1, 11),
    intArrayOf(0, 12),
    intArrayOf(0, 12),
    intArrayOf(0, 12),
    intArrayOf(0, 12),
    intArrayOf(0, 12),
    intArrayOf(1, 11),
    intArrayOf(1, 11),
    intArrayOf(2, 10),
    intArrayOf(4, 8),
)
