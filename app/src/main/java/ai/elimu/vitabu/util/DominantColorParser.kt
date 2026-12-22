package ai.elimu.vitabu.util

/**
 * Converts an [ai.elimu.model.v2.gson.content.ImageGson.dominantColor] value, e.g. "135,134,115",
 * into an opaque ARGB color. Returns `null` if the value is missing or malformed.
 */
fun parseDominantColor(dominantColor: String?): Int? {
    val channels = dominantColor?.split(",")?.map { it.trim().toIntOrNull() } ?: return null
    if (channels.size != 3 || channels.any { it == null || it !in 0..255 }) {
        return null
    }
    val (red, green, blue) = channels.filterNotNull()
    return (0xFF shl 24) or (red shl 16) or (green shl 8) or blue
}
