package com.example.ultimatepaint

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import android.graphics.Paint as AndroidPaint
import android.graphics.Typeface
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min

private enum class PaintTool { PENCIL, BRUSH, ERASER, LINE, RECTANGLE, OVAL, TEXT }

private data class Mark(
    val tool: PaintTool,
    val points: List<Offset>,
    val color: Color,
    val width: Float,
    val text: String = ""
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { UltimatePaintApp() }
    }
}

@Composable
private fun UltimatePaintApp() {
    var tool by remember { mutableStateOf(PaintTool.PENCIL) }
    var color by remember { mutableStateOf(Color.Black) }
    var strokeWidth by remember { mutableFloatStateOf(5f) }
    var marks by remember { mutableStateOf(listOf<Mark>()) }
    var redo by remember { mutableStateOf(listOf<Mark>()) }
    var activePoints by remember { mutableStateOf(listOf<Offset>()) }
    var showHelp by remember { mutableStateOf(false) }
    var menuVisible by remember { mutableStateOf(true) }
    var showTextDialog by remember { mutableStateOf(false) }
    var pendingText by remember { mutableStateOf("") }
    var textPosition by remember { mutableStateOf(Offset.Zero) }

    val palette = listOf(
        Color.Black, Color.White, Color.Red, Color(0xFFFF9800),
        Color.Yellow, Color.Green, Color.Cyan, Color.Blue,
        Color.Magenta, Color(0xFF795548), Color.Gray, Color(0xFF9C27B0)
    )

    MaterialTheme {
        Box(Modifier.fillMaxSize().background(Color(0xFFECEFF1))) {
          Column(Modifier.fillMaxSize()) {
            if (menuVisible) {
              Row(
                  Modifier.fillMaxWidth().background(Color(0xFF263238)).padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically
              ) {
                  Text("Painto", color = Color.White, fontSize = 18.sp,
                      modifier = Modifier.weight(1f))
                  TextButton(onClick = {
                      if (marks.isNotEmpty()) {
                          redo = redo + marks.last()
                          marks = marks.dropLast(1)
                      }
                  }, enabled = marks.isNotEmpty()) { Text("Undo", color = Color.White) }
                  TextButton(onClick = {
                      if (redo.isNotEmpty()) {
                          marks = marks + redo.last()
                      }
                  }, enabled = redo.isNotEmpty()) { Text("Redo", color = Color.White) }
                  TextButton(onClick = { showHelp = true }) { Text("Help", color = Color.White) }
              }

            LazyRow(
                Modifier.fillMaxWidth().background(Color(0xFF37474F)).padding(6.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(PaintTool.entries) { item ->
                    FilterChip(
                        selected = tool == item,
                        onClick = { tool = item },
                        label = { Text(item.name.lowercase().replaceFirstChar { it.uppercase() }) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFF80CBC4),
                            labelColor = Color.White,
                            selectedLabelColor = Color.Black
                        )
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth().background(Color(0xFF455A64)).padding(horizontal = 12.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Size", color = Color.White)
                Slider(
                    value = strokeWidth, onValueChange = { strokeWidth = it },
                    valueRange = 1f..40f, modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                )
                Text("${strokeWidth.toInt()} px", color = Color.White)
            }

            LazyRow(
                Modifier.fillMaxWidth().background(Color(0xFFCFD8DC)).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(palette) { swatch ->
                    Surface(
                        onClick = { color = swatch },
                        shape = RoundedCornerShape(50),
                        border = if (color == swatch) ButtonDefaults.outlinedButtonBorder else null,
                        modifier = Modifier.size(30.dp),
                        color = swatch
                    ) {}
                }
                item {
                    TextButton(onClick = { color = Color(0xFF1565C0) }) {
                        Text("Custom*")
                    }
                }
                item {
                    TextButton(onClick = { marks = emptyList(); redo = emptyList() }) {
                        Text("Clear")
                    }
                }
            }

            } // end hideable tool menu

            Box(
                Modifier.fillMaxSize().padding(if (menuVisible) 10.dp else 0.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(
                    Modifier.fillMaxSize()
                        .background(Color.White)
                        .pointerInput(tool) {
                            detectTapGestures(onTap = { position ->
                                if (tool == PaintTool.TEXT) {
                                    textPosition = position
                                    pendingText = ""
                                    showTextDialog = true
                                }
                            })
                        }
                        .pointerInput(tool, color, strokeWidth, marks) {
                            detectDragGestures(
                                onDragStart = { start ->
                                    activePoints = listOf(start)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    activePoints = activePoints + change.position
                                },
                                onDragEnd = {
                                    if (activePoints.isNotEmpty()) {
                                        marks = marks + Mark(
                                            tool, activePoints,
                                            if (tool == PaintTool.ERASER) Color.White else color,
                                            if (tool == PaintTool.BRUSH) strokeWidth * 2f else strokeWidth
                                        )
                                        redo = emptyList()
                                    }
                                    activePoints = emptyList()
                                }
                            )
                        }
                ) {
                    val all = marks + if (activePoints.isNotEmpty())
                        listOf(Mark(tool, activePoints, if (tool == PaintTool.ERASER) Color.White else color,
                            if (tool == PaintTool.BRUSH) strokeWidth * 2f else strokeWidth)) else emptyList()

                    all.forEach { mark ->
                        if (mark.points.isEmpty()) return@forEach
                        val first = mark.points.first()
                        val last = mark.points.last()
                        val paintColor = mark.color
                        when (mark.tool) {
                            PaintTool.LINE -> drawLine(paintColor, first, last, mark.width, cap = StrokeCap.Round)
                            PaintTool.RECTANGLE -> {
                                val left = min(first.x, last.x)
                                val top = min(first.y, last.y)
                                drawRect(paintColor, Offset(left, top),
                                    Size(kotlin.math.abs(last.x-first.x), kotlin.math.abs(last.y-first.y)),
                                    style = Stroke(mark.width))
                            }
                            PaintTool.TEXT -> {
                                drawIntoCanvas { canvas ->
                                    val paint = AndroidPaint().apply {
                                        this.color = paintColor.toArgb()
                                        textSize = mark.width.coerceAtLeast(1f) * 4f
                                        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                                        isAntiAlias = true
                                    }
                                    canvas.nativeCanvas.drawText(mark.text, first.x, first.y, paint)
                                }
                            }
                            PaintTool.OVAL -> {
                                val left = min(first.x, last.x)
                                val top = min(first.y, last.y)
                                drawOval(paintColor, Offset(left, top),
                                    Size(kotlin.math.abs(last.x-first.x), kotlin.math.abs(last.y-first.y)),
                                    style = Stroke(mark.width))
                            }
                            else -> {
                                val path = Path().apply {
                                    moveTo(first.x, first.y)
                                    mark.points.drop(1).forEach { lineTo(it.x, it.y) }
                                }
                                drawPath(path, paintColor, style = Stroke(mark.width, cap = StrokeCap.Round))
                            }
                        }
                    }
                }
            }
          }

          FilledTonalButton(
              onClick = { menuVisible = !menuVisible },
              modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
              contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
          ) {
              Text(if (menuVisible) "Hide menu" else "Show menu")
          }
        }

        if (showTextDialog) {
            AlertDialog(
                onDismissRequest = { showTextDialog = false },
                title = { Text("Add text") },
                text = {
                    OutlinedTextField(
                        value = pendingText,
                        onValueChange = { pendingText = it },
                        label = { Text("Text to place on canvas") },
                        placeholder = { Text("Type something…") },
                        singleLine = false
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (pendingText.isNotBlank()) {
                            marks = marks + Mark(
                                PaintTool.TEXT,
                                listOf(textPosition),
                                color,
                                strokeWidth * 4f,
                                pendingText
                            )
                            redo = emptyList()
                        }
                        showTextDialog = false
                    }) { Text("Add") }
                },
                dismissButton = {
                    TextButton(onClick = { showTextDialog = false }) { Text("Cancel") }
                }
            )
        }

        if (showHelp) {
            AlertDialog(
                onDismissRequest = { showHelp = false },
                confirmButton = { TextButton(onClick = { showHelp = false }) { Text("Got it") } },
                title = { Text("Getting started") },
                text = { Text("Choose a tool, select a color, adjust the size, then draw on the white canvas. Undo and Redo are in the top bar. This starter build includes freehand pencil/brush/eraser, basic line/rectangle/oval tools, and a text tool. Select Text, tap the canvas, enter your words, and press Add.") }
            )
        }
    }
}
