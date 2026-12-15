package com.familymed.app.scanner

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.hypot
import kotlin.math.min

/**
 * Full-screen interactive document perspective correction UI:
 * Step 1: Displays captured photo with auto-detected 4-corner polygon (draggable handles).
 * Step 2: Warps to flat orthographic projection (正投影) with selectable filter preview.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DocumentCropScreen(
    sourceBitmap: Bitmap,
    openCvReady: Boolean,
    onCancel: () -> Unit,
    onConfirmFlatBitmap: (Bitmap) -> Unit
) {
    val scope = rememberCoroutineScope()
    var corners by remember {
        mutableStateOf(
            listOf(
                NormPoint(0.08f, 0.08f),
                NormPoint(0.92f, 0.08f),
                NormPoint(0.92f, 0.92f),
                NormPoint(0.08f, 0.92f)
            )
        )
    }
    var isDetecting by remember { mutableStateOf(true) }
    var isWarping by remember { mutableStateOf(false) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var filterMode by remember { mutableStateOf(ScanFilterMode.ENHANCED_COLOR) }

    LaunchedEffect(sourceBitmap) {
        isDetecting = true
        corners = withContext(Dispatchers.Default) {
            DocumentScannerEngine.detectDocumentCorners(sourceBitmap, openCvReady)
        }
        isDetecting = false
    }

    fun runWarp(mode: ScanFilterMode) {
        scope.launch {
            isWarping = true
            val result = withContext(Dispatchers.Default) {
                DocumentScannerEngine.warpDocumentToFlat(sourceBitmap, corners, mode, openCvReady)
            }
            previewBitmap = result
            isWarping = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(if (previewBitmap == null) "拖动四角对齐纸张边缘" else "正投影效果预览")
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.Close, contentDescription = "取消")
                    }
                },
                actions = {
                    if (previewBitmap == null) {
                        IconButton(onClick = {
                            scope.launch {
                                isDetecting = true
                                corners = withContext(Dispatchers.Default) {
                                    DocumentScannerEngine.detectDocumentCorners(sourceBitmap, openCvReady)
                                }
                                isDetecting = false
                            }
                        }) {
                            Icon(Icons.Default.Refresh, contentDescription = "重新自动识别边缘")
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(Color(0xFF111827))
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (previewBitmap == null) {
                    CornerAdjustmentCanvas(
                        bitmap = sourceBitmap,
                        corners = corners,
                        onCornersChanged = { corners = it }
                    )
                } else {
                    Image(
                        bitmap = previewBitmap!!.asImageBitmap(),
                        contentDescription = "正投影预览",
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        contentScale = ContentScale.Fit
                    )
                }

                if (isDetecting || isWarping) {
                    CircularProgressIndicator(color = Color.White)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
                    .padding(16.dp)
            ) {
                if (previewBitmap != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ScanFilterMode.entries.forEach { mode ->
                            FilterChip(
                                selected = filterMode == mode,
                                onClick = {
                                    filterMode = mode
                                    runWarp(mode)
                                },
                                label = { Text(mode.label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = { previewBitmap = null },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Crop, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("重调四角")
                        }
                        Button(
                            onClick = { previewBitmap?.let(onConfirmFlatBitmap) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("保存报告")
                        }
                    }
                } else {
                    Text(
                        text = "提示：程序已自动识别纸张四角，拖动圆点可精确微调。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { runWarp(filterMode) },
                        enabled = !isDetecting && !isWarping,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Crop, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("自动拉平为正投影")
                    }
                }
            }
        }
    }
}

@Composable
private fun CornerAdjustmentCanvas(
    bitmap: Bitmap,
    corners: List<NormPoint>,
    onCornersChanged: (List<NormPoint>) -> Unit
) {
    var boxSize by remember { mutableStateOf(IntSize.Zero) }
    var activeIndex by remember { mutableIntStateOf(-1) }
    var currentCorners by remember(corners) { mutableStateOf(corners) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { boxSize = it }
    ) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = "待矫正照片",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit
        )

        if (boxSize.width > 0 && boxSize.height > 0) {
            val scale = min(
                boxSize.width.toFloat() / bitmap.width.toFloat(),
                boxSize.height.toFloat() / bitmap.height.toFloat()
            )
            val drawnW = bitmap.width * scale
            val drawnH = bitmap.height * scale
            val offsetX = (boxSize.width - drawnW) / 2f
            val offsetY = (boxSize.height - drawnH) / 2f

            fun toScreen(pt: NormPoint) = Offset(
                offsetX + pt.x * drawnW,
                offsetY + pt.y * drawnH
            )

            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(boxSize, drawnW, drawnH) {
                        detectDragGestures(
                            onDragStart = { start ->
                                var bestIdx = -1
                                var bestDist = Float.MAX_VALUE
                                currentCorners.forEachIndexed { idx, pt ->
                                    val screenPt = toScreen(pt)
                                    val d = hypot(start.x - screenPt.x, start.y - screenPt.y)
                                    if (d < bestDist && d < 120f) {
                                        bestDist = d
                                        bestIdx = idx
                                    }
                                }
                                activeIndex = bestIdx
                            },
                            onDragEnd = {
                                activeIndex = -1
                                onCornersChanged(currentCorners)
                            },
                            onDragCancel = {
                                activeIndex = -1
                                onCornersChanged(currentCorners)
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (activeIndex in 0..3 && drawnW > 0f && drawnH > 0f) {
                                    val old = currentCorners[activeIndex]
                                    val nx = (old.x + dragAmount.x / drawnW).coerceIn(0.01f, 0.99f)
                                    val ny = (old.y + dragAmount.y / drawnH).coerceIn(0.01f, 0.99f)
                                    val updated = currentCorners.toMutableList()
                                    updated[activeIndex] = NormPoint(nx, ny)
                                    currentCorners = updated
                                    onCornersChanged(updated)
                                }
                            }
                        )
                    }
            ) {
                val pts = currentCorners.map { toScreen(it) }
                if (pts.size == 4) {
                    val path = Path().apply {
                        moveTo(pts[0].x, pts[0].y)
                        lineTo(pts[1].x, pts[1].y)
                        lineTo(pts[2].x, pts[2].y)
                        lineTo(pts[3].x, pts[3].y)
                        close()
                    }
                    drawPath(path, color = Color(0x3306B6D4))
                    drawPath(path, color = Color(0xFF22D3EE), style = Stroke(width = 6f))

                    pts.forEachIndexed { idx, pt ->
                        val radius = if (idx == activeIndex) 28f else 22f
                        drawCircle(color = Color.White, radius = radius + 4f, center = pt)
                        drawCircle(color = Color(0xFF0E7490), radius = radius, center = pt)
                    }
                }
            }
        }
    }
}
