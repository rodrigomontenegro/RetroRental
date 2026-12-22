package com.rodrigomontenegro.retrorental.data.backup

import android.content.Context
import android.net.Uri
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener

data class AppBackupSummary(
    val preferenceCount: Int,
    val fileCount: Int,
)

class AppBackupStore(private val context: Context) {
    suspend fun export(uri: Uri): Result<AppBackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val preferencesJson = JSONObject()
            var preferenceCount = 0
            PREFERENCE_NAMES.forEach { name ->
                val encoded = JSONObject()
                context.getSharedPreferences(name, Context.MODE_PRIVATE).all
                    .toSortedMap()
                    .forEach { (key, value) ->
                        encoded.put(key, encodePreference(value))
                        preferenceCount += 1
                    }
                preferencesJson.put(name, encoded)
            }

            val filesJson = JSONObject()
            var fileCount = 0
            BACKUP_FILES.forEach { name ->
                val file = File(context.filesDir, name)
                if (file.isFile) {
                    require(file.length() <= MAX_FILE_BYTES) {
                        "El archivo de datos excede el límite permitido"
                    }
                    filesJson.put(name, file.readText())
                    fileCount += 1
                }
            }

            val backup = JSONObject()
                .put("format", FORMAT)
                .put("formatVersion", FORMAT_VERSION)
                .put("exportedAtMillis", System.currentTimeMillis())
                .put("preferences", preferencesJson)
                .put("files", filesJson)

            context.contentResolver.openOutputStream(uri, "wt")
                ?.bufferedWriter()
                ?.use { it.write(backup.toString()) }
                ?: error("No se pudo crear la copia de seguridad")

            AppBackupSummary(preferenceCount, fileCount)
        }
    }

    suspend fun import(uri: Uri): Result<AppBackupSummary> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)
                ?.use(::readLimited)
                ?: error("No se pudo abrir la copia de seguridad")
            val backup = JSONObject(raw)
            require(backup.optString("format") == FORMAT) {
                "El archivo no es una copia de RetroRental"
            }
            require(backup.optInt("formatVersion") == FORMAT_VERSION) {
                "Versión de copia no compatible"
            }

            val decodedPreferences = mutableMapOf<String, Map<String, Any>>()
            var preferenceCount = 0
            val preferencesJson = backup.optJSONObject("preferences") ?: JSONObject()
            PREFERENCE_NAMES.forEach { name ->
                val encoded = preferencesJson.optJSONObject(name) ?: JSONObject()
                val decoded = encoded.keys().asSequence().associateWith { key ->
                    decodePreference(encoded.getJSONObject(key))
                }
                decodedPreferences[name] = decoded
                preferenceCount += decoded.size
            }

            val decodedFiles = mutableMapOf<String, String>()
            val filesJson = backup.optJSONObject("files") ?: JSONObject()
            filesJson.keys().asSequence().forEach { name ->
                require(name in BACKUP_FILES) { "La copia contiene un archivo no permitido" }
                val value = filesJson.getString(name)
                require(value.toByteArray().size <= MAX_FILE_BYTES) {
                    "Un archivo de la copia excede el límite permitido"
                }
                val parsed = JSONTokener(value).nextValue()
                require(parsed is JSONObject || parsed is JSONArray) {
                    "Un archivo de datos de la copia no es JSON válido"
                }
                decodedFiles[name] = value
            }

            decodedPreferences.forEach { (name, entries) ->
                val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                    .edit()
                    .clear()
                entries.forEach { (key, value) ->
                    when (value) {
                        is String -> editor.putString(key, value)
                        is Int -> editor.putInt(key, value)
                        is Long -> editor.putLong(key, value)
                        is Float -> editor.putFloat(key, value)
                        is Boolean -> editor.putBoolean(key, value)
                        is Set<*> -> {
                            @Suppress("UNCHECKED_CAST")
                            editor.putStringSet(key, value as Set<String>)
                        }
                    }
                }
                require(editor.commit()) { "No se pudo restaurar la configuración" }
            }

            decodedFiles.forEach { (name, value) ->
                writeAtomically(File(context.filesDir, name), value)
            }

            AppBackupSummary(preferenceCount, decodedFiles.size)
        }
    }

    private fun encodePreference(value: Any?): JSONObject {
        val encoded = JSONObject()
        when (value) {
            is String -> encoded.put("type", "string").put("value", value)
            is Int -> encoded.put("type", "int").put("value", value)
            is Long -> encoded.put("type", "long").put("value", value)
            is Float -> encoded.put("type", "float").put("value", value.toDouble())
            is Boolean -> encoded.put("type", "boolean").put("value", value)
            is Set<*> -> {
                val strings = value.map {
                    require(it is String) { "Tipo de preferencia no compatible" }
                    it
                }.sorted()
                encoded.put("type", "stringSet").put("value", JSONArray(strings))
            }
            else -> error("Tipo de preferencia no compatible")
        }
        return encoded
    }

    private fun decodePreference(encoded: JSONObject): Any =
        when (encoded.getString("type")) {
            "string" -> encoded.getString("value")
            "int" -> encoded.getInt("value")
            "long" -> encoded.getLong("value")
            "float" -> encoded.getDouble("value").toFloat()
            "boolean" -> encoded.getBoolean("value")
            "stringSet" -> {
                val values = encoded.getJSONArray("value")
                buildSet {
                    for (index in 0 until values.length()) add(values.getString(index))
                }
            }
            else -> error("Tipo de preferencia desconocido")
        }

    private fun readLimited(input: java.io.InputStream): String {
        val output = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count <= 0) break
            total += count
            require(total <= MAX_BACKUP_BYTES) {
                "La copia de seguridad excede el límite permitido"
            }
            output.write(buffer, 0, count)
        }
        return output.toString(Charsets.UTF_8.name())
    }

    private fun writeAtomically(file: File, value: String) {
        val temporary = File(file.parentFile, file.name + ".restore")
        temporary.writeText(value)
        if (!temporary.renameTo(file)) {
            file.writeText(value)
            temporary.delete()
        }
    }

    private companion object {
        const val FORMAT = "retro-rental-backup"
        const val FORMAT_VERSION = 1
        const val MAX_FILE_BYTES = 8L * 1024L * 1024L
        const val MAX_BACKUP_BYTES = 20 * 1024 * 1024
        val PREFERENCE_NAMES = listOf(
            "retro_rental_preferences",
            "retro_rental_rom_reviews",
            "retro_rental_emulators",
            "rental_settings",
            "themes",
        )
        val BACKUP_FILES = setOf(
            "library_snapshot.json",
            "rental_state.json",
            "game_metadata.json",
        )
    }
}
