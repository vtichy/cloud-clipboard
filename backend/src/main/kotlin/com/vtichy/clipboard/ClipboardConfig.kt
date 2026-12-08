package com.vtichy.clipboard

import io.quarkus.runtime.configuration.MemorySize
import io.smallrye.config.ConfigMapping
import java.nio.file.Path

@ConfigMapping(prefix = "clipboard")
interface ClipboardConfig {

    fun storageDirectory(): Path

    fun maxSize(): MemorySize
}
