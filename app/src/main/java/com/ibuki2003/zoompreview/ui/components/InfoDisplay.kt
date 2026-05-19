package dev.fuwa.zoompreview.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.fuwa.zoompreview.model.FovInfo

@Composable
fun InfoDisplay(
    fovInfo: FovInfo?,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.padding(bottom = 8.dp),
    ) {
        if (fovInfo != null) {
            Text(
                text = "%.1f mm  |  FoV %.1f° × %.1f°".format(
                    fovInfo.focalLengthMm, fovInfo.fovHDeg, fovInfo.fovVDeg
                ),
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = "35mm equiv: %.0f mm".format(fovInfo.equiv35mm),
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 12.sp,
            )
        }
    }
}
