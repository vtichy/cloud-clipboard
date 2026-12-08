package com.vtichy.clipboard

import jakarta.ws.rs.container.ContainerRequestContext
import jakarta.ws.rs.core.HttpHeaders
import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.jboss.resteasy.reactive.server.ServerRequestFilter
import java.security.MessageDigest

class TokenFilter(private val config: ClipboardConfig) {

    @ServerRequestFilter
    fun requireToken(request: ContainerRequestContext): Response? {
        if (!request.uriInfo.path.startsWith("/api/")) return null

        val presentedToken = request.getHeaderString(HttpHeaders.AUTHORIZATION)?.removePrefix("Bearer ")
        if (presentedToken != null && isValid(presentedToken)) return null

        return Response.status(Response.Status.UNAUTHORIZED)
            .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
            .type(MediaType.APPLICATION_JSON)
            .entity(mapOf("message" to "Missing or invalid token"))
            .build()
    }

    private fun isValid(presentedToken: String): Boolean =
        MessageDigest.isEqual(presentedToken.toByteArray(), config.token().toByteArray())
}
