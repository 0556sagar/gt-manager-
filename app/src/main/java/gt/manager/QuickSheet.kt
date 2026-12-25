package gt.manager

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun QuickStorageSheet(
    stats: StorageStats,
    currentAccent: Color,
    onAccentChange: (Color) -> Unit,
    onDismiss: () -> Unit,
    onNavigateRoot: () -> Unit,
    onQuickFolder: (String) -> Unit,
    onOpenTool: (String) -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xAA000000)).padding(top = 28.dp, start = 8.dp, end = 8.dp, bottom = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
                .clip(RoundedCornerShape(28.dp))
                .background(Color(0xFF1B1F2C))
                .padding(16.dp)
        ) {
            // Top header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Smartphone, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Storage", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.width(4.dp))
                Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(AccentBlue))
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = TextPrimary)
                }
            }

            Spacer(Modifier.height(8.dp))

            // Hero Storage card
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF282F45)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            FileRepository.formatBytes(stats.freeBytes),
                            color = Color.White,
                            fontSize = 28.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("free", color = Color.White, fontSize = 15.sp, modifier = Modifier.padding(bottom = 4.dp))
                    }
                    Spacer(Modifier.height(4.dp))
                    Text("${stats.usedPercent}% of ${FileRepository.formatBytes(stats.totalBytes)} used", color = Color(0xFFCBD2EC), fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF3B4360))
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth((stats.usedPercent / 100f).coerceIn(0.1f, 1f))
                                .fillMaxHeight().background(AccentBlue)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            // System Root Row
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFF141824))
                    .clickable { onNavigateRoot() }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Memory, contentDescription = null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("System root", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                Text("/", color = TextSecondary, fontSize = 14.sp)
            }

            Spacer(Modifier.height(14.dp))

            // Quick Folders Grid (4 cols)
            val quickFolders = listOf(
                Triple("Download", Icons.Default.Download, Color(0xFFE8B95B)),
                Triple("DCIM", Icons.Default.CameraAlt, Color(0xFF8E6FE8)),
                Triple("Pictures", Icons.Default.Image, Color(0xFF4EC5C1)),
                Triple("Movies", Icons.Default.PlayArrow, Color(0xFFE07A5F)),
                Triple("Music", Icons.Default.MusicNote, Color(0xFFD9468F)),
                Triple("Android", Icons.Default.Android, Color(0xFF5BBF88)),
                Triple("Twinleaf", Icons.Default.Folder, Color(0xFFE8B95B))
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                quickFolders.take(4).forEach { (name, icon, tint) ->
                    QuickFolderItem(name, icon, tint, Modifier.weight(1f)) { onQuickFolder(name) }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                quickFolders.drop(4).forEach { (name, icon, tint) ->
                    QuickFolderItem(name, icon, tint, Modifier.weight(1f)) { onQuickFolder(name) }
                }
                Spacer(Modifier.weight(1f))
            }

            Spacer(Modifier.height(14.dp))

            // Tool Buttons (2 cols x 3 rows)
            val tools = listOf(
                Triple("Apps", Icons.Default.Apps, Color(0xFF5BBF88)),
                Triple("Terminal", Icons.Default.Terminal, Color(0xFF4EA8DE)),
                Triple("Scripts", Icons.Default.Bolt, Color(0xFFE8B95B)),
                Triple("Recycle bin", Icons.Default.Delete, Color(0xFFE07A5F)),
                Triple("Signing keys", Icons.Default.VpnKey, Color(0xFF8E6FE8)),
                Triple("Bookmarks", Icons.Default.BookmarkBorder, Color(0xFFD9468F))
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tools.chunked(2).forEach { rowTools ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        rowTools.forEach { (title, icon, tint) ->
                            Row(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF141824))
                                    .clickable { onOpenTool(title) }
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(10.dp))
                                        .background(tint.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Text(title, color = TextPrimary, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // Bottom Accent Bar
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp))
                    .background(Color(0xFF141824)).padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                val accents = listOf(
                    AccentBlue,
                    Color(0xFFA4D65E),
                    Color(0xFFE8B95B),
                    Color(0xFFF09A55)
                )
                accents.forEach { col ->
                    Box(
                        modifier = Modifier.size(30.dp).clip(CircleShape)
                            .border(2.dp, if (currentAccent == col) Color.White else Color.Transparent, CircleShape)
                            .clickable { onAccentChange(col) }
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(col)
                    )
                }
                Box(
                    modifier = Modifier.size(34.dp).clip(RoundedCornerShape(10.dp))
                        .background(AccentBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = BgDark, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun QuickFolderItem(
    name: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier.clickable { onClick() }.padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(36.dp).clip(RoundedCornerShape(10.dp)).background(tint),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color(0xFF181B24), modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(4.dp))
        Text(name, color = TextPrimary, fontSize = 11.sp, maxLines = 1)
    }
}
