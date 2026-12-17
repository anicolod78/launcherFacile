package it.launcherfacile

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.ContactsContract
import java.io.File
import java.io.FileOutputStream

/** Una persona della rubrica, con il primo numero di telefono trovato. */
data class ContactEntry(
    val id: Long,
    val name: String,
    val number: String
) {
    val photoName: String get() = "contatto_$id.jpg"
}

/**
 * Legge la rubrica e tiene una copia delle foto dentro la cartella dell'app,
 * cosi' il riquadro continua a mostrare il viso anche se piu' avanti il
 * permesso viene tolto.
 */
object ContactsRepo {

    private const val PHOTO_DIR = "contatti"
    private const val PHOTO_MAX = 512

    /** Tutte le persone con almeno un numero, in ordine alfabetico. */
    fun all(context: Context): List<ContactEntry> {
        val projection = arrayOf(
            ContactsContract.CommonDataKinds.Phone.CONTACT_ID,
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY,
            ContactsContract.CommonDataKinds.Phone.NUMBER
        )
        val order = ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME_PRIMARY +
            " COLLATE LOCALIZED ASC"

        val found = LinkedHashMap<Long, ContactEntry>()
        try {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                null,
                null,
                order
            )?.use { cursor ->
                val idColumn = 0
                val nameColumn = 1
                val numberColumn = 2
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    if (found.containsKey(id)) continue
                    val name = cursor.getString(nameColumn)?.trim().orEmpty()
                    val number = cursor.getString(numberColumn)?.trim().orEmpty()
                    if (name.isEmpty() || number.isEmpty()) continue
                    found[id] = ContactEntry(id, name, number)
                }
            }
        } catch (_: Exception) {
            return emptyList()
        }
        return found.values.toList()
    }

    /** Uri della foto in rubrica, per mostrarla nell'elenco di scelta. */
    fun photoUri(id: Long): Uri =
        Uri.withAppendedPath(
            ContentUris.withAppendedId(ContactsContract.Contacts.CONTENT_URI, id),
            ContactsContract.Contacts.Photo.CONTENT_DIRECTORY
        )

    fun photoFile(context: Context, fileName: String): File =
        File(File(context.filesDir, PHOTO_DIR), fileName)

    /**
     * Copia la foto del contatto nella cartella dell'app, ridimensionata.
     * Restituisce il nome del file, oppure null se la persona non ha foto.
     */
    fun copyPhoto(context: Context, contact: ContactEntry): String? {
        val source = ContentUris.withAppendedId(
            ContactsContract.Contacts.CONTENT_URI,
            contact.id
        )
        val bitmap = try {
            ContactsContract.Contacts.openContactPhotoInputStream(
                context.contentResolver,
                source,
                true
            )?.use { BitmapFactory.decodeStream(it) }
        } catch (_: Exception) {
            null
        } ?: return null

        val scaled = scale(bitmap)
        val target = photoFile(context, contact.photoName)
        return try {
            target.parentFile?.mkdirs()
            FileOutputStream(target).use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            contact.photoName
        } catch (_: Exception) {
            null
        } finally {
            if (scaled !== bitmap) scaled.recycle()
            bitmap.recycle()
        }
    }

    fun deletePhoto(context: Context, fileName: String?) {
        if (fileName.isNullOrBlank()) return
        runCatching { photoFile(context, fileName).delete() }
    }

    private fun scale(source: Bitmap): Bitmap {
        val longest = maxOf(source.width, source.height)
        if (longest <= PHOTO_MAX) return source
        val factor = PHOTO_MAX.toFloat() / longest
        return Bitmap.createScaledBitmap(
            source,
            Math.round(source.width * factor),
            Math.round(source.height * factor),
            true
        )
    }

    /** Le iniziali, per chi non ha una foto in rubrica. */
    fun initialsOf(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.isEmpty() -> "?"
            parts.size == 1 -> parts[0].take(1).uppercase()
            else -> (parts[0].take(1) + parts[1].take(1)).uppercase()
        }
    }
}
