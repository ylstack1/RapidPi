package opensec.rapidpi.app

import android.util.Log
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter

/**
 * The last fatal exception, written before the app dies. Nothing on the phone can read logcat (that needs a computer),
 * so a crash that no one can reproduce otherwise leaves no trace: the "app opens and closes" with nothing to show.
 * [write] therefore keeps the trace in the app's internal files dir and, when storage allows it, in the external one,
 * where a file manager can read it (`Android/data/in.opensec.rapidpi/files/crash-last.txt`).
 */
object CrashLog {
    /** The trace file's name, in [write]'s directories. */
    const val FILE = "crash-last.txt"

    private const val TAG = "PiBoltCrash"

    /** [thread] died of [error]: write the trace to every directory that accepts it, and log it. */
    fun write(thread: Thread, error: Throwable, version: String, dirs: List<File>) {
        val text = render(thread, error, version)
        Log.e(TAG, "fatal in ${thread.name}\n$text")
        for (dir in dirs) {
            runCatching {
                dir.mkdirs()
                File(dir, FILE).writeText(text)
            }
        }
    }

    /** One trace file's text: the app version and the thread first, then the stack. */
    fun render(thread: Thread, error: Throwable, version: String): String = buildString {
        append("Rapid Pi ").append(version).append('\n')
        append("thread: ").append(thread.name).append('\n')
        append('\n')
        val out = StringWriter()
        error.printStackTrace(PrintWriter(out))
        append(out.toString())
    }
}