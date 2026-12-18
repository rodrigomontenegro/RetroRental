package com.rodrigomontenegro.retrorental.data.store

import android.content.Context
import com.rodrigomontenegro.retrorental.domain.ActiveRental
import com.rodrigomontenegro.retrorental.domain.GameProgress
import com.rodrigomontenegro.retrorental.domain.RentalHistoryEntry
import com.rodrigomontenegro.retrorental.domain.RentalStoreState
import com.rodrigomontenegro.retrorental.domain.ReturnOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class RentalStateStore(context: Context) {
    private val stateFile = File(context.filesDir, "rental_state.json")

    suspend fun load(): RentalStoreState = withContext(Dispatchers.IO) {
        if (!stateFile.exists()) return@withContext RentalStoreState()

        runCatching {
            val json = JSONObject(stateFile.readText())
            val active = json.optJSONArray("activeRentals") ?: JSONArray()
            val history = json.optJSONArray("history") ?: JSONArray()
            val progressJson = json.optJSONObject("progress") ?: JSONObject()

            RentalStoreState(
                cycle = if (json.isNull("cycle")) null else json.getLong("cycle"),
                stockGameIds = json.stringList("stockGameIds"),
                activeRentals = buildList {
                    for (index in 0 until active.length()) {
                        val item = active.getJSONObject(index)
                        add(ActiveRental(item.getString("gameId"), item.getLong("rentedAtMillis")))
                    }
                },
                history = buildList {
                    for (index in 0 until history.length()) {
                        val item = history.getJSONObject(index)
                        add(
                            RentalHistoryEntry(
                                gameId = item.getString("gameId"),
                                rentedAtMillis = item.getLong("rentedAtMillis"),
                                returnedAtMillis = item.getLong("returnedAtMillis"),
                                outcome = ReturnOutcome.valueOf(item.getString("outcome")),
                            ),
                        )
                    }
                },
                progress = progressJson.keys().asSequence().associateWith { gameId ->
                    val item = progressJson.getJSONObject(gameId)
                    GameProgress(
                        timesOffered = item.optInt("timesOffered", 0),
                        lastOfferedCycle = item.optNullableLong("lastOfferedCycle"),
                        completed = item.optBoolean("completed", false),
                        replayEnabled = item.optBoolean("replayEnabled", false),
                        abandonedUntilCycle = item.optNullableLong("abandonedUntilCycle"),
                    )
                },
            )
        }.getOrDefault(RentalStoreState())
    }

    suspend fun save(state: RentalStoreState) = withContext(Dispatchers.IO) {
        val json = JSONObject()
            .put("cycle", state.cycle ?: JSONObject.NULL)
            .put("stockGameIds", JSONArray(state.stockGameIds))
            .put(
                "activeRentals",
                JSONArray().apply {
                    state.activeRentals.forEach { rental ->
                        put(
                            JSONObject()
                                .put("gameId", rental.gameId)
                                .put("rentedAtMillis", rental.rentedAtMillis),
                        )
                    }
                },
            )
            .put(
                "history",
                JSONArray().apply {
                    state.history.forEach { entry ->
                        put(
                            JSONObject()
                                .put("gameId", entry.gameId)
                                .put("rentedAtMillis", entry.rentedAtMillis)
                                .put("returnedAtMillis", entry.returnedAtMillis)
                                .put("outcome", entry.outcome.name),
                        )
                    }
                },
            )
            .put(
                "progress",
                JSONObject().apply {
                    state.progress.forEach { (gameId, progress) ->
                        put(
                            gameId,
                            JSONObject()
                                .put("timesOffered", progress.timesOffered)
                                .put("lastOfferedCycle", progress.lastOfferedCycle ?: JSONObject.NULL)
                                .put("completed", progress.completed)
                                .put("replayEnabled", progress.replayEnabled)
                                .put(
                                    "abandonedUntilCycle",
                                    progress.abandonedUntilCycle ?: JSONObject.NULL,
                                ),
                        )
                    }
                },
            )

        val temporary = File(stateFile.parentFile, stateFile.name + ".tmp")
        temporary.writeText(json.toString())
        if (!temporary.renameTo(stateFile)) {
            stateFile.writeText(json.toString())
            temporary.delete()
        }
    }

    private fun JSONObject.stringList(key: String): List<String> {
        val array = optJSONArray(key) ?: return emptyList()
        return buildList {
            for (index in 0 until array.length()) add(array.getString(index))
        }
    }

    private fun JSONObject.optNullableLong(key: String): Long? =
        if (!has(key) || isNull(key)) null else getLong(key)
}
