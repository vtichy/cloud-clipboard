package com.vtichy.clipboard

import java.time.Instant

data class Clip(
    val id: String,
    val mediaType: String,
    val filename: String?,
    val sizeBytes: Long,
    val createdAt: Instant,
)
