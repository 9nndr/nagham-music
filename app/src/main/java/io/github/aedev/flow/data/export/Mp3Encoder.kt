package io.github.aedev.flow.data.export

import de.sciss.jump3r.mp3.BitStream
import de.sciss.jump3r.mp3.GainAnalysis
import de.sciss.jump3r.mp3.GetAudio
import de.sciss.jump3r.mp3.ID3Tag
import de.sciss.jump3r.mp3.Lame
import de.sciss.jump3r.mp3.LameGlobalFlags
import de.sciss.jump3r.mp3.Parse
import de.sciss.jump3r.mp3.Presets
import de.sciss.jump3r.mp3.Quantize
import de.sciss.jump3r.mp3.QuantizePVT
import de.sciss.jump3r.mp3.Reservoir
import de.sciss.jump3r.mp3.Takehiro
import de.sciss.jump3r.mp3.VBRTag
import de.sciss.jump3r.mp3.Version
import de.sciss.jump3r.mpg.Common
import de.sciss.jump3r.mpg.Interface
import de.sciss.jump3r.mpg.MPGLib
import java.io.OutputStream

/**
 * LAME, in pure Java (jump3r), wired the way its own wrapper does but without the javax.sound
 * classes Android does not ship. Feed it interleaved 16-bit little-endian PCM and it writes MP3
 * frames to [out]; nothing else in the app grows for it.
 */
internal class Mp3Encoder(
    private val sampleRate: Int,
    private val channels: Int,
    bitrateKbps: Int = DEFAULT_BITRATE_KBPS,
) {
    private val lame = Lame()
    private val gfp: LameGlobalFlags
    private val pcm = ByteArray(PCM_BYTES)
    private var pcmFill = 0
    private val mp3 = ByteArray(MP3_BYTES)

    init {
        val gain = GainAnalysis()
        val stream = BitStream()
        val presets = Presets()
        val quantizePvt = QuantizePVT()
        val quantize = Quantize()
        val vbrTag = VBRTag()
        val version = Version()
        val id3 = ID3Tag()
        val reservoir = Reservoir()
        val takehiro = Takehiro()
        val parse = Parse()
        val mpg = MPGLib()
        val intf = Interface()
        val common = Common()
        val audio = GetAudio()

        lame.setModules(gain, stream, presets, quantizePvt, quantize, vbrTag, version, id3, mpg)
        stream.setModules(gain, mpg, version, vbrTag)
        id3.setModules(stream, version)
        presets.setModules(lame)
        quantize.setModules(stream, reservoir, quantizePvt, takehiro)
        quantizePvt.setModules(takehiro, reservoir, lame.enc.psy)
        reservoir.setModules(stream)
        takehiro.setModules(quantizePvt)
        vbrTag.setModules(lame, stream, version)
        audio.setModules(parse, mpg)
        parse.setModules(version, id3, presets)
        mpg.setModules(intf, common)
        intf.setModules(vbrTag, common)

        gfp = lame.lame_init()
        gfp.num_channels = channels
        gfp.in_samplerate = sampleRate
        gfp.brate = bitrateKbps
        gfp.quality = QUALITY_HIGH
        // The app writes its own ID3v2 tag with the song's name, artist, album and cover.
        gfp.write_id3tag_automatic = false
        val result = lame.lame_init_params(gfp)
        check(result >= 0) { "LAME refused $sampleRate Hz / $channels channels (returned $result)" }
    }

    /** Interleaved 16-bit little-endian PCM, any length; frames are aligned internally. */
    fun write(pcmBytes: ByteArray, length: Int, out: OutputStream) {
        var offset = 0
        while (offset < length) {
            val take = minOf(pcm.size - pcmFill, length - offset)
            System.arraycopy(pcmBytes, offset, pcm, pcmFill, take)
            pcmFill += take
            offset += take
            if (pcmFill == pcm.size) {
                encode(pcm.size, out)
                pcmFill = 0
            }
        }
    }

    fun finish(out: OutputStream) {
        if (pcmFill > 0) encode(pcmFill, out)
        pcmFill = 0
        val written = lame.lame_encode_flush(gfp, mp3, 0, mp3.size)
        if (written > 0) out.write(mp3, 0, written)
    }

    fun close() {
        runCatching { lame.lame_close(gfp) }
    }

    private fun encode(bytes: Int, out: OutputStream) {
        val bytesPerSample = 2
        val frames = bytes / (bytesPerSample * channels)
        if (frames <= 0) return
        val left = IntArray(frames)
        val right = IntArray(frames)
        var index = 0
        for (frame in 0 until frames) {
            val l = (pcm[index].toInt() and 0xFF) or (pcm[index + 1].toInt() shl 8)
            index += 2
            left[frame] = l.toShort().toInt() shl 16
            right[frame] =
                if (channels == 2) {
                    val r = (pcm[index].toInt() and 0xFF) or (pcm[index + 1].toInt() shl 8)
                    index += 2
                    r.toShort().toInt() shl 16
                } else {
                    left[frame]
                }
        }
        val written = lame.lame_encode_buffer_int(gfp, left, right, frames, mp3, 0, mp3.size)
        if (written > 0) out.write(mp3, 0, written)
    }

    private companion object {
        const val DEFAULT_BITRATE_KBPS = 192
        const val QUALITY_HIGH = 2
        const val PCM_BYTES = 16 * 1024
        const val MP3_BYTES = PCM_BYTES / 2 + 1024
    }
}
