package io.github.aedev.flow.data.export

import java.io.ByteArrayOutputStream

/**
 * A minimal ID3v2.3 tag: the song's name, artist, album and cover, so the MP3 shows the same
 * identity in every player as the download it came from. Text is written as UTF-16 with a byte
 * order mark, which v2.3 readers agree on; the cover keeps whatever image type it already is.
 */
internal object Id3TagWriter {
    fun build(
        title: String?,
        artist: String?,
        album: String?,
        cover: ByteArray?,
    ): ByteArray {
        val frames = ByteArrayOutputStream()
        textFrame("TIT2", title)?.let { frames.write(it) }
        textFrame("TPE1", artist)?.let { frames.write(it) }
        textFrame("TALB", album)?.let { frames.write(it) }
        pictureFrame(cover)?.let { frames.write(it) }
        val body = frames.toByteArray()
        val out = ByteArrayOutputStream(body.size + 10)
        out.write("ID3".toByteArray(Charsets.ISO_8859_1))
        out.write(3) // v2.3
        out.write(0)
        out.write(0) // no flags
        out.write(syncSafe(body.size))
        out.write(body)
        return out.toByteArray()
    }

    private fun textFrame(
        id: String,
        value: String?,
    ): ByteArray? {
        val text = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val payload = ByteArrayOutputStream()
        payload.write(ENCODING_UTF16)
        payload.write(0xFF)
        payload.write(0xFE)
        payload.write(text.toByteArray(Charsets.UTF_16LE))
        return frame(id, payload.toByteArray())
    }

    private fun pictureFrame(cover: ByteArray?): ByteArray? {
        if (cover == null || cover.isEmpty()) return null
        val payload = ByteArrayOutputStream()
        payload.write(ENCODING_ISO) // the description is Latin-1, as v2.3 expects
        payload.write(mimeOf(cover).toByteArray(Charsets.ISO_8859_1))
        payload.write(0)
        payload.write(PICTURE_TYPE_FRONT_COVER)
        payload.write(0) // empty description
        payload.write(cover)
        return frame("APIC", payload.toByteArray())
    }

    private fun mimeOf(cover: ByteArray): String =
        if (cover.size > 3 && cover[0] == 0x89.toByte() && cover[1] == 'P'.code.toByte()) "image/png" else "image/jpeg"

    private fun frame(
        id: String,
        payload: ByteArray,
    ): ByteArray {
        val out = ByteArrayOutputStream(payload.size + 10)
        out.write(id.toByteArray(Charsets.ISO_8859_1))
        out.write((payload.size ushr 24) and 0xFF)
        out.write((payload.size ushr 16) and 0xFF)
        out.write((payload.size ushr 8) and 0xFF)
        out.write(payload.size and 0xFF)
        out.write(0)
        out.write(0)
        out.write(payload)
        return out.toByteArray()
    }

    private fun syncSafe(value: Int): ByteArray =
        byteArrayOf(
            ((value ushr 21) and 0x7F).toByte(),
            ((value ushr 14) and 0x7F).toByte(),
            ((value ushr 7) and 0x7F).toByte(),
            (value and 0x7F).toByte(),
        )

    private const val ENCODING_ISO = 0
    private const val ENCODING_UTF16 = 1
    private const val PICTURE_TYPE_FRONT_COVER = 3
}
