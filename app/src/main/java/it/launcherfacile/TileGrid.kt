package it.launcherfacile

import android.content.Context
import android.util.AttributeSet
import android.view.ViewGroup

/**
 * La griglia dei riquadri.
 *
 * Ogni riquadro occupa un rettangolo di caselle: 1x1 il quadrato piccolo, 3x1
 * una fascia su tutta la riga, 2x2 un quadrato grande. I riquadri vengono messi
 * nell'ordine scelto nelle impostazioni, ciascuno nel primo posto libero
 * scorrendo riga per riga da sinistra: cosi' accanto a un quadrato grande 2x2 i
 * due quadratini successivi riempiono la colonna rimasta, senza buchi.
 *
 * Non e' una RecyclerView: i riquadri sono poche decine, stanno tutti in
 * memoria senza problemi, e una griglia a caselle con rettangoli di altezza
 * diversa e' molto piu' semplice da scrivere cosi' che dentro un gestore di
 * layout che deve anche riciclare le viste.
 */
class TileGrid @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : ViewGroup(context, attrs) {

    /** Caselle per riga. */
    var columns: Int = 3
        set(value) {
            val nuovo = value.coerceAtLeast(1)
            if (field != nuovo) {
                field = nuovo
                requestLayout()
            }
        }

    /** Spazio fra un riquadro e l'altro, in pixel. */
    var gap: Int = 0
        set(value) {
            val nuovo = value.coerceAtLeast(0)
            if (field != nuovo) {
                field = nuovo
                requestLayout()
            }
        }

    /** Lato di una casella dopo l'ultima misurazione, in pixel. */
    var cell: Int = 0
        private set

    /** Riga e colonna assegnate a ogni figlio, nello stesso ordine dei figli. */
    private val righe = ArrayList<Int>()
    private val colonne = ArrayList<Int>()

    /** Caselle gia' occupate, una riga alla volta. */
    private val occupate = ArrayList<BooleanArray>()

    class LayoutParams(var cellsWide: Int, var cellsHigh: Int) :
        ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT)

    override fun generateDefaultLayoutParams(): ViewGroup.LayoutParams = LayoutParams(1, 1)

    override fun checkLayoutParams(p: ViewGroup.LayoutParams?): Boolean = p is LayoutParams

    override fun generateLayoutParams(p: ViewGroup.LayoutParams?): ViewGroup.LayoutParams =
        if (p is LayoutParams) p else LayoutParams(1, 1)

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val larghezza = MeasureSpec.getSize(widthMeasureSpec)
        val utile = larghezza - paddingStart - paddingEnd
        cell = ((utile - gap * (columns - 1)) / columns).coerceAtLeast(1)

        righe.clear()
        colonne.clear()
        occupate.clear()

        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) {
                righe.add(-1)
                colonne.add(-1)
                continue
            }

            val lp = child.layoutParams as? LayoutParams ?: LayoutParams(1, 1)
            val larghe = lp.cellsWide.coerceIn(1, columns)
            val alte = lp.cellsHigh.coerceAtLeast(1)

            val posto = primoPostoLibero(larghe, alte)
            righe.add(posto / columns)
            colonne.add(posto % columns)

            child.measure(
                MeasureSpec.makeMeasureSpec(lato(larghe), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(lato(alte), MeasureSpec.EXACTLY)
            )
        }

        val righeTotali = occupate.size
        val altezza = if (righeTotali == 0) {
            paddingTop + paddingBottom
        } else {
            paddingTop + paddingBottom + lato(righeTotali)
        }
        setMeasuredDimension(larghezza, altezza)
    }

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        for (i in 0 until childCount) {
            val child = getChildAt(i)
            if (child.visibility == GONE) continue
            if (i >= righe.size) continue

            val riga = righe[i]
            val colonna = colonne[i]
            if (riga < 0 || colonna < 0) continue

            val x = paddingStart + colonna * (cell + gap)
            val y = paddingTop + riga * (cell + gap)
            child.layout(x, y, x + child.measuredWidth, y + child.measuredHeight)
        }
    }

    /**
     * Il lato di una casella. Prima che la griglia venga misurata lo calcola
     * dalla larghezza che gia' si conosce, cosi' chi disegna i riquadri ha una
     * misura sensata fin dal primo giro.
     */
    fun cellSize(): Int {
        if (cell > 0) return cell
        val larghezza = if (width > 0) width else resources.displayMetrics.widthPixels
        val utile = larghezza - paddingStart - paddingEnd
        return ((utile - gap * (columns - 1)) / columns).coerceAtLeast(1)
    }

    /** Quanto misura un blocco di [caselle] caselle, spazi interni compresi. */
    private fun lato(caselle: Int): Int = caselle * cell + (caselle - 1) * gap

    /**
     * Il primo posto dove ci sta un rettangolo [larghe] x [alte], scorrendo
     * riga per riga da sinistra. Lo segna come occupato e restituisce riga e
     * colonna in un numero solo.
     */
    private fun primoPostoLibero(larghe: Int, alte: Int): Int {
        var riga = 0
        while (true) {
            for (colonna in 0..(columns - larghe)) {
                if (staQui(riga, colonna, larghe, alte)) {
                    segna(riga, colonna, larghe, alte)
                    return riga * columns + colonna
                }
            }
            riga++
        }
    }

    private fun staQui(riga: Int, colonna: Int, larghe: Int, alte: Int): Boolean {
        for (y in riga until riga + alte) {
            if (y >= occupate.size) return true // righe non ancora create: libere
            val riferimento = occupate[y]
            for (x in colonna until colonna + larghe) {
                if (riferimento[x]) return false
            }
        }
        return true
    }

    private fun segna(riga: Int, colonna: Int, larghe: Int, alte: Int) {
        while (occupate.size < riga + alte) occupate.add(BooleanArray(columns))
        for (y in riga until riga + alte) {
            for (x in colonna until colonna + larghe) {
                occupate[y][x] = true
            }
        }
    }
}
