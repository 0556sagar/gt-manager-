package gt.manager

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ToolDialogHost(
    toolName: String,
    context: Context,
    onDismiss: () -> Unit,
    onOpenPath: (String) -> Unit
) {
    when (toolName) {
        "Terminal" -> TerminalDialog(context, onDismiss)
        "Apps" -> AppsDialog(context, onDismiss)
        "Scripts" -> ScriptsDialog(context, onDismiss)
        "Recycle bin" -> RecycleBinDialog(context, onDismiss, onOpenPath)
        "Signing keys" -> SigningKeysDialog(context, onDismiss)
        "Bookmarks" -> BookmarksDialog(onDismiss, onOpenPath)
        else -> onDismiss()
    }
}

@Composable
fun TerminalDialog(context: Context, onDismiss: () -> Unit) {
    var command by remember { mutableStateOf("id") }
    var output by remember { mutableStateOf("GT Manager Terminal Ready\nRoot: ${RootShell.isRootAvailable()}\n") }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Root Terminal", color = TextPrimary) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier.fillMaxWidth().height(180.dp)
                        .clip(RoundedCornerShape(12.dp)).background(Color(0xFF0A0C12)).padding(8.dp)
                ) {
                    LazyColumn {
                        item {
                            Text(output, color = Color(0xFFA4D65E), fontFamily = FontFamily.Monospace, fontSize = 12.sp)
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = command,
                    onValueChange = { command = it },
                    label = { Text("Command") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                scope.launch(Dispatchers.IO) {
                    val res = RootShell.exec(command, true)
                    withContext(Dispatchers.Main) {
                        output += "\n$ $command\n$res\n"
                    }
                }
            }) { Text("Run") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun AppsDialog(context: Context, onDismiss: () -> Unit) {
    val apps = remember { FileRepository.getInstalledApps(context) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Installed Apps (${apps.size})", color = TextPrimary) },
        text = {
            LazyColumn(modifier = Modifier.height(320.dp)) {
                items(apps) { app ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable {
                            val intent = context.packageManager.getLaunchIntentForPackage(app.packageName)
                            if (intent != null) context.startActivity(intent)
                        }.padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Android, contentDescription = null, tint = AccentBlue)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(app.label, color = TextPrimary, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                            Text(app.packageName, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun ScriptsDialog(context: Context, onDismiss: () -> Unit) {
    val scriptDir = File(FileRepository.defaultStoragePath, "GT_Scripts").apply { mkdirs() }
    var scripts by remember { mutableStateOf(scriptDir.listFiles()?.toList() ?: emptyList()) }
    var newName by remember { mutableStateOf("") }
    var newCode by remember { mutableStateOf("echo 'Hello GT Manager'") }
    var lastOut by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Shell Scripts", color = TextPrimary) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("script.sh") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                    TextButton(onClick = {
                        if (newName.isNotBlank()) {
                            val f = File(scriptDir, if (newName.endsWith(".sh")) newName else "$newName.sh")
                            f.writeText(newCode)
                            scripts = scriptDir.listFiles()?.toList() ?: emptyList()
                            newName = ""
                        }
                    }) { Text("Save") }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = newCode,
                    onValueChange = { newCode = it },
                    label = { Text("Script content") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.height(130.dp)) {
                    items(scripts) { s ->
                        Row(
                            modifier = Modifier.fillMaxWidth().clickable {
                                lastOut = RootShell.exec("sh \"${s.absolutePath}\"", true)
                            }.padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, tint = Color(0xFFE8B95B))
                            Spacer(Modifier.width(8.dp))
                            Text(s.name, color = TextPrimary, modifier = Modifier.weight(1f))
                            Text("Run", color = AccentBlue, fontSize = 12.sp)
                        }
                    }
                }
                if (lastOut.isNotBlank()) {
                    Text(lastOut, color = Color(0xFFA4D65E), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun RecycleBinDialog(context: Context, onDismiss: () -> Unit, onOpenPath: (String) -> Unit) {
    var files by remember { mutableStateOf(FileRepository.recycleDir.listFiles()?.toList() ?: emptyList()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Recycle Bin (${files.size})", color = TextPrimary) },
        text = {
            if (files.isEmpty()) {
                Text("Recycle bin is empty.", color = TextSecondary)
            } else {
                LazyColumn(modifier = Modifier.height(240.dp)) {
                    items(files) { f ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFE07A5F))
                            Spacer(Modifier.width(8.dp))
                            Text(f.name, color = TextPrimary, modifier = Modifier.weight(1f), fontSize = 12.sp)
                            TextButton(onClick = {
                                FileRepository.restoreFromRecycle(f, FileRepository.defaultStoragePath)
                                files = FileRepository.recycleDir.listFiles()?.toList() ?: emptyList()
                            }) { Text("Restore") }
                            TextButton(onClick = {
                                f.deleteRecursively()
                                files = FileRepository.recycleDir.listFiles()?.toList() ?: emptyList()
                            }) { Text("Delete", color = Color(0xFFF06A4E)) }
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun SigningKeysDialog(context: Context, onDismiss: () -> Unit) {
    val keyDir = File(FileRepository.defaultStoragePath, "GT_Keys").apply { mkdirs() }
    var keys by remember { mutableStateOf(keyDir.listFiles()?.toList() ?: emptyList()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Signing Keys", color = TextPrimary) },
        text = {
            Column {
                Button(onClick = {
                    val keyFile = File(keyDir, "key_${System.currentTimeMillis()}.jks")
                    keyFile.writeText("GT-MANAGER-KEYSTORE-PLACEHOLDER")
                    keys = keyDir.listFiles()?.toList() ?: emptyList()
                }) { Text("Generate Key") }
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.height(180.dp)) {
                    items(keys) { k ->
                        Text(k.name, color = TextPrimary, modifier = Modifier.padding(vertical = 4.dp))
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}

@Composable
fun BookmarksDialog(onDismiss: () -> Unit, onOpenPath: (String) -> Unit) {
    val bookmarks = remember {
        listOf(
            "Internal Storage" to FileRepository.defaultStoragePath,
            "Download" to File(FileRepository.defaultStoragePath, "Download").absolutePath,
            "DCIM" to File(FileRepository.defaultStoragePath, "DCIM").absolutePath,
            "System Root" to "/"
        )
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceDark,
        title = { Text("Bookmarks", color = TextPrimary) },
        text = {
            Column {
                bookmarks.forEach { (label, path) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { onOpenPath(path) }.padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Bookmark, contentDescription = null, tint = AccentBlue)
                        Spacer(Modifier.width(8.dp))
                        Column {
                            Text(label, color = TextPrimary, fontWeight = FontWeight.Medium)
                            Text(path, color = TextSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } }
    )
}
