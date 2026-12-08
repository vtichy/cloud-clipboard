package com.vtichy.clipboard

import io.quarkus.test.junit.QuarkusTest
import io.restassured.RestAssured
import io.restassured.RestAssured.given
import io.restassured.config.EncoderConfig.encoderConfig
import io.restassured.specification.RequestSpecification
import org.hamcrest.Matchers.equalTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals

@QuarkusTest
class ClipResourceTest {

    private val pngBytes = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 0x00, 0x7F)

    @BeforeEach
    fun clearClipboard() {
        // Send media types exactly as given instead of appending a default charset.
        RestAssured.config = RestAssured.config()
            .encoderConfig(encoderConfig().appendDefaultContentCharsetToContentTypeIfUndefined(false))

        authorized().delete("/api/clip").then().statusCode(204)
    }

    @Test
    fun `returns pushed text exactly as it was copied`() {
        val text = "first line\n  second line with ünïcode ✓\n"

        pushClip(text.toByteArray(), "text/plain;charset=utf-8")

        val pulled = authorized().get("/api/clip").then()
            .statusCode(200)
            .header("Content-Type", "text/plain;charset=utf-8")
            .extract().asByteArray()
        assertEquals(text, pulled.toString(Charsets.UTF_8))
    }

    @Test
    fun `returns a pushed image with its media type and filename`() {
        pushClip(pngBytes, "image/png", filename = "screen shot.png")

        val pulled = authorized().get("/api/clip").then()
            .statusCode(200)
            .header("Content-Type", "image/png")
            .header("Content-Length", pngBytes.size.toString())
            .header("X-Clip-Filename", "screen%20shot.png")
            .header("Content-Disposition", "inline; filename=\"screen shot.png\"; filename*=UTF-8''screen%20shot.png")
            .extract().asByteArray()
        assertContentEquals(pngBytes, pulled)
    }

    @Test
    fun `describes the current clip without downloading it`() {
        pushClip(pngBytes, "video/mp4", filename = "clip.mp4")

        authorized().get("/api/clip/metadata").then()
            .statusCode(200)
            .body("mediaType", equalTo("video/mp4"))
            .body("filename", equalTo("clip.mp4"))
            .body("sizeBytes", equalTo(pngBytes.size))
    }

    @Test
    fun `serves only the most recently pushed clip`() {
        pushClip("older".toByteArray(), "text/plain")
        pushClip("newer".toByteArray(), "text/plain")

        authorized().get("/api/clip").then().statusCode(200).body(equalTo("newer"))
    }

    @Test
    fun `keeps only the file name when a path is submitted`() {
        pushClip(pngBytes, "image/png", filename = "../../etc/passwd")

        authorized().get("/api/clip/metadata").then().body("filename", equalTo("passwd"))
    }

    @Test
    fun `stores uploads without a media type as binary data`() {
        authorized().body(pngBytes).put("/api/clip").then().statusCode(201)

        authorized().get("/api/clip").then().header("Content-Type", "application/octet-stream")
    }

    @Test
    fun `reports an empty clipboard after it is cleared`() {
        pushClip("secret".toByteArray(), "text/plain")

        authorized().delete("/api/clip").then().statusCode(204)

        authorized().get("/api/clip").then().statusCode(404)
        authorized().get("/api/clip/metadata").then().statusCode(404)
    }

    @Test
    fun `rejects a clip over the size limit and keeps the previous one`() {
        pushClip("kept".toByteArray(), "text/plain")

        authorized().contentType("application/octet-stream").body(ByteArray(2048)).put("/api/clip").then()
            .statusCode(413)

        authorized().get("/api/clip").then().statusCode(200).body(equalTo("kept"))
    }

    @Test
    fun `rejects requests without the token`() {
        given().get("/api/clip").then().statusCode(401)
        given().auth().oauth2("wrong-token").contentType("text/plain").body("intrusion").put("/api/clip").then()
            .statusCode(401)
    }

    @Test
    fun `serves the web page without the token`() {
        given().get("/").then().statusCode(200).header("Content-Type", "text/html;charset=UTF-8")
    }

    private fun pushClip(content: ByteArray, mediaType: String, filename: String? = null) {
        val request = authorized().contentType(mediaType).body(content)
        filename?.let { request.queryParam("filename", it) }
        request.put("/api/clip").then().statusCode(201)
    }

    private fun authorized(): RequestSpecification = given().auth().oauth2("test-token")
}
