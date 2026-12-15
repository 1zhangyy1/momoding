package app.momoding.apps

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException
import java.security.SecureRandom

/**
 * Apps' widgets as drawn, for the home screen to read (AppWidget). Open to whoever asks, so a
 * launcher needs no grant — one a reinstall, a restart or a launcher of many processes would lose —
 * and so it serves nothing but these pictures: read only, each under a name no one can guess.
 */
class WidgetPictures : ContentProvider() {

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        if (mode != "r") throw SecurityException("read only")
        val name = uri.lastPathSegment?.takeIf(NAME::matches) ?: throw FileNotFoundException(uri.toString())
        val file = File(dir(context!!), name).takeIf { it.isFile } ?: throw FileNotFoundException(name)
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri) = "image/png"
    override fun onCreate() = true
    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, args: Array<out String>?, sort: String?): Cursor? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun update(uri: Uri, values: ContentValues?, selection: String?, args: Array<out String>?) = 0
    override fun delete(uri: Uri, selection: String?, args: Array<out String>?) = 0

    companion object {
        private val NAME = Regex("^\\d+-(light|dark)-[0-9a-f]{32}\\.png$")
        private val random = SecureRandom()

        fun dir(context: Context) = File(context.filesDir, "momoding-app-data/widgets").also { it.mkdirs() }

        /** A new picture of widget [id] in [theme]: a name of its own, so the launcher reads it afresh. */
        fun next(context: Context, id: Int, theme: String): File =
            File(dir(context), "$id-$theme-" + ByteArray(16).also(random::nextBytes).joinToString("") { "%02x".format(it) } + ".png")

        fun uri(context: Context, file: File): Uri = Uri.parse("content://${context.packageName}.widgets/${file.name}")
    }
}
