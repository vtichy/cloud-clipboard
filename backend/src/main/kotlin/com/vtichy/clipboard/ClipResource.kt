package com.vtichy.clipboard

import jakarta.ws.rs.Consumes
import jakarta.ws.rs.DELETE
import jakarta.ws.rs.GET
import jakarta.ws.rs.HeaderParam
import jakarta.ws.rs.PUT
import jakarta.ws.rs.Path
import jakarta.ws.rs.Produces
import jakarta.ws.rs.QueryParam
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import java.io.InputStream
import java.net.URLEncoder
import java.util.Date

@Path("/api/clip")
class ClipResource(private val store: ClipStore) {

    @PUT
    @Consumes(MediaType.WILDCARD)
    @Produces(MediaType.APPLICATION_JSON)
    fun push(
        content: InputStream,
        @HeaderParam(HttpHeaders.CONTENT_TYPE) contentType: String?,
        @QueryParam("filename") filename: String?,
    ): Response {
        val mediaType = contentType?.takeIf { it.isNotBlank() } ?: MediaType.APPLICATION_OCTET_STREAM
        val clip = store.save(content, mediaType, safeFilename(filename))
        return Response.status(Response.Status.CREATED).entity(clip).build()
    }

    @GET
    fun pull(): Response {
        val opened = store.open() ?: return emptyClipboard()
        val clip = opened.clip

        return Response.ok(opened.content, clip.mediaType)
            .header(HttpHeaders.CONTENT_LENGTH, clip.sizeBytes)
            .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(clip.filename))
            .header(HttpHeaders.LAST_MODIFIED, Date.from(clip.createdAt))
            .header(HttpHeaders.CACHE_CONTROL, "no-store")
            .header(CLIP_ID_HEADER, clip.id)
            .header(CLIP_FILENAME_HEADER, clip.filename?.let(::percentEncode))
            .build()
    }

    @GET
    @Path("/metadata")
    @Produces(MediaType.APPLICATION_JSON)
    fun metadata(): Response {
        val clip = store.current() ?: return emptyClipboard()
        return Response.ok(clip).header(HttpHeaders.CACHE_CONTROL, "no-store").build()
    }

    @DELETE
    fun clear(): Response {
        store.clear()
        return Response.noContent().build()
    }

    private fun emptyClipboard(): Response =
        Response.status(Response.Status.NOT_FOUND)
            .type(MediaType.APPLICATION_JSON)
            .entity(mapOf("message" to "The clipboard is empty"))
            .build()

    /** Keeps only the last path segment so a client cannot smuggle a directory into the name. */
    private fun safeFilename(filename: String?): String? =
        filename
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.filterNot { it.isISOControl() }
            ?.trim()
            ?.take(255)
            ?.takeIf { it.isNotEmpty() && it != "." && it != ".." }

    private fun contentDisposition(filename: String?): String {
        if (filename == null) return "inline"

        val asciiFallback = filename.map { if (it.code in 32..126 && it != '"' && it != '\\') it else '_' }.joinToString("")
        return "inline; filename=\"$asciiFallback\"; filename*=UTF-8''${percentEncode(filename)}"
    }

    private fun percentEncode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8).replace("+", "%20")

    companion object {
        const val CLIP_ID_HEADER = "X-Clip-Id"
        const val CLIP_FILENAME_HEADER = "X-Clip-Filename"
    }
}
