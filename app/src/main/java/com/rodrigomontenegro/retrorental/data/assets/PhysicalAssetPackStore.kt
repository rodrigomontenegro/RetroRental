package com.rodrigomontenegro.retrorental.data.assets

import android.content.Context
import android.net.Uri
import com.rodrigomontenegro.retrorental.domain.InitialPlatforms
import java.io.File
import java.util.UUID
import java.util.zip.ZipInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

data class PhysicalAssetPack(
    val id: String,
    val name: String,
    val platformId: String,
    val region: String,
    val status: String,
    val license: String,
    val attribution: String,
    val rootPath: String,
    val assets: Map<String, String>,
) {
    fun assetUrl(key: String): String? = assets[key]?.let { relative ->
        File(rootPath, relative).toURI().toString()
    }
}

class PhysicalAssetPackStore(private val context: Context) {
    private val root = File(context.filesDir, "physical_asset_packs")

    fun installed(): List<PhysicalAssetPack> {
        if (!root.exists()) return emptyList()
        return root.listFiles()
            .orEmpty()
            .filter { it.isDirectory && !it.name.startsWith(".") }
            .mapNotNull { directory ->
                runCatching { parseManifest(File(directory, MANIFEST_NAME), directory) }.getOrNull()
            }
            .sortedWith(compareBy(PhysicalAssetPack::platformId, PhysicalAssetPack::name))
    }

    suspend fun import(uri: Uri): Result<PhysicalAssetPack> = withContext(Dispatchers.IO) {
        runCatching {
            root.mkdirs()
            val staging = File(root, ".import-" + UUID.randomUUID())
            require(staging.mkdirs()) { "No se pudo preparar la importación" }
            try {
                extractSafely(uri, staging)
                val manifest = File(staging, MANIFEST_NAME)
                require(manifest.isFile) { "El pack necesita manifest.json en la raíz" }
                val parsed = parseManifest(manifest, staging)
                val destination = File(root, parsed.id)
                require(!destination.exists()) {
                    "Ya existe un pack con ID " + parsed.id
                }
                require(staging.renameTo(destination)) {
                    "No se pudo instalar el pack"
                }
                parsed.copy(rootPath = destination.absolutePath)
            } catch (error: Throwable) {
                staging.deleteRecursively()
                throw error
            }
        }
    }

    private fun extractSafely(uri: Uri, destination: File) {
        val input = context.contentResolver.openInputStream(uri)
            ?: error("No se pudo abrir el archivo")
        var entryCount = 0
        var totalBytes = 0L
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)

        ZipInputStream(input.buffered()).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entryCount += 1
                require(entryCount <= MAX_ENTRIES) { "El pack contiene demasiados archivos" }

                val relative = safeRelativePath(entry.name)
                val output = File(destination, relative)
                val destinationPrefix = destination.canonicalPath + File.separator
                require(output.canonicalPath.startsWith(destinationPrefix)) {
                    "Ruta insegura dentro del pack"
                }

                if (entry.isDirectory) {
                    require(output.mkdirs() || output.isDirectory)
                } else {
                    val extension = output.extension.lowercase()
                    require(
                        output.name == MANIFEST_NAME || extension in ALLOWED_EXTENSIONS,
                    ) { "Tipo de archivo no permitido: " + output.name }
                    output.parentFile?.mkdirs()
                    var entryBytes = 0L
                    output.outputStream().buffered().use { target ->
                        while (true) {
                            val count = zip.read(buffer)
                            if (count <= 0) break
                            entryBytes += count
                            totalBytes += count
                            require(entryBytes <= MAX_ENTRY_BYTES) {
                                "Un archivo del pack supera el límite"
                            }
                            require(totalBytes <= MAX_TOTAL_BYTES) {
                                "El pack supera el límite total"
                            }
                            target.write(buffer, 0, count)
                        }
                    }
                }
                zip.closeEntry()
            }
        }
    }

    private fun parseManifest(manifest: File, directory: File): PhysicalAssetPack {
        require(manifest.length() <= MAX_MANIFEST_BYTES) { "Manifest demasiado grande" }
        val json = JSONObject(manifest.readText())
        require(json.optInt("formatVersion") == 1) {
            "Versión de pack no compatible"
        }
        val id = json.getString("id").trim()
        require(ID_PATTERN.matches(id)) { "ID de pack inválido" }
        val name = json.getString("name").trim()
        require(name.isNotBlank()) { "El pack necesita un nombre" }
        val platformId = json.getString("platformId").trim()
        require(InitialPlatforms.find(platformId) != null) {
            "Plataforma desconocida: " + platformId
        }
        val region = json.optString("region", "global").trim().ifBlank { "global" }
        val declaredStatus = json.optString("status", "community-unverified").trim()
        require(declaredStatus in ALLOWED_STATUSES) {
            "Estado de verificación desconocido: " + declaredStatus
        }
        require(declaredStatus != "verified") {
            "Los packs importados no pueden declararse verificados por el proyecto"
        }
        val license = json.getString("license").trim()
        val attribution = json.getString("attribution").trim()
        require(license.isNotBlank()) { "El pack necesita declarar su licencia" }
        require(attribution.isNotBlank()) { "El pack necesita atribución y procedencia" }

        val assetsJson = json.getJSONObject("assets")
        val assets = buildMap {
            for (key in ASSET_KEYS) {
                if (!assetsJson.has(key) || assetsJson.isNull(key)) continue
                val relative = safeRelativePath(assetsJson.getString(key))
                val file = File(directory, relative)
                require(file.isFile) { "Falta el asset " + key + ": " + relative }
                require(file.extension.lowercase() in ALLOWED_EXTENSIONS) {
                    "Formato no permitido para " + key
                }
                put(key, relative)
            }
        }
        require(assets.isNotEmpty()) { "El pack no contiene assets utilizables" }

        return PhysicalAssetPack(
            id = id,
            name = name,
            platformId = platformId,
            region = region,
            status = "community-unverified",
            license = license,
            attribution = attribution,
            rootPath = directory.absolutePath,
            assets = assets,
        )
    }

    private fun safeRelativePath(raw: String): String {
        val normalized = raw.replace(92.toChar(), '/').trim()
        require(normalized.isNotBlank()) { "Ruta vacía dentro del pack" }
        require(!normalized.startsWith("/") && !DRIVE_PATH.containsMatchIn(normalized)) {
            "No se permiten rutas absolutas"
        }
        val parts = normalized.split('/')
        require(parts.none { it.isBlank() || it == "." || it == ".." }) {
            "Ruta insegura dentro del pack"
        }
        return parts.joinToString(File.separator)
    }

    private companion object {
        const val MANIFEST_NAME = "manifest.json"
        const val MAX_ENTRIES = 64
        const val MAX_ENTRY_BYTES = 20L * 1024L * 1024L
        const val MAX_TOTAL_BYTES = 100L * 1024L * 1024L
        const val MAX_MANIFEST_BYTES = 128L * 1024L
        val ALLOWED_EXTENSIONS = setOf("png", "webp", "jpg", "jpeg")
        val ALLOWED_STATUSES = setOf("community-unverified", "verified")
        val ASSET_KEYS = setOf(
            "console",
            "consoleFront",
            "consoleThreeQuarter",
            "controller",
            "controllerFront",
            "mediumFront",
            "mediumBack",
            "caseClosed",
            "caseOpen",
        )
        val ID_PATTERN = Regex("^[A-Za-z0-9._-]{1,80}$")
        val DRIVE_PATH = Regex("^[A-Za-z]:")
    }
}
