package io.appfactory.solararc.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File

object ShareExportHelper {
    fun prepareTextFile(context: Context, fileName: String, content: String): Uri? = runCatching {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, fileName)
        outFile.writeText(content, Charsets.UTF_8)
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile,
        )
    }.getOrNull()

    fun launchFileShareChooser(
        context: Context,
        uri: Uri,
        mimeType: String,
        previewText: String,
        chooserTitle: String,
    ): Boolean = runCatching {
        val sendIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, previewText.take(4_000))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }

        val chooser =
            Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun shareTextFile(
        context: Context,
        fileName: String,
        mimeType: String,
        content: String,
        chooserTitle: String,
    ): Boolean {
        val uri = prepareTextFile(context, fileName, content) ?: return false
        return launchFileShareChooser(
            context = context,
            uri = uri,
            mimeType = mimeType,
            previewText = content,
            chooserTitle = chooserTitle,
        )
    }

    fun sharePlainText(context: Context, subject: String, text: String, chooserTitle: String): Boolean = runCatching {
        val sendIntent =
            Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_SUBJECT, subject)
                putExtra(Intent.EXTRA_TEXT, text)
            }
        val chooser =
            Intent.createChooser(sendIntent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        context.startActivity(chooser)
        true
    }.getOrDefault(false)

    fun clearExportCache(context: Context): Int = runCatching {
        val exportDir = File(context.cacheDir, "exports")
        if (!exportDir.exists()) return@runCatching 0
        val files = exportDir.listFiles().orEmpty()
        var deleted = 0
        files.forEach { file ->
            if (file.delete()) deleted++
        }
        deleted
    }.getOrDefault(0)
}
