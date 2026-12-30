package io.github.aedev.flow.data.export

import android.content.ContentValues
import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import dagger.hilt.android.qualifiers.ApplicationContext
import io.github.aedev.flow.data.video.downloader.tags.DownloadTagReader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Turns one downloaded song into an MP3 next to it: the same audio decoded by the platform,
 * re-encoded by [Mp3Encoder], and given the song's own name, artist, album and cover in an ID3 tag.
 * Nothing is uploaded and nothing else in the app changes.
 */
@Singleton
class Mp3Exporter
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val tagReader: DownloadTagReader,
    ) {
        /** The path or uri of the new MP3, or null when the file could not be converted. */
        suspend fun export(sourcePath: String): String? =
            withContext(Dispatchers.IO) {
                if (sourcePath.isBlank()) return@withContext null
                if (sourcePath.substringAfterLast('.', "").equals("mp3", ignoreCase = true)) return@withContext null
                val info = audioInfo(sourcePath) ?: return@withContext null
                val tags = runCatching { tagReader.read(uriOf(sourcePath)) }.getOrNull()
                val sourceFile = sourcePath.takeIf { !it.startsWith("content://") }?.let(::File)
                val baseName =
                    sourceFile?.nameWithoutExtension
                        ?: displayName(sourcePath)
                        ?: "track"
                val temp = File(context.cacheDir, "mp3-export-${System.nanoTime()}.mp3")
                try {
                    FileOutputStream(temp).use { out ->
                        out.write(Id3TagWriter.build(tags?.title ?: baseName, tags?.artist, tags?.album, tags?.cover))
                        val encoder = Mp3Encoder(info.sampleRate, info.channels)
                        try {
                            decode(sourcePath, info, encoder, out)
                            encoder.finish(out)
                        } finally {
                            encoder.close()
                        }
                    }
                    if (temp.length() <= 0L) return@withContext null
                    save(temp, sourceFile, "$baseName.mp3")
                } catch (e: Exception) {
                    Log.w(TAG, "MP3 export failed for $sourcePath", e)
                    null
                } finally {
                    temp.delete()
                }
            }

        private fun uriOf(path: String): Uri = if (path.startsWith("content://")) Uri.parse(path) else Uri.fromFile(File(path))

        private fun openExtractor(path: String): MediaExtractor {
            val extractor = MediaExtractor()
            if (path.startsWith("content://")) {
                extractor.setDataSource(context, Uri.parse(path), null)
            } else {
                extractor.setDataSource(path)
            }
            return extractor
        }

        private fun audioInfo(path: String): AudioInfo? {
            val extractor =
                try {
                    openExtractor(path)
                } catch (e: Exception) {
                    Log.w(TAG, "cannot open $path", e)
                    return null
                }
            return try {
                for (index in 0 until extractor.trackCount) {
                    val format = extractor.getTrackFormat(index)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                    if (!mime.startsWith("audio/")) continue
                    return AudioInfo(
                        trackIndex = index,
                        mime = mime,
                        sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                        channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 2),
                    )
                }
                null
            } catch (e: Exception) {
                Log.w(TAG, "no audio track in $path", e)
                null
            } finally {
                extractor.release()
            }
        }

        private fun decode(
            path: String,
            info: AudioInfo,
            encoder: Mp3Encoder,
            out: OutputStream,
        ) {
            val extractor = openExtractor(path)
            val codec = MediaCodec.createDecoderByType(info.mime)
            try {
                extractor.selectTrack(info.trackIndex)
                codec.configure(extractor.getTrackFormat(info.trackIndex), null, null, 0)
                codec.start()
                val bufferInfo = MediaCodec.BufferInfo()
                var inputDone = false
                var outputDone = false
                var guard = 0
                while (!outputDone && guard++ < MAX_LOOPS) {
                    if (!inputDone) {
                        val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                        if (inputIndex >= 0) {
                            val input = codec.getInputBuffer(inputIndex)
                            val size = if (input == null) -1 else extractor.readSampleData(input, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inputIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime, 0)
                                extractor.advance()
                            }
                        }
                    }
                    val outputIndex = codec.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                    if (outputIndex >= 0) {
                        val buffer = codec.getOutputBuffer(outputIndex)
                        if (buffer != null && bufferInfo.size > 0) {
                            buffer.position(bufferInfo.offset)
                            buffer.limit(bufferInfo.offset + bufferInfo.size)
                            val chunk = ByteArray(bufferInfo.size)
                            buffer.get(chunk)
                            encoder.write(chunk, chunk.size, out)
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) outputDone = true
                    }
                }
            } finally {
                runCatching { codec.stop() }
                codec.release()
                extractor.release()
            }
        }

        /** Beside the song when it is a plain file, otherwise in the phone's music library. */
        private fun save(
            temp: File,
            source: File?,
            name: String,
        ): String? {
            val folder = source?.parentFile
            if (folder != null && folder.isDirectory && folder.canWrite()) {
                val target = unique(folder, name)
                temp.copyTo(target, overwrite = false)
                MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf(MIME_MP3), null)
                return target.absolutePath
            }
            return saveToMusic(temp, name)
        }

        private fun saveToMusic(
            temp: File,
            name: String,
        ): String? =
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val values =
                        ContentValues().apply {
                            put(MediaStore.Audio.Media.DISPLAY_NAME, name)
                            put(MediaStore.Audio.Media.MIME_TYPE, MIME_MP3)
                            put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Nagham")
                            put(MediaStore.Audio.Media.IS_PENDING, 1)
                        }
                    val uri = context.contentResolver.insert(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, values)
                    if (uri == null) return null
                    val stream = context.contentResolver.openOutputStream(uri)
                    if (stream == null) {
                        context.contentResolver.delete(uri, null, null)
                        return null
                    }
                    stream.use { output -> temp.inputStream().use { input -> input.copyTo(output) } }
                    values.clear()
                    values.put(MediaStore.Audio.Media.IS_PENDING, 0)
                    context.contentResolver.update(uri, values, null, null)
                    uri.toString()
                } else {
                    val folder = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MUSIC), "Nagham")
                    if (!folder.isDirectory && !folder.mkdirs()) return null
                    val target = unique(folder, name)
                    temp.copyTo(target, overwrite = false)
                    MediaScannerConnection.scanFile(context, arrayOf(target.absolutePath), arrayOf(MIME_MP3), null)
                    target.absolutePath
                }
            } catch (e: Exception) {
                Log.w(TAG, "MP3 could not be saved", e)
                null
            }

        private fun unique(
            folder: File,
            name: String,
        ): File {
            val base = name.substringBeforeLast('.')
            val extension = name.substringAfterLast('.', "mp3")
            var candidate = File(folder, name)
            var index = 2
            while (candidate.exists()) {
                candidate = File(folder, "$base ($index).$extension")
                index++
            }
            return candidate
        }

        private fun displayName(path: String): String? =
            runCatching {
                context.contentResolver.query(Uri.parse(path), arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (!cursor.moveToFirst()) return@use null
                    val column = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (column < 0) null else cursor.getString(column)
                }?.substringBeforeLast('.')
            }.getOrNull()

        private data class AudioInfo(
            val trackIndex: Int,
            val mime: String,
            val sampleRate: Int,
            val channels: Int,
        )

        private companion object {
            const val TAG = "Mp3Exporter"
            const val MIME_MP3 = "audio/mpeg"
            const val TIMEOUT_US = 10_000L
            const val MAX_LOOPS = 200_000
        }
    }
