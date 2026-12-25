package gt.manager

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ExplorerAppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var leftPath by remember { mutableStateOf(FileRepository.defaultStoragePath) }
    var rightPath by remember { mutableStateOf(FileRepository.defaultStoragePath) }
    var activePane by remember { mutableStateOf(1) } // 0 = left, 1 = right
    var isDualPane by remember { mutableStateOf(true) }
    var isRootMode by remember { mutableStateOf(false) }

    var leftNodes by remember { mutableStateOf<List<FileNode>>(emptyList()) }
    var rightNodes by remember { mutableStateOf<List<FileNode>>(emptyList()) }

    var storageStats by remember { mutableStateOf(StorageStats(0, 0, 0, 0, 0, 0, 0)) }
    var showSheet by remember { mutableStateOf(false) }
    var showNewDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    var selectedTool by remember { mutableStateOf<String?>(null) }
    var activeColorAccent by remember { mutableStateOf(AccentBlue) }

    fun refresh(paths: Boolean = true) {
        scope.launch(Dispatchers.IO) {
            val stats = FileRepository.getStorageStats()
            val lList = if (paths) FileRepository.listFiles(leftPath) else leftNodes
            val rList = if (paths) FileRepository.listFiles(rightPath) else rightNodes
            withContext(Dispatchers.Main) {
                storageStats = stats
                leftNodes = lList
                rightNodes = rList
            }
        }
    }

    LaunchedEffect(leftPath, rightPath, isRootMode) {
        refresh(true)
    }

    Box(modifier = Modifier.fillMaxSize().background(BgDark)) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFF232838)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.GridView, contentDescription = null, tint = AccentBlue)
                }
                Spacer(Modifier.width(10.dp))
                Text("Storage", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { refresh(true) }) {
                    Icon(Icons.Default.FilterList, contentDescription = null, tint = TextPrimary)
                }
                IconButton(onClick = { showSheet = true }) {
                    Icon(Icons.Default.Search, contentDescription = null, tint = TextPrimary)
                }
                IconButton(onClick = { showSheet = true }) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = TextPrimary)
                }
            }

            // Storage Summary Card
            StorageHeaderCard(stats = storageStats)

            Spacer(Modifier.height(10.dp))

            // Dual Pane Area
            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                FilePaneView(
                    modifier = Modifier.weight(1f),
                    title = if (isRootMode) "/" else "Storage",
                    currentPath = leftPath,
                    nodes = leftNodes,
                    isActive = activePane == 0 && isDualPane,
                    onActivate = { activePane = 0 },
                    onFolderClick = { node ->
                        activePane = 0
                        if (node.isDirectory) leftPath = node.path
                    },
                    onUpClick = {
                        val parent = File(leftPath).parent
                        if (parent != null) leftPath = parent
                    },
                    onLongClick = { node ->
                        if (FileRepository.moveToRecycle(node)) refresh(true)
                    }
                )

                if (isDualPane) {
                    Box(
                        modifier = Modifier.width(6.dp).fillMaxHeight().padding(vertical = 40.dp)
                            .clip(RoundedCornerShape(4.dp)).background(Color(0xFF2C3244))
                    )
                    FilePaneView(
                        modifier = Modifier.weight(1f),
                        title = if (isRootMode) "/" else "Storage",
                        currentPath = rightPath,
                        nodes = rightNodes,
                        isActive = activePane == 1,
                        onActivate = { activePane = 1 },
                        onFolderClick = { node ->
                            activePane = 1
                            if (node.isDirectory) rightPath = node.path
                        },
                        onUpClick = {
                            val parent = File(rightPath).parent
                            if (parent != null) rightPath = parent
                        },
                        onLongClick = { node ->
                            if (FileRepository.moveToRecycle(node)) refresh(true)
                        }
                    )
                }
            }

            // Bottom Action Bar
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = {
                    val cur = if (activePane == 0) leftPath else rightPath
                    val parent = File(cur).parent
                    if (parent != null) {
                        if (activePane == 0) leftPath = parent else rightPath = parent
                    }
                }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = TextPrimary)
                }
                IconButton(onClick = { showSheet = true }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = null, tint = TextPrimary)
                }

                Button(
                    onClick = { showNewDialog = true },
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = activeColorAccent, contentColor = BgDark),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("New", fontWeight = FontWeight.Bold)
                }

                IconButton(onClick = { isDualPane = !isDualPane }) {
                    Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = TextPrimary)
                }

                Box {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(Icons.Default.MoreHoriz, contentDescription = null, tint = TextPrimary)
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Toggle System Root (${if (isRootMode) "/" else "Storage"})") },
                            onClick = {
                                showMoreMenu = false
                                isRootMode = !isRootMode
                                val target = if (isRootMode) "/" else FileRepository.defaultStoragePath
                                leftPath = target
                                rightPath = target
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Open Quick Drawer") },
                            onClick = {
                                showMoreMenu = false
                                showSheet = true
                            }
                        )
                    }
                }
            }
        }

        // Screenshot 2 Modal Sheet
        if (showSheet) {
            QuickStorageSheet(
                stats = storageStats,
                currentAccent = activeColorAccent,
                onAccentChange = { activeColorAccent = it },
                onDismiss = { showSheet = false },
                onNavigateRoot = {
                    isRootMode = true
                    leftPath = "/"
                    rightPath = "/"
                    showSheet = false
                },
                onQuickFolder = { folderName ->
                    val target = File(FileRepository.defaultStoragePath, folderName).absolutePath
                    leftPath = target
                    rightPath = target
                    showSheet = false
                },
                onOpenTool = { tool ->
                    selectedTool = tool
                    showSheet = false
                }
            )
        }

        // New Folder Dialog
        if (showNewDialog) {
            var folderName by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showNewDialog = false },
                containerColor = SurfaceDark,
                title = { Text("New Folder", color = TextPrimary) },
                text = {
                    OutlinedTextField(
                        value = folderName,
                        onValueChange = { folderName = it },
                        label = { Text("Folder name") },
                        singleLine = true
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        if (folderName.isNotBlank()) {
                            val base = if (activePane == 0) leftPath else rightPath
                            val newDir = File(base, folderName)
                            if (!newDir.exists()) newDir.mkdirs()
                            showNewDialog = false
                            refresh(true)
                        }
                    }) { Text("Create") }
                },
                dismissButton = {
                    TextButton(onClick = { showNewDialog = false }) { Text("Cancel") }
                }
            )
        }

        // Tool Screens / Dialogs
        selectedTool?.let { tool ->
            ToolDialogHost(
                toolName = tool,
                context = context,
                onDismiss = { selectedTool = null; refresh(true) },
                onOpenPath = { path ->
                    leftPath = path
                    rightPath = path
                    selectedTool = null
                }
            )
        }
    }
}

@Composable
fun StorageHeaderCard(stats: StorageStats) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SurfaceDark),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Storage", color = AccentBlue, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Text("${FileRepository.formatBytes(stats.freeBytes)} free", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF2A2F3E))
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth((stats.usedPercent / 100f).coerceIn(0.05f, 1f))
                        .fillMaxHeight()
                        .background(AccentBlue)
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LegendDot("Video", Color(0xFFF06A4E))
                LegendDot("Photos", Color(0xFF8A5CF5))
                LegendDot("Music", Color(0xFFD9468F))
                LegendDot("Other", Color(0xFF7C90B8))
            }
        }
    }
}

@Composable
fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(5.dp))
        Text(label, color = TextPrimary, fontSize = 12.sp)
    }
}

@Composable
fun FilePaneView(
    modifier: Modifier,
    title: String,
    currentPath: String,
    nodes: List<FileNode>,
    isActive: Boolean,
    onActivate: () -> Unit,
    onFolderClick: (FileNode) -> Unit,
    onUpClick: () -> Unit,
    onLongClick: (FileNode) -> Unit
) {
    val dirCount = nodes.count { it.isDirectory }
    val fileCount = nodes.size - dirCount

    Column(
        modifier = modifier
            .fillMaxHeight()
            .clip(RoundedCornerShape(22.dp))
            .background(Color(0xFF151822))
            .border(
                width = if (isActive) 1.5.dp else 0.dp,
                color = if (isActive) AccentBlue else Color.Transparent,
                shape = RoundedCornerShape(22.dp)
            )
            .clickable { onActivate() }
            .padding(8.dp)
    ) {
        // Top Pill
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                .background(if (isActive) AccentBlue else Color(0xFF262B3B))
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.ArrowUpward,
                contentDescription = null,
                tint = if (isActive) BgDark else TextPrimary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                title,
                color = if (isActive) BgDark else TextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(6.dp))
        Text("$dirCount folders, $fileCount files", color = TextSecondary, fontSize = 11.sp)
        Spacer(Modifier.height(6.dp))

        // Up Row
        Row(
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF202534))
                .clickable { onUpClick() }
                .padding(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(30.dp).clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF2D3347)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ArrowUpward, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text("..", color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                Text(File(currentPath).parent ?: "root", color = TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Spacer(Modifier.height(6.dp))

        // Folder/File List
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(nodes, key = { it.path }) { node ->
                Row(
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onFolderClick(node) }
                        .padding(vertical = 6.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(34.dp).clip(RoundedCornerShape(8.dp))
                            .background(folderTint(node)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (node.isDirectory) Icons.Default.Folder else Icons.Default.InsertDriveFile,
                            contentDescription = null,
                            tint = Color(0xFF181B24),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            node.name,
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            node.formattedDate,
                            color = TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
    }
}

fun folderTint(node: FileNode): Color {
    if (!node.isDirectory) return Color(0xFF7C90B8)
    val n = node.name.lowercase()
    return when {
        n == "android" || n == "backups" -> Color(0xFF5BBF88)
        n == "dcim" -> Color(0xFF8E6FE8)
        n == "movies" -> Color(0xFFE07A5F)
        n == "music" -> Color(0xFFD9468F)
        n == "pictures" -> Color(0xFF4EC5C1)
        else -> Color(0xFFE8B95B)
    }
}
