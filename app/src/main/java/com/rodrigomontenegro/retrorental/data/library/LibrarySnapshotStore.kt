package com.rodrigomontenegro.retrorental.data.library

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class LibrarySnapshotStore(context: Context) {
    private val snapshotFile = File(context.filesDir, "library_snapshot.json")

    suspend fun load(): List<RomFile> = withContext(Dispatchers.IO) {
        if (!snapshotFile.exists()) return@withContext emptyList()

        runCatching {
            val array = JSONArray(snapshotFile.readText())
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        RomFile(
                            platformId = item.getString("platformId"),
                            uri = item.getString("uri"),
                            fileName = item.getString("fileName"),
                            size = item.optLong("size", 0L),
                            lastModified = item.optLong("lastModified", 0L),
                            sha1 = item.optString("sha1").ifBlank { null },
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    suspend fun save(files: List<RomFile>) = withContext(Dispatchers.IO) {
        val array = JSONArray()
        files.forEach { file ->
            array.put(
                JSONObject()
                    .put("platformId", file.platformId)
                    .put("uri", file.uri)
                    .put("fileName", file.fileName)
                    .put("size", file.size)
                    .put("lastModified", file.lastModified)
                    .put("sha1", file.sha1 ?: ""),
            )
        }

        val temporary = File(snapshotFile.parentFile, snapshotFile.name + ".tmp")
        temporary.writeText(array.toString())
        if (!temporary.renameTo(snapshotFile)) {
            snapshotFile.writeText(array.toString())
            temporary.delete()
        }
    }
}
