package org.piepmeyer.gauguin.history

import io.github.oshai.kotlinlogging.KotlinLogging
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromStream
import kotlinx.serialization.json.encodeToStream
import org.koin.core.annotation.InjectedParam
import org.piepmeyer.gauguin.DebugVariantService
import org.piepmeyer.gauguin.grid.Grid
import java.io.File
import kotlin.time.measureTime

private val logger = KotlinLogging.logger {}

class HistoryService(
    private val historyDirectory: File,
    @InjectedParam private val debugService: DebugVariantService,
) {
    private val historyEvents: MutableList<HistoryEvent> = mutableListOf()

    fun history(): History = History(historyEvents)

    fun gridHasBeenSolved(grid: Grid) {
        if (historyEvents.isEmpty()) {
            loadHistory()
        }

        historyEvents += HistoryEvent.GridSolved(grid)

        saveHistory()
    }

    fun gridHasBeenEndedUnsolved(grid: Grid) {
        if (historyEvents.isEmpty()) {
            loadHistory()
        }

        historyEvents += HistoryEvent.GridUnsolved(grid)

        saveHistory()
    }

    @OptIn(ExperimentalSerializationApi::class)
    fun saveHistory() {
        if (!debugService.isDebuggable()) {
            return
        }

        try {
            val duration =
                measureTime {
                    historyFile().outputStream().use {
                        Json.encodeToStream(historyEvents, it)
                    }
                }

            logger.debug { "Saved history in $duration." }
        } catch (e: Exception) {
            logger.error(e) { "Error saving history: " + e.message }
            return
        }
    }

    @OptIn(ExperimentalSerializationApi::class)
    fun loadHistory() {
        if (!debugService.isDebuggable()) {
            return
        }

        if (!historyFile().exists()) {
            return
        }

        try {
            val historyFileStream = historyFile().inputStream()

            val historyEvents = Json.decodeFromStream<List<HistoryEvent>>(historyFileStream)

            this.historyEvents.clear()
            this.historyEvents.addAll(historyEvents)
        } catch (e: SerializationException) {
            logger.warn(e) {
                "Could not deserialize history from file ${historyFile().name}."
            }
        }
    }

    private fun historyFile() = File(historyDirectory, "history.json")
}
