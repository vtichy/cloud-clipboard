package com.vtichy.clipboard

import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import jakarta.ws.rs.ext.ExceptionMapper
import jakarta.ws.rs.ext.Provider

@Provider
class ClipTooLargeMapper : ExceptionMapper<ClipTooLargeException> {

    override fun toResponse(exception: ClipTooLargeException): Response =
        Response.status(Response.Status.REQUEST_ENTITY_TOO_LARGE)
            .type(MediaType.APPLICATION_JSON)
            .entity(mapOf("message" to exception.message, "maxSizeBytes" to exception.maxSizeBytes))
            .build()
}
