package app.budgit

import android.content.Context
import androidx.core.util.AtomicFile
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream
import java.io.OutputStream

val AppJson = Json {
    ignoreUnknownKeys = true
    encodeDefaults = true
    prettyPrint = true
}

/** Stores everything in one JSON file in the app's private storage. */
class Repository(context: Context) {
    private val file = AtomicFile(File(context.filesDir, "budgit.json"))

    fun load(): AppData = try {
        AppJson.decodeFromString(AppData.serializer(), file.readFully().decodeToString())
    } catch (_: FileNotFoundException) {
        AppData()
    } catch (_: Exception) {
        // Unreadable file: keep a copy instead of silently overwriting it.
        runCatching { file.baseFile.copyTo(File(file.baseFile.parentFile, "budgit.corrupt.json"), overwrite = true) }
        AppData()
    }

    fun save(data: AppData) {
        val out = file.startWrite()
        try {
            out.write(AppJson.encodeToString(AppData.serializer(), data).toByteArray())
            file.finishWrite(out)
        } catch (e: Exception) {
            file.failWrite(out)
            throw e
        }
    }

    companion object {
        fun export(data: AppData, out: OutputStream) {
            out.write(AppJson.encodeToString(AppData.serializer(), data).toByteArray())
        }

        fun import(input: InputStream): AppData =
            AppJson.decodeFromString(AppData.serializer(), input.readBytes().decodeToString())
    }
}
