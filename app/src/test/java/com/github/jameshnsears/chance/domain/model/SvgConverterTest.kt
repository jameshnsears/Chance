package com.github.jameshnsears.chance.domain.model

import com.github.jameshnsears.chance.domain.Validator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream

class SvgConverterTest {
    @Test
    fun isSvgValid() {
        assertTrue(SvgConverter.isSvg("<svg viewBox=\"0 0 100 100\"></svg>"))
        assertTrue(SvgConverter.isSvg("<?xml version=\"1.0\"?><svg></svg>"))
        assertTrue(SvgConverter.isSvg("  <svg></svg>  "))
    }

    @Test
    fun isSvgInvalid() {
        assertFalse(SvgConverter.isSvg("not-an-svg"))
        assertFalse(SvgConverter.isSvg("<html></html>"))
        assertFalse(SvgConverter.isSvg(""))
    }

    @Test
    fun escapeAndUnescape() {
        val svg = "<svg viewBox=\"0 0 100 100\"><circle cx=\"50\" cy=\"50\" r=\"40\"/></svg>"
        val escaped = SvgConverter.escape(svg)
        val unescaped = SvgConverter.unescape(escaped)
        assertEquals(svg, unescaped)
    }

    @Test
    fun justUnderLimit() {
        val svg = "<svg>" + "a".repeat(100) + "</svg>"
        assertTrue(SvgConverter.isSvg(svg))
        assertTrue(svg.length <= SvgConverter.MAX_SVG_LENGTH)
        val image = Image(uuid = "12345678-1234-1234-1234-123456789012", svg = svg)
        val errors = Validator.validate(image)
        assertTrue(errors.isEmpty())

        val inputStream = ByteArrayInputStream(svg.toByteArray())
        val limited = SvgConverter.LimitedInputStream(inputStream, SvgConverter.MAX_SVG_LENGTH.toLong())
        val readText = limited.bufferedReader().use { it.readText() }
        assertEquals(svg, readText)
    }

    @Test
    fun overLimit() {
        val largeSvg = "<svg>" + "a".repeat(50) + "</svg>"
        val image = Image(uuid = "12345678-1234-1234-1234-123456789012", svg = "<svg>" + "a".repeat(SvgConverter.MAX_SVG_LENGTH + 1) + "</svg>")
        val errors = Validator.validate(image)
        assertFalse(errors.isEmpty())

        val inputStream = ByteArrayInputStream(largeSvg.toByteArray())
        val limited = SvgConverter.LimitedInputStream(inputStream, 10L)
        assertThrows(IOException::class.java) {
            limited.bufferedReader().use { reader ->
                val readText = reader.readText()
                check(readText.isNotEmpty())
            }
        }
    }

    @Test
    fun providerIoFailure() {
        val inputStream: InputStream? = null
        val content =
            inputStream?.let {
                SvgConverter.LimitedInputStream(it, 100L).bufferedReader().use { r -> r.readText() }
            }
        assertEquals(null, content)
    }

    @Test
    fun imageBytesAreStoredAndPreserveSvgContent() {
        val svg = "  <svg></svg>  "
        val image = Image(uuid = "123", svg = svg)
        val bytes1 = image.bytes
        val bytes2 = image.bytes
        assertSame(bytes1, bytes2)
        assertEquals(svg, bytes1.decodeToString())

        val nullSvgImage = Image(uuid = "456", svg = null)
        assertEquals(0, nullSvgImage.bytes.size)
    }
}
