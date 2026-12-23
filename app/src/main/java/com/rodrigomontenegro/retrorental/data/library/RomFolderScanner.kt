package com.rodrigomontenegro.retrorental.data.library

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.documentfile.provider.DocumentFile
import com.rodrigomontenegro.retrorental.domain.PlatformDefinition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ScanProgress(
    val completedFiles: Int,
    val totalFiles: Int,
    val platformName: String?,
    val folderName: String?,
)

class RomFolderScanner(private val context: Context) {
    suspend fun scan(
        platforms: List<PlatformDefinition>,
        folderUris: Map<String, Set<String>>,
        onProgress: (ScanProgress) -> Unit = {},
    ): ScanOutput = withContext(Dispatchers.IO) {
        val files = mutableListOf<RomFile>()
        val errors = mutableListOf<String>()
        val roots = mutableListOf<FolderRoot>()

        platforms.forEach { platform ->
            folderUris[platform.id].orEmpty().forEach { uriString ->
                runCatching {
                    val uri = Uri.parse(uriString)
                    val treeUri = DocumentsContract.buildTreeDocumentUri(
                        requireNotNull(uri.authority), DocumentsContract.getTreeDocumentId(uri),
                    )
                    val tree = requireNotNull(DocumentFile.fromTreeUri(context, treeUri))
                    val root = if (uri == treeUri || uri == tree.uri) tree else {
                        tree.listFiles().firstOrNull { it.uri == uri && it.isDirectory }
                    }
                    check(root != null && root.canRead()) { "Volvé a vincular la carpeta" }
                    roots += FolderRoot(
                        platform = platform,
                        root = root,
                        displayName = root.name ?: Uri.decode(uriString).substringAfterLast('/'),
                    )
                }.onFailure { throwable ->
                    errors += platform.displayName + ": " +
                        (throwable.message ?: "No se pudo leer la carpeta")
                }
            }
        }

        onProgress(ScanProgress(0, 0, null, null))
        val readableRoots = roots.mapNotNull { folder ->
            runCatching {
                CountedFolder(folder, countCompatibleFiles(folder.root, folder.platform))
            }.onFailure { throwable ->
                errors += folder.platform.displayName + ": " +
                    (throwable.message ?: "No se pudo revisar " + folder.displayName)
            }.getOrNull()
        }
        val totalFiles = readableRoots.sumOf { it.compatibleFileCount }
        var completedFiles = 0

        readableRoots.forEach { counted ->
            val folder = counted.folder
            onProgress(
                ScanProgress(
                    completedFiles = completedFiles,
                    totalFiles = totalFiles,
                    platformName = folder.platform.displayName,
                    folderName = folder.displayName,
                ),
            )
            runCatching {
                collectFiles(folder.root, folder.platform) { file ->
                    files += file
                    completedFiles += 1
                    onProgress(
                        ScanProgress(
                            completedFiles = completedFiles,
                            totalFiles = totalFiles,
                            platformName = folder.platform.displayName,
                            folderName = folder.displayName,
                        ),
                    )
                }
            }.onFailure { throwable ->
                errors += folder.platform.displayName + ": " +
                    (throwable.message ?: "No se pudo leer " + folder.displayName)
            }
        }

        ScanOutput(files = files, errors = errors)
    }

    private fun countCompatibleFiles(
        document: DocumentFile,
        platform: PlatformDefinition,
    ): Int {
        if (document.isDirectory) {
            return document.listFiles().sumOf { child ->
                countCompatibleFiles(child, platform)
            }
        }
        if (!document.isFile) return 0
        val extension = document.name
            ?.substringAfterLast('.', missingDelimiterValue = "")
            ?.lowercase()
            .orEmpty()
        return if (extension in platform.acceptedExtensions) 1 else 0
    }

    private fun collectFiles(
        document: DocumentFile,
        platform: PlatformDefinition,
        onFile: (RomFile) -> Unit,
    ) {
        if (document.isDirectory) {
            document.listFiles().forEach { child ->
                collectFiles(child, platform, onFile)
            }
            return
        }

        if (!document.isFile) return
        val name = document.name ?: return
        val extension = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        if (extension !in platform.acceptedExtensions) return

        onFile(
            RomFile(
                platformId = platform.id,
                uri = document.uri.toString(),
                fileName = name,
                size = document.length(),
                lastModified = document.lastModified(),
            ),
        )
    }

    private data class FolderRoot(
        val platform: PlatformDefinition,
        val root: DocumentFile,
        val displayName: String,
    )

    private data class CountedFolder(
        val folder: FolderRoot,
        val compatibleFileCount: Int,
    )
}

data class ScanOutput(
    val files: List<RomFile>,
    val errors: List<String>,
)
