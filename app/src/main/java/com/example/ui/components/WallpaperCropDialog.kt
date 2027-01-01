package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.AspectRatioPreset
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Interactive portrait framing dialog with pinch-to-zoom, pan, 90-degree rotation,
 * aspect ratio presets, and clock-zone overlap guide. Never modifies the Gallery original.
 */
@Composable
fun WallpaperCropDialog(
    sourceBitmap: Bitmap,
    initialLabel: String,
    accentColor: Color,
    onConfirmCrop: (croppedBitmap: Bitmap, label: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var rotationDegrees by remember { mutableIntStateOf(0) }
    var selectedAspect by remember { mutableStateOf(AspectRatioPreset.MODERN_9_18) }
    var label by remember { mutableStateOf(initialLabel) }
    var viewportW by remember { mutableFloatStateOf(540f) }
    var viewportH by remember { mutableFloatStateOf(1080f) }

    val rotatedBitmap = remember(sourceBitmap, rotationDegrees) {
        if (rotationDegrees % 360 == 0) {
            sourceBitmap
        } else {
            val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
            Bitmap.createBitmap(sourceBitmap, 0, 0, sourceBitmap.width, sourceBitmap.height, matrix, true)
        }
    }

    val dm = androidx.compose.ui.platform.LocalContext.current.resources.displayMetrics
    val deviceRatio = (dm.widthPixels.toFloat() / dm.heightPixels.coerceAtLeast(1).toFloat()).coerceIn(0.42f, 0.65f)
    val targetRatio = when (selectedAspect) {
        AspectRatioPreset.DEVICE -> deviceRatio
        else -> selectedAspect.ratioWidth / selectedAspect.ratioHeight
    }
    val targetLongEdge = max(dm.widthPixels, dm.heightPixels)
        .coerceIn(1920, 2400)
        .coerceAtMost(max(rotatedBitmap.width, rotatedBitmap.height).coerceAtLeast(1280))
    val outH = targetLongEdge
    val outW = (outH * targetRatio).roundToInt().coerceIn(720, 1800)

    val cs = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = cs.surface,
            border = BorderStroke(1.dp, cs.outline),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Frame & Crop Photo",
                            style = MaterialTheme.typography.headlineSmall,
                            color = cs.onSurface,
                        )
                        Text(
                            text = "Pinch to zoom · drag subject below clock band",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Cancel crop")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Aspect ratio chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                ) {
                    AspectRatioPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = selectedAspect == preset,
                            onClick = {
                                selectedAspect = preset
                                offset = Offset.Zero
                                scale = 1f
                            },
                            label = { Text(preset.label, fontSize = 11.sp) },
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(330.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black),
                ) {
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxHeight()
                            .aspectRatio(targetRatio)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.5.dp, accentColor.copy(alpha = 0.72f), RoundedCornerShape(14.dp))
                            .pointerInput(rotatedBitmap) {
                                detectTransformGestures { _, pan, zoom, _ ->
                                    val newScale = (scale * zoom).coerceIn(1f, 4f)
                                    val maxOffsetX = (size.width * (newScale - 1f) * 0.55f) + size.width * 0.35f
                                    val maxOffsetY = (size.height * (newScale - 1f) * 0.55f) + size.height * 0.35f
                                    scale = newScale
                                    offset = Offset(
                                        x = (offset.x + pan.x).coerceIn(-maxOffsetX, maxOffsetX),
                                        y = (offset.y + pan.y).coerceIn(-maxOffsetY, maxOffsetY),
                                    )
                                }
                            }
                    ) {
                        val density = LocalDensity.current
                        viewportW = with(density) { maxWidth.toPx().coerceAtLeast(1f) }
                        viewportH = with(density) { maxHeight.toPx().coerceAtLeast(1f) }

                        Image(
                            bitmap = rotatedBitmap.asImageBitmap(),
                            contentDescription = "Selected photo crop preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = offset.x
                                    translationY = offset.y
                                }
                        )

                        // Clock-zone overlap guide
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = maxHeight * 0.12f)
                        ) {
                            Text(
                                text = "CLOCK DEPTH ZONE",
                                color = Color.White.copy(alpha = 0.56f),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.sp,
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.76f)
                                    .height(44.dp)
                                    .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .background(Color.White.copy(alpha = 0.08f))
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.Black.copy(alpha = 0.6f),
                            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
                        ) {
                            Text(
                                text = "${(scale * 100).roundToInt()}% · ${rotationDegrees}°",
                                color = Color.White,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it.take(28) },
                    singleLine = true,
                    label = { Text("Wallpaper name") },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().testTag("crop_label_input"),
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { rotationDegrees = (rotationDegrees + 90) % 360 },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("crop_rotate_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.RotateRight, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Rotate")
                    }
                    OutlinedButton(
                        onClick = {
                            scale = 1f
                            offset = Offset.Zero
                            rotationDegrees = 0
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(0.9f),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset")
                    }
                    Button(
                        onClick = {
                            val cropped = renderCroppedPortraitBitmap(
                                source = rotatedBitmap,
                                scale = scale,
                                offset = offset,
                                viewportW = viewportW,
                                viewportH = viewportH,
                                outW = outW,
                                outH = outH,
                            )
                            onConfirmCrop(cropped, label.ifBlank { "My Photo" })
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.3f).testTag("crop_apply_button"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Apply", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Renders an exact portrait output bitmap matching user pinch-zoom and pan framing.
 */
fun renderCroppedPortraitBitmap(
    source: Bitmap,
    scale: Float,
    offset: Offset,
    viewportW: Float,
    viewportH: Float,
    outW: Int = 1080,
    outH: Int = 2160,
): Bitmap {
    val result = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    canvas.drawColor(android.graphics.Color.BLACK)

    val srcW = source.width.toFloat().coerceAtLeast(1f)
    val srcH = source.height.toFloat().coerceAtLeast(1f)
    val baseScale = max(outW / srcW, outH / srcH)
    val totalScale = baseScale * scale.coerceAtLeast(1f)

    val drawW = srcW * totalScale
    val drawH = srcH * totalScale

    val ratioX = outW / viewportW.coerceAtLeast(1f)
    val ratioY = outH / viewportH.coerceAtLeast(1f)

    val left = (outW - drawW) * 0.5f + offset.x * ratioX
    val top = (outH - drawH) * 0.5f + offset.y * ratioY
    val dst = RectF(left, top, left + drawW, top + drawH)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    canvas.drawBitmap(source, null, dst, paint)
    return result
}
