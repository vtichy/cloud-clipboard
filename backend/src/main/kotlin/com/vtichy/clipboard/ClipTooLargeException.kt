package com.vtichy.clipboard

class ClipTooLargeException(val maxSizeBytes: Long) :
    RuntimeException("Clip exceeds the limit of $maxSizeBytes bytes")
