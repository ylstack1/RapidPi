package opensec.rapidpi.app.engine

import java.io.File
import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/**
 * One line per step of the engine's startup, written as it happens. A death the app cannot catch (a native one, or an
 * [Error]) leaves nothing in logcat that a phone can read, so a launch that closes itself says only "it died". This
 * file says where: its last line is the step that did not finish. Every line is plain text, kept in the app's internal
 * files dir and in its external one, where a file manager can read it (`Android/data/in.opensec.rapidpi/files/`).
 */
object EngineTrace {
    /** The trace file's name. */
    const val FILE = "engine-trace.txt"

    /** A trace older than this many bytes is dropped whole: one line covers a launch many times over. */
    private const val MAX_BYTES = 256 * 1024

    private val clock = DateTimeFormatter.ofPattern("HH:mm:ss.SSS").withZone(ZoneOffset.UTC)

    /** Appends [message] with a wall-clock time to [FILE] in each of [dirs] that accepts it. Never throws. */
    fun step(dirs: List<File>, message: String) {
        val line = "${clock.format(Instant.now())} $message\n"
        for (dir in dirs) {
            runCatching {
                dir.mkdirs()
                val file = File(dir, FILE)
                if (file.length() > MAX_BYTES) file.delete()
                file.appendText(line)
            }
        }
    }
}