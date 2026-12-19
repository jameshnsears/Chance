package com.github.jameshnsears.chance.domain.model

import java.io.IOException
import java.io.InputStream

@Suppress("MagicNumber")
object SvgConverter {
    const val MAX_SVG_LENGTH = 5242880 // 5 MB

    fun escape(svg: String): String = svg.trim()

    fun unescape(escapedSvg: String): String = escapedSvg.trim()

    fun isSvg(value: String): Boolean {
        val trimmed = value.trim()
        return (trimmed.startsWith("<svg") || trimmed.startsWith("<?xml")) &&
            trimmed.contains("<svg", ignoreCase = true)
    }

    class LimitedInputStream(
        private val inputStream: InputStream,
        private val maxSize: Long,
    ) : InputStream() {
        private var totalBytesRead = 0L

        override fun read(): Int {
            val b = inputStream.read()
            if (b != -1) {
                totalBytesRead++
                enforceSizeLimit()
            }
            return b
        }

        override fun read(
            b: ByteArray,
            off: Int,
            len: Int,
        ): Int {
            val bytesRead = inputStream.read(b, off, len)
            if (bytesRead != -1) {
                totalBytesRead += bytesRead
                enforceSizeLimit()
            }
            return bytesRead
        }

        private fun enforceSizeLimit() {
            if (totalBytesRead > maxSize) {
                throw IOException("Input stream exceeds maximum allowed size of $maxSize bytes")
            }
        }

        override fun close() {
            inputStream.close()
        }
    }
}
