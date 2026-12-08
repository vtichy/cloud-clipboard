package com.vtichy.clipboard

import com.fasterxml.jackson.databind.ObjectMapper
import io.quarkus.test.junit.QuarkusTest
import jakarta.inject.Inject
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

@QuarkusTest
class ClipStoreTest {

    @Inject
    lateinit var store: ClipStore

    @Inject
    lateinit var config: ClipboardConfig

    @Inject
    lateinit var objectMapper: ObjectMapper

    @Test
    fun `restores the latest clip after a restart`() {
        val saved = store.save("survives restarts".byteInputStream(), "text/plain", null)

        val restarted = ClipStore(config, objectMapper)

        val opened = restarted.open()!!
        assertEquals(saved, opened.clip)
        assertEquals("survives restarts", opened.content.use { it.readAllBytes().toString(Charsets.UTF_8) })
    }
}
