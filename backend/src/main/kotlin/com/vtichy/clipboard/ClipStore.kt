package com.vtichy.clipboard

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import io.quarkus.runtime.StartupEvent
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.time.Instant
import java.util.UUID
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.name

/**
 * Keeps the single current clip on disk: its content in `<id>.clip` and its metadata in `current.json`.
 * Content is fully written before the metadata switches to it, so readers never see a partial clip.
 */
@ApplicationScoped
class ClipStore(
    private val config: ClipboardConfig,
    private val objectMapper: ObjectMapper,
) {

    private val lock = ReentrantReadWriteLock()
    private val directory: Path get() = config.storageDirectory()
    private val metadataFile: Path get() = directory.resolve("current.json")

    fun onStart(@Observes event: StartupEvent) {
        Files.createDirectories(directory)
        removeLeftovers()
    }

    fun save(content: InputStream, mediaType: String, filename: String?): Clip {
        val pendingFile = Files.createTempFile(directory, "upload-", ".part")
        try {
            val sizeBytes = copyWithinLimit(content, pendingFile)
            val clip = Clip(UUID.randomUUID().toString(), mediaType, filename, sizeBytes, Instant.now())
            Files.move(pendingFile, contentFile(clip.id), ATOMIC_MOVE)

            lock.write {
                val previous = readCurrent()
                writeCurrent(clip)
                previous?.let { contentFile(it.id).deleteIfExists() }
            }
            return clip
        } finally {
            pendingFile.deleteIfExists()
        }
    }

    fun current(): Clip? = lock.read { readCurrent() }

    /** Opens the content while holding the lock; an unlinked file stays readable after a newer clip replaces it. */
    fun open(): OpenedClip? = lock.read {
        readCurrent()?.let { OpenedClip(it, Files.newInputStream(contentFile(it.id))) }
    }

    fun clear() {
        lock.write {
            val previous = readCurrent() ?: return
            metadataFile.deleteIfExists()
            contentFile(previous.id).deleteIfExists()
        }
    }

    private fun copyWithinLimit(content: InputStream, target: Path): Long {
        val maxSizeBytes = config.maxSize().asLongValue()
        var sizeBytes = 0L
        Files.newOutputStream(target).use { output ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = content.read(buffer)
                if (read < 0) break

                sizeBytes += read
                if (sizeBytes > maxSizeBytes) throw ClipTooLargeException(maxSizeBytes)
                output.write(buffer, 0, read)
            }
        }
        return sizeBytes
    }

    private fun readCurrent(): Clip? =
        if (metadataFile.exists()) objectMapper.readValue<Clip>(metadataFile.toFile()) else null

    private fun writeCurrent(clip: Clip) {
        val pendingMetadata = directory.resolve("current.json.part")
        objectMapper.writeValue(pendingMetadata.toFile(), clip)
        Files.move(pendingMetadata, metadataFile, ATOMIC_MOVE)
    }

    /** Cleans up after an interrupted upload or a crash between storing content and switching metadata. */
    private fun removeLeftovers() = lock.write {
        val currentContent = readCurrent()?.let { contentFile(it.id).name }
        directory.listDirectoryEntries()
            .filter { it.name.endsWith(".part") || (it.name.endsWith(".clip") && it.name != currentContent) }
            .forEach { it.deleteIfExists() }
    }

    private fun contentFile(id: String): Path = directory.resolve("$id.clip")
}

class OpenedClip(val clip: Clip, val content: InputStream)
