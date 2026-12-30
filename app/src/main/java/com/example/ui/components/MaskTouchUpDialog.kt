package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Healing
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Interactive manual brush editor with Undo/Redo snapshot history so users can
 * refine imperfect foreground masks safely directly on device.
 */
@Composable
fun MaskTouchUpDialog(
    baseBitmap: Bitmap,
    initialForegroundBitmap: Bitmap?,
    onSave: (Bitmap) -> Unit,
    onResetToAuto: () -> Unit,
    onDismiss: () -> Unit,
) {
    val editableBitmap = remember(baseBitmap, initialForegroundBitmap) {
        if (initialForegroundBitmap != null &&
            initialForegroundBitmap.width == baseBitmap.width &&
            initialForegroundBitmap.height == baseBitmap.height
        ) {
            initialForegroundBitmap.copy(Bitmap.Config.ARGB_8888, true)
        } else {
            val fresh = Bitmap.createBitmap(baseBitmap.width, baseBitmap.height, Bitmap.Config.ARGB_8888)
            if (initialForegroundBitmap != null) {
                val c = Canvas(fresh)
                val dest = android.graphics.Rect(0, 0, baseBitmap.width, baseBitmap.height)
                c.drawBitmap(initialForegroundBitmap, null, dest, null)
            }
            fresh
        }
    }

    // Bounded snapshot history (max 8 undo steps to keep memory safe)
    val undoStack = remember(editableBitmap) { mutableStateListOf<Bitmap>() }
    val redoStack = remember(editableBitmap) { mutableStateListOf<Bitmap>() }

    var strokeRevision by remember { mutableIntStateOf(0) }
    var eraseMode by remember { mutableStateOf(false) }
    var brushRadiusNorm by remember { mutableFloatStateOf(0.065f) }

    fun pushUndoSnapshot() {
        val snap = editableBitmap.copy(Bitmap.Config.ARGB_8888, false)
        undoStack.add(snap)
        if (undoStack.size > 8) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun restoreBitmapFromSnapshot(snapshot: Bitmap) {
        val canvas = Canvas(editableBitmap)
        canvas.drawColor(android.graphics.Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
        canvas.drawBitmap(snapshot, 0f, 0f, null)
        strokeRevision++
    }

    val applyBrush: (Offset, Float, Float) -> Unit = { pos, viewW, viewH ->
        if (viewW > 0f && viewH > 0f) {
            val bmX = (pos.x / viewW).coerceIn(0f, 1f) * editableBitmap.width
            val bmY = (pos.y / viewH).coerceIn(0f, 1f) * editableBitmap.height
            val radiusPx = (brushRadiusNorm * editableBitmap.width).coerceAtLeast(8f)

            val canvas = Canvas(editableBitmap)
            if (eraseMode) {
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
                }
                canvas.drawCircle(bmX, bmY, radiusPx, paint)
            } else {
                val patchSize = (radiusPx * 2f).toInt().coerceAtLeast(4)
                val patch = Bitmap.createBitmap(patchSize, patchSize, Bitmap.Config.ARGB_8888)
                val pCanvas = Canvas(patch)
                val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
                pCanvas.drawCircle(radiusPx, radiusPx, radiusPx, maskPaint)
                maskPaint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                val srcRect = android.graphics.Rect(
                    (bmX - radiusPx).toInt(),
                    (bmY - radiusPx).toInt(),
                    (bmX + radiusPx).toInt(),
                    (bmY + radiusPx).toInt(),
                )
                val dstRect = android.graphics.Rect(0, 0, patchSize, patchSize)
                pCanvas.drawBitmap(baseBitmap, srcRect, dstRect, maskPaint)
                canvas.drawBitmap(patch, bmX - radiusPx, bmY - radiusPx, null)
                patch.recycle()
            }
            strokeRevision++
        }
    }

    val cs = MaterialTheme.colorScheme
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = cs.surface,
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
                .border(1.dp, cs.outline, RoundedCornerShape(24.dp)),
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Refine Subject Mask",
                            style = MaterialTheme.typography.headlineSmall,
                            color = cs.onSurface,
                        )
                        Text(
                            text = "Restore subject edges or erase stray background",
                            style = MaterialTheme.typography.bodySmall,
                            color = cs.onSurfaceVariant,
                        )
                    }
                    IconButton(
                        enabled = undoStack.isNotEmpty(),
                        onClick = {
                            val current = editableBitmap.copy(Bitmap.Config.ARGB_8888, false)
                            redoStack.add(current)
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            restoreBitmapFromSnapshot(prev)
                        },
                        modifier = Modifier.testTag("mask_undo_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo stroke")
                    }
                    IconButton(
                        enabled = redoStack.isNotEmpty(),
                        onClick = {
                            val current = editableBitmap.copy(Bitmap.Config.ARGB_8888, false)
                            undoStack.add(current)
                            val next = redoStack.removeAt(redoStack.lastIndex)
                            restoreBitmapFromSnapshot(next)
                        },
                        modifier = Modifier.testTag("mask_redo_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo stroke")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close editor")
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                val aspect = (baseBitmap.width.toFloat() / baseBitmap.height.toFloat()).coerceIn(0.45f, 1.0f)
                val displayFg = remember(strokeRevision) { editableBitmap.asImageBitmap() }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF040812)),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .aspectRatio(aspect)
                            .fillMaxSize()
                            .pointerInput(eraseMode, brushRadiusNorm) {
                                detectTapGestures { offset ->
                                    pushUndoSnapshot()
                                    applyBrush(offset, size.width.toFloat(), size.height.toFloat())
                                }
                            }
                            .pointerInput(eraseMode, brushRadiusNorm) {
                                detectDragGestures(
                                    onDragStart = { pushUndoSnapshot() },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        applyBrush(change.position, size.width.toFloat(), size.height.toFloat())
                                    },
                                )
                            }
                    ) {
                        Image(
                            bitmap = baseBitmap.asImageBitmap(),
                            contentDescription = "Original photo reference",
                            contentScale = ContentScale.FillBounds,
                            alpha = 0.28f,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(color = Color(0xFF0C182D).copy(alpha = 0.35f))
                        }
                        Image(
                            bitmap = displayFg,
                            contentDescription = "Editable foreground mask",
                            contentScale = ContentScale.FillBounds,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    FilterChip(
                        selected = !eraseMode,
                        onClick = { eraseMode = false },
                        label = { Text("Restore Subject") },
                        leadingIcon = {
                            Icon(Icons.Rounded.Healing, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.weight(1f).testTag("mask_restore_chip"),
                    )
                    FilterChip(
                        selected = eraseMode,
                        onClick = { eraseMode = true },
                        label = { Text("Erase BG") },
                        leadingIcon = {
                            Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(18.dp))
                        },
                        modifier = Modifier.weight(1f).testTag("mask_erase_chip"),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Brush Size", style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant)
                    Spacer(modifier = Modifier.width(12.dp))
                    Slider(
                        value = brushRadiusNorm,
                        onValueChange = { brushRadiusNorm = it },
                        valueRange = 0.025f..0.14f,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = onResetToAuto,
                        modifier = Modifier.weight(1f).testTag("mask_reset_button"),
                    ) {
                        Icon(Icons.Rounded.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Reset Auto")
                    }
                    Button(
                        onClick = { onSave(editableBitmap) },
                        modifier = Modifier.weight(1f).testTag("mask_save_button"),
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Save Mask", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
