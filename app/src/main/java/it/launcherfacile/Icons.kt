package it.launcherfacile

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.util.LruCache

/**
 * Trasforma l'icona di un'app in una sagoma bianca, nello stile dei riquadri di
 * Windows Phone. Se l'icona non si presta (per esempio e' un quadrato pieno, che
 * diventerebbe una macchia bianca) si tiene l'icona originale: meglio un'icona a
 * colori che un riquadro illeggibile.
 */
object Icons {

    private const val RENDER_SIZE = 192
    private val cache = LruCache<String, Bitmap>(80)

    /** Restituisce la versione bianca, oppure null se conviene usare l'originale. */
    fun whiteGlyph(key: String, source: Drawable): Bitmap? {
        cache.get(key)?.let { return it }

        val layer = glyphLayer(source)
        val bmp = try {
            toBitmap(layer, RENDER_SIZE)
        } catch (_: Exception) {
            return null
        }

        val bounds = alphaBounds(bmp) ?: return null
        val left = bounds.left
        val top = bounds.top
        val right = bounds.right
        val bottom = bounds.bottom
        val w = right - left + 1
        val h = bottom - top + 1
        if (w < 8 || h < 8) return null

        // Quanto e' "piena" la sagoma: un'icona quadrata piena non va bene in bianco.
        if (fillRatio(bmp, left, top, right, bottom) > 0.88f) return null

        val cropped = Bitmap.createBitmap(bmp, left, top, w, h)
        val white = tintWhite(cropped)
        cache.put(key, white)
        return white
    }

    /** Dipinge di bianco un disegno vettoriale (le icone interne del launcher). */
    fun paintWhite(d: Drawable): Drawable {
        val copy = d.mutate()
        copy.colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
        return copy
    }

    fun clearCache() = cache.evictAll()

    /**
     * Da un'icona adattiva si prende solo il livello in primo piano (o quello
     * monocromatico, se il telefono lo espone): e' il disegno vero, senza lo
     * sfondo colorato che coprirebbe tutto il riquadro.
     */
    private fun glyphLayer(source: Drawable): Drawable {
        if (source is AdaptiveIconDrawable) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                source.monochrome?.let { return it }
            }
            source.foreground?.let { return it }
        }
        return source
    }

    private fun toBitmap(d: Drawable, size: Int): Bitmap {
        if (d is BitmapDrawable && d.bitmap != null) {
            return d.bitmap.copy(Bitmap.Config.ARGB_8888, false)
        }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        d.setBounds(0, 0, size, size)
        d.draw(canvas)
        return bmp
    }

    private data class Bounds(val left: Int, val top: Int, val right: Int, val bottom: Int)


    /** Rettangolo che contiene i pixel non trasparenti. */
    private fun alphaBounds(bmp: Bitmap): Bounds? {
        val w = bmp.width
        val h = bmp.height
        if (w <= 0 || h <= 0) return null
        val row = IntArray(w)
        var left = w
        var top = h
        var right = -1
        var bottom = -1
        for (y in 0 until h) {
            bmp.getPixels(row, 0, w, 0, y, w, 1)
            for (x in 0 until w) {
                if (Color.alpha(row[x]) > 24) {
                    if (x < left) left = x
                    if (x > right) right = x
                    if (y < top) top = y
                    if (y > bottom) bottom = y
                }
            }
        }
        if (right < 0 || bottom < 0) return null
        return Bounds(left, top, right, bottom)
    }

    private fun fillRatio(bmp: Bitmap, left: Int, top: Int, right: Int, bottom: Int): Float {
        val w = right - left + 1
        val h = bottom - top + 1
        val row = IntArray(w)
        var opaque = 0L
        for (y in top..bottom) {
            bmp.getPixels(row, 0, w, left, y, w, 1)
            for (x in 0 until w) if (Color.alpha(row[x]) > 160) opaque++
        }
        return opaque.toFloat() / (w.toLong() * h.toLong()).toFloat()
    }

    private fun tintWhite(src: Bitmap): Bitmap {
        val out = Bitmap.createBitmap(src.width, src.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        paint.colorFilter = PorterDuffColorFilter(Color.WHITE, PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(src, 0f, 0f, paint)
        return out
    }
}
