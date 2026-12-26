package fr.geotower.ui.screens.compass

import android.hardware.SensorManager
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import fr.geotower.R
import fr.geotower.ui.theme.LocalGeoTowerUiSizing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun CompassCalibrationDialog(
    sensorAccuracy: Int,
    manualOffsetDeg: Float,
    onManualOffsetChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val sizing = LocalGeoTowerUiSizing.current
    val (accuracyText, accuracyColor) = when (sensorAccuracy) {
        SensorManager.SENSOR_STATUS_ACCURACY_HIGH ->
            stringResource(R.string.compass_calibrate_accuracy_high) to Color(0xFF2E7D32)
        SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM ->
            stringResource(R.string.compass_calibrate_accuracy_medium) to MaterialTheme.colorScheme.primary
        SensorManager.SENSOR_STATUS_ACCURACY_LOW ->
            stringResource(R.string.compass_calibrate_accuracy_low) to Color(0xFFED6C02)
        else ->
            stringResource(R.string.compass_calibrate_accuracy_unreliable) to MaterialTheme.colorScheme.error
    }

    fr.geotower.ui.components.GeoTowerAlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(R.string.compass_calibrate_title),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(sizing.spacing(12.dp)),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FigureEightAnimation(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(sizing.component(92.dp))
                )

                Text(
                    text = stringResource(R.string.compass_calibrate_desc),
                    style = sizing.textStyle(MaterialTheme.typography.bodyMedium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    color = accuracyColor.copy(alpha = 0.14f),
                    shape = CircleShape
                ) {
                    Text(
                        text = stringResource(R.string.compass_calibrate_accuracy_label, accuracyText),
                        color = accuracyColor,
                        style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = sizing.spacing(12.dp), vertical = sizing.spacing(6.dp))
                    )
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    val roundedOffset = manualOffsetDeg.roundToInt()
                    val offsetLabel = when {
                        roundedOffset > 0 -> "+$roundedOffset°"
                        else -> "$roundedOffset°"
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.compass_calibrate_offset_label, offsetLabel),
                            style = sizing.textStyle(MaterialTheme.typography.labelLarge),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (roundedOffset != 0) {
                            TextButton(onClick = { onManualOffsetChange(0f) }) {
                                Text(text = stringResource(R.string.compass_calibrate_offset_reset))
                            }
                        }
                    }
                    Slider(
                        value = manualOffsetDeg,
                        onValueChange = { onManualOffsetChange(it.roundToInt().toFloat()) },
                        valueRange = -15f..15f,
                        steps = 29
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.compass_calibrate_done))
            }
        }
    )
}

@Composable
private fun FigureEightAnimation(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "figure8")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "figure8Phase"
    )
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val dotColor = MaterialTheme.colorScheme.primary

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rx = (size.width * 0.36f).coerceAtLeast(1f)
        val ry = (size.height * 0.34f).coerceAtLeast(1f)

        val path = Path()
        val steps = 72
        for (i in 0..steps) {
            val t = (i.toFloat() / steps) * (2.0 * PI).toFloat()
            val x = cx + rx * sin(t)
            val y = cy + ry * sin(2f * t) * 0.65f
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = trackColor,
            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
        )

        val dotX = cx + rx * sin(phase)
        val dotY = cy + ry * sin(2f * phase) * 0.65f
        drawCircle(
            color = dotColor.copy(alpha = 0.25f),
            radius = 12.dp.toPx(),
            center = Offset(dotX, dotY)
        )
        drawCircle(
            color = dotColor,
            radius = 6.dp.toPx(),
            center = Offset(dotX, dotY)
        )
    }
}
