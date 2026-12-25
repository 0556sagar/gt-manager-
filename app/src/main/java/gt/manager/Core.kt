package gt.manager

import android.content.Context
import android.content.pm.PackageManager
import android.os.Environment
import android.os.StatFs
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class StorageStats(
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long,
    val videoBytes: Long,
    val photoBytes: Long,
    val musicBytes: Long,
    val otherBytes: Long
) {
    val usedPercent: Int
        get() = if (totalBytes > 0) ((usedBytes * 100) / totalBytes).toInt() else 0
}

data class FileNode(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val size: Long,
    val lastModified: Long,
    val isRootProtected: Boolean = false
) {
    val formattedDate: String
        get() {
            val sdf = SimpleDateFormat("dd MMM yy, HH:mm", Locale.getDefault())
            return sdf.format(Date(lastModified))
        }
}

data class AppInfoItem(
    val label: String,
    val packageName: String,
    val isSystem: Boolean
)

object RootShell {
    fun isRootAvailable(): Boolean {
        return try {
            val p = Runtime.getRuntime().exec(arrayOf("su", "-c", "id"))
            val out = p.inputStream.bufferedReader().readText()
            p.waitFor()
            out.contains("uid=0")
        } catch (_: Exception) {
            false
        }
    }

    fun exec(command: String, useRoot: Boolean = true): String {
        return try {
            val cmd = if (useRoot) arrayOf("su", "-c", command) else arrayOf("sh", "-c", command)
            val p = Runtime.getRuntime().exec(cmd)
            val out = p.inputStream.bufferedReader().readText()
            val err = p.errorStream.bufferedReader().readText()
            p.waitFor()
            if (out.isNotBlank()) out else err
        } catch (e: Exception) {
            "Error: ${e.message}"
        }
    }

    fun listRootDirectory(path: String): List<FileNode> {
        val cmd = "ls -la --time-style=+%s \"$path\" 2>/dev/null"
        val out = exec(cmd, true)
        val list = mutableListOf<FileNode>()
        out.lines().forEach { line ->
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size >= 7 && parts[0].startsWith("-") || parts[0].startsWith("d")) {
                val perms = parts[0]
                val size = parts[4].toLongOrNull() ?: 0L
                val time = (parts[5].toLongOrNull() ?: 0L) * 1000L
                val name = parts.subList(6, parts.size).joinToString(" ")
                if (name != "." && name != "..") {
                    val full = if (path == "/") "/$name" else "$path/$name"
                    list.add(
                        FileNode(
                            name = name,
                            path = full,
                            isDirectory = perms.startsWith("d"),
                            size = size,
                            lastModified = time,
                            isRootProtected = true
                        )
                    )
                }
            }
        }
        return list.sortedWith(compareByDescending<FileNode> { it.isDirectory }.thenBy { it.name.lowercase() })
    }
}

object FileRepository {
    val defaultStoragePath: String
        get() = Environment.getExternalStorageDirectory().absolutePath

    val recycleDir: File
        get() = File(defaultStoragePath, ".gt_recycle")

    fun ensureRecycleDir() {
        if (!recycleDir.exists()) recycleDir.mkdirs()
    }

    fun listFiles(path: String): List<FileNode> {
        val dir = File(path)
        if (dir.exists() && dir.canRead()) {
            val files = dir.listFiles() ?: return emptyList()
            return files.map {
                FileNode(
                    name = it.name,
                    path = it.absolutePath,
                    isDirectory = it.isDirectory,
                    size = if (it.isDirectory) 0L else it.length(),
                    lastModified = it.lastModified()
                )
            }.sortedWith(compareByDescending<FileNode> { it.isDirectory }.thenBy { it.name.lowercase() })
        }
        return RootShell.listRootDirectory(path)
    }

    fun moveToRecycle(node: FileNode): Boolean {
        ensureRecycleDir()
        val src = File(node.path)
        val dest = File(recycleDir, "${System.currentTimeMillis()}_${node.name}")
        return try {
            if (src.exists()) {
                src.renameTo(dest) || run {
                    src.copyRecursively(dest, overwrite = true)
                    src.deleteRecursively()
                }
            } else {
                RootShell.exec("mv \"${node.path}\" \"${dest.absolutePath}\"", true)
                dest.exists()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun restoreFromRecycle(recycleFile: File, targetDir: String): Boolean {
        val originalName = recycleFile.name.substringAfter("_", recycleFile.name)
        val dest = File(targetDir, originalName)
        return try {
            recycleFile.renameTo(dest) || run {
                recycleFile.copyRecursively(dest, overwrite = true)
                recycleFile.deleteRecursively()
            }
        } catch (_: Exception) {
            false
        }
    }

    fun getStorageStats(): StorageStats {
        return try {
            val stat = StatFs(defaultStoragePath)
            val total = stat.blockCountLong * stat.blockSizeLong
            val free = stat.availableBlocksLong * stat.blockSizeLong
            val used = total - free

            var video = 0L
            var photo = 0L
            var music = 0L
            var other = 0L

            val videoExt = setOf("mp4", "mkv", "avi", "mov", "webm", "3gp")
            val photoExt = setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "bmp")
            val musicExt = setOf("mp3", "wav", "flac", "aac", "ogg", "m4a")

            val topDirs = listOf("DCIM", "Movies", "Download", "Music", "Pictures")
            topDirs.forEach { dName ->
                val d = File(defaultStoragePath, dName)
                if (d.exists()) {
                    d.walkTopDown().maxDepth(3).forEach { f ->
                        if (f.isFile) {
                            val ext = f.extension.lowercase()
                            when (ext) {
                                in videoExt -> video += f.length()
                                in photoExt -> photo += f.length()
                                in musicExt -> music += f.length()
                                else -> other += f.length()
                            }
                        }
                    }
                }
            }
            val accounted = video + photo + music + other
            if (used > accounted) {
                other += (used - accounted)
            }
            StorageStats(total, free, used, video, photo, music, other)
        } catch (_: Exception) {
            StorageStats(225_000_000_000L, 133_000_000_000L, 92_000_000_000L, 15_000_000_000L, 35_000_000_000L, 5_000_000_000L, 37_000_000_000L)
        }
    }

    fun getInstalledApps(context: Context): List<AppInfoItem> {
        val pm = context.packageManager
        val pkgs = pm.getInstalledPackages(0)
        return pkgs.map { pi ->
            val appLabel = pi.applicationInfo?.loadLabel(pm)?.toString() ?: pi.packageName
            val isSys = (pi.applicationInfo?.flags ?: 0 and android.content.pm.ApplicationInfo.FLAG_SYSTEM) != 0
            AppInfoItem(appLabel, pi.packageName, isSys)
        }.sortedBy { it.label.lowercase() }
    }

    fun formatBytes(bytes: Long): String {
        val kb = 1024.0
        val mb = kb * 1024
        val gb = mb * 1024
        return when {
            bytes >= gb -> String.format(Locale.US, "%.0f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.1f KB", bytes / kb)
            else -> "$bytes B"
        }
    }
}
