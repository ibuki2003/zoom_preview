package dev.fuwa.zoompreview.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import dev.fuwa.zoompreview.model.PreviewMagnification
import dev.fuwa.zoompreview.model.SENSOR_PRESETS
import dev.fuwa.zoompreview.model.SensorSize

@Composable
fun TopToolbar(
    selectedSensor: SensorSize,
    onSensorSelected: (SensorSize) -> Unit,
    previewMagnification: PreviewMagnification,
    onMagnificationSelected: (PreviewMagnification) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    var sensorMenuExpanded by remember { mutableStateOf(false) }
    var magMenuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = { sensorMenuExpanded = true }) {
            Icon(Icons.Filled.Settings, contentDescription = "Sensor size", tint = Color.White)
        }
        DropdownMenu(
            expanded = sensorMenuExpanded,
            onDismissRequest = {
                sensorMenuExpanded = false
                focusManager.clearFocus()
            },
        ) {
            SENSOR_PRESETS.forEach { sensor ->
                DropdownMenuItem(
                    text = { Text(sensor.label) },
                    onClick = {
                        onSensorSelected(sensor)
                        sensorMenuExpanded = false
                        focusManager.clearFocus()
                    },
                    trailingIcon = if (sensor == selectedSensor) ({ Text("✓") }) else null,
                )
            }
        }

        IconButton(onClick = { magMenuExpanded = true }) {
            Icon(Icons.Filled.Tune, contentDescription = "Preview magnification", tint = Color.White)
        }
        DropdownMenu(
            expanded = magMenuExpanded,
            onDismissRequest = {
                magMenuExpanded = false
                focusManager.clearFocus()
            },
        ) {
            PreviewMagnification.entries.forEach { mag ->
                DropdownMenuItem(
                    text = { Text(mag.label) },
                    onClick = {
                        onMagnificationSelected(mag)
                        magMenuExpanded = false
                        focusManager.clearFocus()
                    },
                    trailingIcon = if (mag == previewMagnification) ({ Text("✓") }) else null,
                )
            }
        }
    }
}
