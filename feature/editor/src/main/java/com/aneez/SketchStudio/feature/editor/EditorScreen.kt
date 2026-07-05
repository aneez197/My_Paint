package com.aneez.SketchStudio.feature.editor

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.aneez.SketchStudio.core.commonui.components.BrushSettingsPanel
import com.aneez.SketchStudio.core.commonui.components.ColorPalettePicker
import com.aneez.SketchStudio.core.drawingengine.Tool
import com.aneez.SketchStudio.core.drawingengine.model.BrushProperties
import com.aneez.SketchStudio.core.drawingengine.model.ShapeType
import com.aneez.SketchStudio.core.drawingengine.ui.DrawingCanvas

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    projectId: String,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: EditorViewModel = hiltViewModel()
) {
    val context = LocalContext.current

    // Load project on start
    LaunchedEffect(projectId) {
        viewModel.loadProject(projectId)
    }

    val stateManager = viewModel.stateManager
    val projectName by viewModel.projectName.collectAsState()
    val currentTool by stateManager.currentTool.collectAsState()
    val activeBrush by stateManager.activeBrush.collectAsState()
    val activeShapeType by stateManager.activeShapeType.collectAsState()
    val selectedId by stateManager.selectedElementId.collectAsState()
    val canUndo by stateManager.history.canUndo.collectAsState()
    val canRedo by stateManager.history.canRedo.collectAsState()
    val layers by stateManager.history.layers.collectAsState()
    val activeLayerId by stateManager.activeLayerId.collectAsState()
    val isGridEnabled by stateManager.isGridEnabled.collectAsState()
    val isSnappingEnabled by stateManager.isSnappingEnabled.collectAsState()

    // UI state
    var showRenameDialog by remember { mutableStateOf(false) }
    var tempProjectName by remember { mutableStateOf("") }
    var showBrushPanel by remember { mutableStateOf(false) }
    var showLayersPanel by remember { mutableStateOf(false) }
    var showExportMenu by remember { mutableStateOf(false) }
    var showInsertDialog by remember { mutableStateOf(false) }
    var showTextInsertDialog by remember { mutableStateOf(false) }
    var newTextVal by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable {
                            tempProjectName = projectName
                            showRenameDialog = true
                        }
                    ) {
                        Text(
                            text = projectName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Rename",
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    // Grid & Snap Toggles
                    IconButton(onClick = { stateManager.setGridOptions(!isGridEnabled, 40f) }) {
                        Icon(
                            imageVector = Icons.Default.Apps,
                            contentDescription = "Toggle Grid",
                            tint = if (isGridEnabled) MaterialTheme.colorScheme.primary else LocalContentColor.current
                        )
                    }
                    IconButton(onClick = { stateManager.setSnappingEnabled(!isSnappingEnabled) }) {
                        Icon(
                            imageVector = Icons.Default.AlignHorizontalLeft,
                            contentDescription = "Toggle Snapping",
                            tint = if (isSnappingEnabled) MaterialTheme.colorScheme.primary else LocalContentColor.current
                        )
                    }

                    // Undo/Redo
                    IconButton(onClick = { stateManager.history.undo() }, enabled = canUndo) {
                        Icon(imageVector = Icons.Default.RestartAlt, contentDescription = "Undo")
                    }
                    IconButton(onClick = { stateManager.history.redo() }, enabled = canRedo) {
                        Icon(imageVector = Icons.Default.Cached, contentDescription = "Redo")
                    }

                    // Layer Panel Toggle
                    IconButton(onClick = { showLayersPanel = !showLayersPanel }) {
                        Icon(
                            imageVector = Icons.Default.LibraryBooks,
                            contentDescription = "Layers",
                            tint = if (showLayersPanel) MaterialTheme.colorScheme.primary else LocalContentColor.current
                        )
                    }

                    // Export Menu
                    IconButton(onClick = { showExportMenu = true }) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = "Export")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            )
        },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Main canvas
            DrawingCanvas(
                stateManager = stateManager,
                modifier = Modifier.fillMaxSize()
            )

            // Left floating selection modifications overlay
            if (currentTool == Tool.SELECT && selectedId != null) {
                SelectionActionToolbar(
                    onDuplicate = { stateManager.duplicateSelected() },
                    onDelete = { stateManager.deleteSelected() },
                    onToggleLock = { stateManager.toggleLockSelected() },
                    onRotate = { stateManager.rotateSelected(45f) }, // rotate by 45 deg
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(16.dp)
                )
            }

            // Expandable bottom panels
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Brush Config Panel (Draw/Shape Settings)
                AnimatedVisibility(
                    visible = showBrushPanel && (currentTool == Tool.DRAW || currentTool == Tool.SHAPE),
                    enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                    exit = slideOutVertically(targetOffsetY = { it }) + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .background(
                                color = MaterialTheme.colorScheme.surface,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .padding(12.dp)
                            .fillMaxWidth()
                    ) {
                        BrushSettingsPanel(
                            properties = activeBrush,
                            onPropertiesChanged = { stateManager.setBrushProperties(it) }
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        ColorPalettePicker(
                            selectedColor = activeBrush.color,
                            onColorSelected = { stateManager.setBrushProperties(activeBrush.copy(color = it)) }
                        )

                        // Shape selector if Tool == SHAPE
                        if (currentTool == Tool.SHAPE) {
                            Text(
                                text = "Select Shape",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                ShapeType.values().forEach { type ->
                                    val isSelectedShape = activeShapeType == type
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelectedShape) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant)
                                            .clickable { stateManager.setShapeType(type) }
                                            .padding(vertical = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = type.name.take(3),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelectedShape) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Floating Bottom Toolbar
                EditorBottomToolbar(
                    selectedTool = currentTool,
                    onToolSelected = { tool ->
                        stateManager.setTool(tool)
                        if (tool == Tool.DRAW || tool == Tool.SHAPE) {
                            showBrushPanel = true
                        } else if (tool == Tool.TEXT) {
                            showTextInsertDialog = true
                        }
                    },
                    onInsertClick = { showInsertDialog = true }
                )
            }

            // Right Slide-out Layers Panel
            AnimatedVisibility(
                visible = showLayersPanel,
                enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
                exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .width(260.dp)
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                LayersSidebarPanel(
                    layers = layers,
                    activeLayerId = activeLayerId,
                    onSelectLayer = { stateManager.setActiveLayer(it) },
                    onAddLayer = { stateManager.addNewLayer("Layer ${layers.size + 1}") },
                    onDeleteLayer = { stateManager.deleteLayer(it) },
                    onToggleVisibility = { stateManager.toggleLayerVisibility(it) },
                    onToggleLock = { stateManager.toggleLayerLock(it) },
                    onAlphaChange = { id, a -> stateManager.updateLayerAlpha(id, a) }
                )
            }
        }
    }

    // Rename Dialog
    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Project") },
            text = {
                OutlinedTextField(
                    value = tempProjectName,
                    onValueChange = { tempProjectName = it },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.renameProject(tempProjectName)
                        showRenameDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Insert Picker Dialog (Images & Stickers)
    if (showInsertDialog) {
        AlertDialog(
            onDismissRequest = { showInsertDialog = false },
            title = { Text("Insert Asset") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Select a sticker to drop onto the center of the board:")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        listOf("smile", "heart", "star", "like").forEach { stickerId ->
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(Color.Gray.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        stateManager.insertSticker(stickerId, 200f, 200f)
                                        showInsertDialog = false
                                    }
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = when (stickerId) {
                                        "smile" -> "😊"
                                        "heart" -> "❤️"
                                        "star" -> "⭐"
                                        else -> "👍"
                                    },
                                    fontSize = 24.sp
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showInsertDialog = false }) { Text("Close") }
            }
        )
    }

    // Text Insert Dialog
    if (showTextInsertDialog) {
        AlertDialog(
            onDismissRequest = { showTextInsertDialog = false },
            title = { Text("Insert Text") },
            text = {
                OutlinedTextField(
                    value = newTextVal,
                    onValueChange = { newTextVal = it },
                    label = { Text("Type text") }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newTextVal.isNotBlank()) {
                            stateManager.insertText(newTextVal, 200f, 200f)
                            newTextVal = ""
                        }
                        showTextInsertDialog = false
                        stateManager.setTool(Tool.SELECT)
                    }
                ) {
                    Text("Insert")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTextInsertDialog = false }) { Text("Cancel") }
            }
        )
    }

    // Export Sharing Dropdown
    if (showExportMenu) {
        DropdownMenu(
            expanded = showExportMenu,
            onDismissRequest = { showExportMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text("Export to PNG (Image)") },
                onClick = {
                    viewModel.shareAsPng(context)
                    showExportMenu = false
                }
            )
            DropdownMenuItem(
                text = { Text("Export to PDF (Document)") },
                onClick = {
                    viewModel.shareAsPdf(context)
                    showExportMenu = false
                }
            )
            DropdownMenuItem(
                text = { Text("Export to SVG (Vector)") },
                onClick = {
                    viewModel.shareAsSvg(context)
                    showExportMenu = false
                }
            )
            DropdownMenuItem(
                text = { Text("Backup project (.json)") },
                onClick = {
                    viewModel.shareAsJson(context)
                    showExportMenu = false
                }
            )
        }
    }
}

/**
 * Floating Selection actions (Duplicate, delete, rotate, lock).
 */
@Composable
fun SelectionActionToolbar(
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onToggleLock: () -> Unit,
    onRotate: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            IconButton(onClick = onRotate) {
                Icon(imageVector = Icons.Default.Refresh, contentDescription = "Rotate")
            }
            IconButton(onClick = onDuplicate) {
                Icon(imageVector = Icons.Default.FileCopy, contentDescription = "Duplicate")
            }
            IconButton(onClick = onToggleLock) {
                Icon(imageVector = Icons.Default.Lock, contentDescription = "Lock")
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

/**
 * Bottom Navigation row for tools selection.
 */
@Composable
fun EditorBottomToolbar(
    selectedTool: Tool,
    onToolSelected: (Tool) -> Unit,
    onInsertClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            ToolButton(
                tool = Tool.DRAW,
                isSelected = selectedTool == Tool.DRAW,
                icon = Icons.Default.Edit,
                label = "Draw",
                onClick = { onToolSelected(Tool.DRAW) }
            )
            ToolButton(
                tool = Tool.SHAPE,
                isSelected = selectedTool == Tool.SHAPE,
                icon = Icons.Default.CropSquare,
                label = "Shape",
                onClick = { onToolSelected(Tool.SHAPE) }
            )
            ToolButton(
                tool = Tool.SELECT,
                isSelected = selectedTool == Tool.SELECT,
                icon = Icons.Default.PanTool,
                label = "Select",
                onClick = { onToolSelected(Tool.SELECT) }
            )
            ToolButton(
                tool = Tool.TEXT,
                isSelected = selectedTool == Tool.TEXT,
                icon = Icons.Default.TextFields,
                label = "Text",
                onClick = { onToolSelected(Tool.TEXT) }
            )
            ToolButton(
                tool = Tool.ERASE,
                isSelected = selectedTool == Tool.ERASE,
                icon = Icons.Default.Clear,
                label = "Erase",
                onClick = { onToolSelected(Tool.ERASE) }
            )

            // Insert Asset Button
            IconButton(onClick = onInsertClick) {
                Icon(imageVector = Icons.Default.Image, contentDescription = "Insert Sticker/Image")
            }
        }
    }
}

@Composable
fun ToolButton(
    tool: Tool,
    isSelected: Boolean,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    val color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val bg = if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent

    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .clickable { onClick() }
            .padding(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(imageVector = icon, contentDescription = label, tint = color)
            Text(text = label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

/**
 * Z-ordered Layers editing sidebar.
 */
@Composable
fun LayersSidebarPanel(
    layers: List<com.aneez.SketchStudio.core.drawingengine.model.Layer>,
    activeLayerId: String,
    onSelectLayer: (String) -> Unit,
    onAddLayer: () -> Unit,
    onDeleteLayer: (String) -> Unit,
    onToggleVisibility: (String) -> Unit,
    onToggleLock: (String) -> Unit,
    onAlphaChange: (String, Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "Layers", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = onAddLayer) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Add Layer")
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            layers.asReversed().forEach { layer ->
                val isActive = layer.id == activeLayerId
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectLayer(layer.id) },
                    colors = CardDefaults.cardColors(
                        containerColor = if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surface
                    ),
                    border = if (isActive) {
                        RowDefaults.cardBorder(true)
                    } else null
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = layer.name,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal,
                                fontSize = 14.sp
                            )
                            Row {
                                IconButton(onClick = { onToggleVisibility(layer.id) }) {
                                    Icon(
                                        imageVector = if (layer.isVisible) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                        contentDescription = "Visibility",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                IconButton(onClick = { onToggleLock(layer.id) }) {
                                    Icon(
                                        imageVector = if (layer.isLocked) Icons.Default.Lock else Icons.Default.LockOpen,
                                      /*  painter = painterResource(
                                            id = if (layer.isLocked) {
                                                R.drawable.ic_lock
                                            } else {
                                                R.drawable.ic_lock_open
                                            }
                                        ),*/
                                        contentDescription = "Lock",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                if (layers.size > 1) {
                                    IconButton(onClick = { onDeleteLayer(layer.id) }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Delete",
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                        // Alpha Slider per layer
                        Slider(
                            value = layer.alpha,
                            onValueChange = { onAlphaChange(layer.id, it) },
                            valueRange = 0f..1f,
                            modifier = Modifier.height(16.dp)
                        )
                    }
                }
            }
        }
    }
}

object RowDefaults {
    @Composable
    fun cardBorder(isActive: Boolean) = androidx.compose.foundation.BorderStroke(
        width = 2.dp,
        color = MaterialTheme.colorScheme.primary
    )
}
