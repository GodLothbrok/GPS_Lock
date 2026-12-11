package com.ciater.cebongsatlock

import android.content.Context
import android.graphics.*
import android.view.View

class BarsView(c: Context) : View(c) {
    private var sats = listOf<Sat>()
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dp = resources.displayMetrics.density
    // GNSS lain, GPS, SBAS, GLONASS, QZSS, BeiDou, Galileo, NavIC
    private val colors = longArrayOf(0xFFCCCCCC, 0xFF92A8D1, 0xFFD2C4D6, 0xFFF7CAC9,
        0xFFFAE199, 0xFFF5B895, 0xFFA0DAA9, 0xFF9ED9D5)
    private val names = arrayOf("?", "GPS", "SBAS", "GLO", "QZSS", "BDS", "GAL", "IRN")

    fun show(list: List<Sat>) {
        sats = list.sortedWith(compareByDescending<Sat> { it.used }.thenByDescending { it.cn0 })
        requestLayout()
        invalidate()
    }

    override fun onMeasure(w: Int, h: Int) =
        setMeasuredDimension(MeasureSpec.getSize(w), (sats.size * 22 * dp).toInt())

    override fun onDraw(canvas: Canvas) {
        val left = 74 * dp
        val full = width - left - 44 * dp
        paint.textSize = 12 * dp
        sats.forEachIndexed { i, s ->
            val system = if (s.system in names.indices) s.system else 0
            val y = i * 22 * dp
            val end = left + full * (s.cn0 / 50f).coerceIn(0f, 1f)
            paint.color = colors[system].toInt()
            paint.style = Paint.Style.FILL
            canvas.drawText("${names[system]} ${s.id}", 0f, y + 15 * dp, paint)
            canvas.drawText("%.0f".format(s.cn0), width - 30 * dp, y + 15 * dp, paint)
            paint.style = if (s.used) Paint.Style.FILL else Paint.Style.STROKE
            paint.strokeWidth = dp
            canvas.drawRoundRect(left, y + 4 * dp, end, y + 18 * dp, 4 * dp, 4 * dp, paint)
        }
    }
}
