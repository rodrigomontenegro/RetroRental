package com.rodrigomontenegro.retrorental.data.library

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import com.rodrigomontenegro.retrorental.domain.PlatformDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class RomFolderScanner(private val context: Context) {
    suspend fun scan(
        platforms: List<PlatformDefinition>,
        folderUris: Map<String, Set<String>>,
    ): ScanOutput = withContext(Dispatchers.IO) {
        val files = mutableListOf<RomFile>()
        val errors = mutableListOf<String>()

        platforms.forEach { platform ->
            folderUris[platform.id].orEmpty().forEach { uriString ->
                runCatching {
                    val root = DocumentFile.fromTreeUri(context, Uri.parse(uriString))
                        ?: error("No se pudo abrir la carpeta")
                    collectFiles(root, platform, files)
                }.onFailure { throwable ->
                    errors += platform.displayName + ": " +
                        (throwable.message ?: "No se pudo leer la carpeta")
                }
            }
        }

        ScanOutput(files = files, errors = errors)
    }

    private fun collectFiles(
        document: DocumentFile,
        platform: PlatformDefinition,
        output: MutableList<RomFile>,
    ) {
        if (document.isDirectory) {
            document.listFiles().forEach { child ->
                collectFiles(child, platform, output)
            }
            return
        }

        if (!document.isFile) return
        val name = document.name ?: return
        val extension = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        if (extension !in platform.acceptedExtensions) return

        output += RomFile(
            platformId = platform.id,
            uri = document.uri.toString(),
            fileName = name,
            size = document.length(),
            lastModified = document.lastModified(),
        )
    }
}

data class ScanOutput(
    val files: List<RomFile>,
    val errors: List<String>,
)
