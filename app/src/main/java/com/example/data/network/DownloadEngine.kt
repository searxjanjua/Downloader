package com.example.data.network

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.MediaStore
import com.example.model.DownloadDestination
import com.example.model.MediaKind
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream

data class DownloadChunkUpdate(
    val bytesDownloaded: Long,
    val totalBytes: Long,
    val speedBytesPerSec: Double,
    val etaSeconds: Long?
)

data class DownloadCompletionResult(
    val savedUri: String,
    val totalBytes: Long
)

class DownloadEngine(
    private val context: Context,
    private val httpClient: OkHttpClient
) {
    private val userAgent =
        "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"

    suspend fun downloadFile(
        url: String,
        fileNameWithExt: String,
        mimeType: String,
        kind: MediaKind,
        destination: DownloadDestination,
        knownTotalBytes: Long,
        onProgress: (DownloadChunkUpdate) -> Unit
    ): DownloadCompletionResult = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()

        var createdUri: Uri? = null
        var createdLegacyFile: File? = null
        var isMediaStorePending = false

        try {
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw IllegalStateException("Server responded HTTP ${response.code}")
                }
                val body = response.body ?: throw IllegalStateException("Empty download response")
                val totalBytes = body.contentLength().takeIf { it > 0L } ?: knownTotalBytes

                val target = openOutputTarget(
                    fileNameWithExt = fileNameWithExt,
                    mimeType = mimeType,
                    kind = kind,
                    destination = destination
                )
                createdUri = target.uri
                createdLegacyFile = target.legacyFile
                isMediaStorePending = target.isPendingMediaStore

                val buffer = ByteArray(32 * 1024)
                var downloaded = 0L
                var lastReportTime = System.nanoTime()
                var lastReportBytes = 0L
                var smoothedSpeed = 0.0

                target.outputStream.use { out ->
                    body.byteStream().use { input ->
                        while (true) {
                            currentCoroutineContext().ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break
                            out.write(buffer, 0, read)
                            downloaded += read

                            val now = System.nanoTime()
                            val elapsedMs = (now - lastReportTime) / 1_000_000.0
                            if (elapsedMs >= 160.0) {
                                val deltaBytes = downloaded - lastReportBytes
                                val instantSpeed = (deltaBytes * 1000.0) / elapsedMs.coerceAtLeast(1.0)
                                smoothedSpeed = if (smoothedSpeed <= 0.0) {
                                    instantSpeed
                                } else {
                                    smoothedSpeed * 0.65 + instantSpeed * 0.35
                                }
                                val eta = if (totalBytes > 0L && smoothedSpeed > 1.0) {
                                    ((totalBytes - downloaded).coerceAtLeast(0L) / smoothedSpeed).toLong()
                                } else {
                                    null
                                }
                                onProgress(
                                    DownloadChunkUpdate(
                                        bytesDownloaded = downloaded,
                                        totalBytes = if (totalBytes > 0L) totalBytes else downloaded,
                                        speedBytesPerSec = smoothedSpeed,
                                        etaSeconds = eta
                                    )
                                )
                                lastReportTime = now
                                lastReportBytes = downloaded
                            }
                        }
                    }
                    out.flush()
                }

                // Finalize MediaStore pending flag
                if (isMediaStorePending && createdUri != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val doneValues = ContentValues().apply {
                        put(MediaStore.MediaColumns.IS_PENDING, 0)
                    }
                    context.contentResolver.update(createdUri!!, doneValues, null, null)
                }

                val finalTotal = if (totalBytes > 0L) totalBytes else downloaded
                onProgress(
                    DownloadChunkUpdate(
                        bytesDownloaded = downloaded,
                        totalBytes = finalTotal,
                        speedBytesPerSec = smoothedSpeed,
                        etaSeconds = 0L
                    )
                )

                val uriString = createdUri?.toString()
                    ?: createdLegacyFile?.let { Uri.fromFile(it).toString() }
                    ?: ""
                DownloadCompletionResult(
                    savedUri = uriString,
                    totalBytes = finalTotal
                )
            }
        } catch (t: Throwable) {
            // Cleanup partial file on failure or cancellation
            runCatching {
                when {
                    createdUri != null && destination is DownloadDestination.SafFolder -> {
                        DocumentsContract.deleteDocument(context.contentResolver, createdUri!!)
                    }
                    createdUri != null -> {
                        context.contentResolver.delete(createdUri!!, null, null)
                    }
                    createdLegacyFile != null && createdLegacyFile!!.exists() -> {
                        createdLegacyFile!!.delete()
                    }
                }
            }
            throw t
        }
    }

    private data class OutputTarget(
        val outputStream: OutputStream,
        val uri: Uri?,
        val legacyFile: File?,
        val isPendingMediaStore: Boolean
    )

    private fun openOutputTarget(
        fileNameWithExt: String,
        mimeType: String,
        kind: MediaKind,
        destination: DownloadDestination
    ): OutputTarget {
        return when (destination) {
            is DownloadDestination.SafFolder -> {
                val treeUri = Uri.parse(destination.treeUriString)
                val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
                val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
                val docUri = DocumentsContract.createDocument(
                    context.contentResolver,
                    parentDocUri,
                    mimeType,
                    fileNameWithExt
                ) ?: throw IllegalStateException("Cannot create file in selected folder.")
                val stream = context.contentResolver.openOutputStream(docUri, "w")
                    ?: throw IllegalStateException("Cannot open output stream for selected folder.")
                OutputTarget(stream, docUri, null, false)
            }

            is DownloadDestination.MediaStorePreset -> {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val (collection, baseDir) = when (destination.id) {
                        "movies" -> MediaStore.Video.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_MOVIES
                        "music" -> MediaStore.Audio.Media.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_MUSIC
                        else -> MediaStore.Downloads.EXTERNAL_CONTENT_URI to Environment.DIRECTORY_DOWNLOADS
                    }
                    // Ensure MIME matches collection if saving audio into Movies or vice-versa
                    val safeCollection = when {
                        destination.id == "movies" && kind == MediaKind.AUDIO -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
                        destination.id == "music" && kind == MediaKind.VIDEO -> MediaStore.Downloads.EXTERNAL_CONTENT_URI
                        else -> collection
                    }
                    val safeBaseDir = when {
                        safeCollection == MediaStore.Downloads.EXTERNAL_CONTENT_URI -> Environment.DIRECTORY_DOWNLOADS
                        else -> baseDir
                    }
                    val values = ContentValues().apply {
                        put(MediaStore.MediaColumns.DISPLAY_NAME, fileNameWithExt)
                        put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                        put(
                            MediaStore.MediaColumns.RELATIVE_PATH,
                            "$safeBaseDir/${destination.subFolder}"
                        )
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                    val uri = context.contentResolver.insert(safeCollection, values)
                        ?: throw IllegalStateException("Could not create MediaStore entry.")
                    val stream = context.contentResolver.openOutputStream(uri, "w")
                        ?: throw IllegalStateException("Could not open MediaStore stream.")
                    OutputTarget(stream, uri, null, true)
                } else {
                    val dirType = when (destination.id) {
                        "movies" -> Environment.DIRECTORY_MOVIES
                        "music" -> Environment.DIRECTORY_MUSIC
                        else -> Environment.DIRECTORY_DOWNLOADS
                    }
                    @Suppress("DEPRECATION")
                    val root = File(Environment.getExternalStoragePublicDirectory(dirType), destination.subFolder)
                    if (!root.exists()) root.mkdirs()
                    val uniqueFile = ensureUniqueFile(root, fileNameWithExt)
                    OutputTarget(FileOutputStream(uniqueFile), null, uniqueFile, false)
                }
            }
        }
    }

    private fun ensureUniqueFile(dir: File, fileName: String): File {
        var candidate = File(dir, fileName)
        if (!candidate.exists()) return candidate
        val dot = fileName.lastIndexOf('.')
        val base = if (dot > 0) fileName.substring(0, dot) else fileName
        val ext = if (dot > 0) fileName.substring(dot) else ""
        var index = 1
        while (candidate.exists()) {
            candidate = File(dir, "$base ($index)$ext")
            index++
        }
        return candidate
    }
}
