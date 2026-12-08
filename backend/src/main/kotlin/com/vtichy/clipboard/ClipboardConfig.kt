package com.vtichy.clipboard

import io.quarkus.runtime.configuration.MemorySize
import io.smallrye.config.ConfigMapping
import java.nio.file.Path

@ConfigMapping(prefix = "clipboard")
interface ClipboardConfig {

    /** Shared secret every client sends as a bearer token. */
    fun token(): String

    fun storageDirectory(): Path

    fun maxSize(): MemorySize
}
