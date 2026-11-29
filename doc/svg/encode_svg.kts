import java.io.File

/**
 * Kotlin script to read SVG files in doc/svg (recursively) and write out
 * JSON-encoded string files with postfix `.encoded.json` (or specified postfix).
 *
 * Usage:
 *   kotlinc -script encode_svg.kts [directory] [postfix]
 *
 * Example:
 *   kotlinc -script encode_svg.kts
 *   kotlinc -script encode_svg.kts doc/svg .encoded.json
 *   kotlinc -script encode_svg.kts doc/svg ..encoded.json
 */

fun String.toJsonEncodedString(): String {
    val sb = StringBuilder(this.length + 16)
    sb.append('"')
    for (ch in this) {
        when (ch) {
            '\\' -> sb.append("\\\\")
            '"' -> sb.append("\\\"")
            '\b' -> sb.append("\\b")
            '\u000C' -> sb.append("\\f")
            '\n' -> sb.append("\\n")
            '\r' -> sb.append("\\r")
            '\t' -> sb.append("\\t")
            else -> {
                if (ch.code < 0x20) {
                    sb.append(String.format("\\u%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
    }
    sb.append('"')
    return sb.toString()
}

val targetDirPath = args.getOrNull(0)
val postfix = args.getOrNull(1) ?: "..encoded.json"

val baseDir = when {
    targetDirPath != null -> File(targetDirPath)
    File("doc/svg").exists() -> File("doc/svg")
    else -> File(".")
}

println("Scanning for SVG files in: ${baseDir.canonicalPath}")
println("Output postfix: $postfix")

var count = 0
baseDir.walk()
    .filter { it.isFile && it.extension.lowercase() == "svg" }
    .forEach { svgFile ->
        val svgContent = svgFile.readText(Charsets.UTF_8)
        val jsonEncoded = svgContent.toJsonEncodedString()
        val outputFile = File(svgFile.parentFile, "${svgFile.nameWithoutExtension}$postfix")
        outputFile.writeText(jsonEncoded, Charsets.UTF_8)
        println("Encoded: ${svgFile.relativeTo(baseDir)} -> ${outputFile.name}")
        count++
    }

println("Successfully processed $count SVG file(s).")
