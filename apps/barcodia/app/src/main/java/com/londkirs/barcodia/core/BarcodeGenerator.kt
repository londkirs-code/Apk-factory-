package com.londkirs.barcodia.core

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import com.google.zxing.EncodeHintType
import com.google.zxing.MultiFormatWriter
import com.google.zxing.common.BitMatrix
import com.google.zxing.datamatrix.encoder.SymbolShapeHint
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import com.londkirs.barcodia.model.BarcodeCategory
import com.londkirs.barcodia.model.BarcodeType
import kotlin.math.max
import kotlin.math.roundToInt

enum class EcLevel(val label: String, val explain: String) {
    L("נמוכה (7%)", "קוד קטן וצפוף פחות. מתאים למסכים ולמקומות נקיים."),
    M("בינונית (15%)", "האיזון המומלץ לרוב השימושים."),
    Q("גבוהה (25%)", "עמיד יותר ללכלוך ולקיפולים."),
    H("מרבית (30%)", "הכי עמיד — מתאים להדפסה על מוצרים או כשמוסיפים לוגו."),
}

data class BarcodeStyle(
    val foreground: Int = Color.BLACK,
    val background: Int = Color.WHITE,
    /** Quiet zone, in modules. */
    val margin: Int = 4,
    val ecLevel: EcLevel = EcLevel.M,
    /** Print the human-readable value under linear barcodes. */
    val showText: Boolean = true,
    /** Optional caption printed under the code. */
    val caption: String = "",
    val roundedModules: Boolean = false,
)

class EncodeException(message: String) : Exception(message)

object BarcodeGenerator {

    private fun needsUnicode(s: String) = s.any { it.code > 0xFF }

    /** Encodes [content] into a 1-pixel-per-module matrix, without any quiet zone. */
    fun encode(type: BarcodeType, content: String, ec: EcLevel = EcLevel.M): BitMatrix {
        val format = type.writeFormat ?: throw EncodeException("אי אפשר ליצור ברקוד מסוג ${type.hebName}")
        val hints = HashMap<EncodeHintType, Any>()
        hints[EncodeHintType.MARGIN] = 0
        val unicode = needsUnicode(content)
        when (type) {
            BarcodeType.QR_CODE -> {
                hints[EncodeHintType.ERROR_CORRECTION] = when (ec) {
                    EcLevel.L -> ErrorCorrectionLevel.L
                    EcLevel.M -> ErrorCorrectionLevel.M
                    EcLevel.Q -> ErrorCorrectionLevel.Q
                    EcLevel.H -> ErrorCorrectionLevel.H
                }
                if (unicode) hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            }
            BarcodeType.AZTEC -> {
                hints[EncodeHintType.ERROR_CORRECTION] = when (ec) {
                    EcLevel.L -> 12; EcLevel.M -> 23; EcLevel.Q -> 36; EcLevel.H -> 50
                }
                if (unicode) hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            }
            BarcodeType.PDF_417 -> {
                hints[EncodeHintType.ERROR_CORRECTION] = when (ec) {
                    EcLevel.L -> 2; EcLevel.M -> 3; EcLevel.Q -> 4; EcLevel.H -> 5
                }
                if (unicode) hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
            }
            BarcodeType.DATA_MATRIX -> {
                hints[EncodeHintType.DATA_MATRIX_SHAPE] = SymbolShapeHint.FORCE_SQUARE
                if (unicode) {
                    hints[EncodeHintType.CHARACTER_SET] = "UTF-8"
                    hints[EncodeHintType.DATA_MATRIX_COMPACT] = true
                }
            }
            else -> {}
        }
        return try {
            MultiFormatWriter().encode(content, format, 0, 0, hints)
        } catch (e: Exception) {
            val msg = e.message.orEmpty()
            throw EncodeException(
                when {
                    msg.contains("too big", true) || msg.contains("too large", true) || msg.contains("Data too", true) ->
                        "התוכן ארוך מדי לסוג הברקוד הזה"
                    else -> "לא ניתן ליצור ${type.hebName} מהתוכן הזה" + if (msg.isNotEmpty()) " ($msg)" else ""
                },
            )
        }
    }

    /** Collapses the matrix to a module grid (writers may emit several pixels per module). */
    private fun linearModules(m: BitMatrix): BooleanArray {
        val row = m.height / 2
        return BooleanArray(m.width) { x -> m.get(x, row) }
    }

    fun isLinear(type: BarcodeType) = type.category == BarcodeCategory.LINEAR

    /**
     * Renders a crisp bitmap of roughly [targetWidth] pixels wide using integer module scaling.
     */
    fun render(type: BarcodeType, content: String, style: BarcodeStyle, targetWidth: Int = 1024): Bitmap {
        val matrix = encode(type, content, style.ecLevel)
        return if (isLinear(type)) renderLinear(type, content, linearModules(matrix), style, targetWidth)
        else renderMatrix(matrix, style, targetWidth)
    }

    private fun textPaint(color: Int, size: Float, bold: Boolean = false) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        textAlign = Paint.Align.CENTER
        typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.MONOSPACE
    }

    private fun renderMatrix(m: BitMatrix, style: BarcodeStyle, targetWidth: Int): Bitmap {
        val modulesW = m.width + style.margin * 2
        val modulesH = m.height + style.margin * 2
        val scale = max(1, targetWidth / modulesW)
        val codeW = modulesW * scale
        val codeH = modulesH * scale
        val captionSize = codeW * 0.06f
        val captionH = if (style.caption.isNotBlank()) (captionSize * 1.8f).roundToInt() else 0
        val bmp = Bitmap.createBitmap(codeW, codeH + captionH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(style.background)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.foreground }
        val off = style.margin * scale
        for (y in 0 until m.height) {
            for (x in 0 until m.width) {
                if (!m.get(x, y)) continue
                val l = (off + x * scale).toFloat()
                val t = (off + y * scale).toFloat()
                if (style.roundedModules) {
                    val r = scale * 0.42f
                    canvas.drawCircle(l + scale / 2f, t + scale / 2f, r + 0.6f, paint)
                } else {
                    canvas.drawRect(l, t, l + scale, t + scale, paint)
                }
            }
        }
        if (captionH > 0) {
            val p = textPaint(style.foreground, captionSize, bold = true)
            canvas.drawText(ellipsize(style.caption, p, codeW * 0.92f), codeW / 2f, codeH + captionSize * 1.15f, p)
        }
        return bmp
    }

    private fun renderLinear(type: BarcodeType, content: String, modules: BooleanArray, style: BarcodeStyle, targetWidth: Int): Bitmap {
        val margin = max(style.margin, if (type.isProductCode) 9 else 10)
        val modulesW = modules.size + margin * 2
        val scale = max(2, targetWidth / modulesW)
        val w = modulesW * scale
        val barH = (w * 0.38f).roundToInt()
        val textSize = w * 0.075f
        val textH = if (style.showText) (textSize * 1.35f).roundToInt() else 0
        val captionSize = w * 0.055f
        val captionH = if (style.caption.isNotBlank()) (captionSize * 1.7f).roundToInt() else 0
        val pad = (w * 0.04f).roundToInt()
        val h = pad + barH + textH + captionH + pad
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(style.background)
        val paint = Paint().apply { color = style.foreground; isAntiAlias = false }
        var x = 0
        while (x < modules.size) {
            if (modules[x]) {
                var end = x
                while (end < modules.size && modules[end]) end++
                val l = ((margin + x) * scale).toFloat()
                val r = ((margin + end) * scale).toFloat()
                canvas.drawRect(l, pad.toFloat(), r, (pad + barH).toFloat(), paint)
                x = end
            } else x++
        }
        var baseline = pad + barH
        if (style.showText) {
            val p = textPaint(style.foreground, textSize)
            baseline += textH
            canvas.drawText(ellipsize(humanReadable(type, content), p, w * 0.95f), w / 2f, baseline - textSize * 0.25f, p)
        }
        if (captionH > 0) {
            val p = textPaint(style.foreground, captionSize, bold = true)
            canvas.drawText(ellipsize(style.caption, p, w * 0.92f), w / 2f, baseline + captionSize * 1.25f, p)
        }
        return bmp
    }

    fun humanReadable(type: BarcodeType, content: String): String = when (type) {
        BarcodeType.EAN_13 -> if (content.length == 13) "${content[0]} ${content.substring(1, 7)} ${content.substring(7)}" else content
        BarcodeType.EAN_8 -> if (content.length == 8) "${content.substring(0, 4)} ${content.substring(4)}" else content
        BarcodeType.UPC_A -> if (content.length == 12) "${content[0]} ${content.substring(1, 6)} ${content.substring(6, 11)} ${content[11]}" else content
        else -> content
    }

    private fun ellipsize(text: String, p: Paint, maxWidth: Float): String {
        val oneLine = text.replace('\n', ' ')
        if (p.measureText(oneLine) <= maxWidth) return oneLine
        var end = oneLine.length
        while (end > 1 && p.measureText(oneLine.substring(0, end) + "…") > maxWidth) end--
        return oneLine.substring(0, end) + "…"
    }

    private fun hex(c: Int) = String.format("#%06X", 0xFFFFFF and c)

    private fun xmlEscape(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    /** Vector export: a resolution-independent SVG that prints sharply at any size. */
    fun toSvg(type: BarcodeType, content: String, style: BarcodeStyle): String {
        val m = encode(type, content, style.ecLevel)
        val sb = StringBuilder()
        if (isLinear(type)) {
            val modules = linearModules(m)
            val margin = max(style.margin, if (type.isProductCode) 9 else 10)
            val w = modules.size + margin * 2
            val barH = (w * 0.38f).roundToInt()
            val textSize = w * 0.075f
            val textH = if (style.showText) (textSize * 1.35f).roundToInt() else 0
            val capSize = w * 0.055f
            val capH = if (style.caption.isNotBlank()) (capSize * 1.7f).roundToInt() else 0
            val pad = (w * 0.04f).roundToInt()
            val h = pad + barH + textH + capH + pad
            sb.append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $w $h" width="${w * 4}" height="${h * 4}" shape-rendering="crispEdges">""")
            sb.append("""<rect width="100%" height="100%" fill="${hex(style.background)}"/>""")
            sb.append("""<path fill="${hex(style.foreground)}" d="""")
            var x = 0
            while (x < modules.size) {
                if (modules[x]) {
                    var end = x
                    while (end < modules.size && modules[end]) end++
                    sb.append("M${margin + x} ${pad}h${end - x}v${barH}h-${end - x}z")
                    x = end
                } else x++
            }
            sb.append("\"/>")
            var baseline = pad + barH
            if (style.showText) {
                baseline += textH
                sb.append("""<text x="${w / 2f}" y="${baseline - textSize * 0.25f}" font-family="monospace" font-size="$textSize" text-anchor="middle" fill="${hex(style.foreground)}">${xmlEscape(humanReadable(type, content))}</text>""")
            }
            if (capH > 0) {
                sb.append("""<text x="${w / 2f}" y="${baseline + capSize * 1.25f}" font-family="sans-serif" font-weight="bold" font-size="$capSize" text-anchor="middle" fill="${hex(style.foreground)}">${xmlEscape(style.caption)}</text>""")
            }
        } else {
            val w = m.width + style.margin * 2
            val codeH = m.height + style.margin * 2
            val capSize = w * 0.06f
            val capH = if (style.caption.isNotBlank()) (capSize * 1.8f).roundToInt() else 0
            val h = codeH + capH
            sb.append("""<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 $w $h" width="${w * 10}" height="${h * 10}" shape-rendering="crispEdges">""")
            sb.append("""<rect width="100%" height="100%" fill="${hex(style.background)}"/>""")
            sb.append("""<path fill="${hex(style.foreground)}" d="""")
            for (y in 0 until m.height) {
                var x = 0
                while (x < m.width) {
                    if (m.get(x, y)) {
                        var end = x
                        while (end < m.width && m.get(end, y)) end++
                        sb.append("M${style.margin + x} ${style.margin + y}h${end - x}v1h-${end - x}z")
                        x = end
                    } else x++
                }
            }
            sb.append("\"/>")
            if (capH > 0) {
                sb.append("""<text x="${w / 2f}" y="${codeH + capSize * 1.15f}" font-family="sans-serif" font-weight="bold" font-size="$capSize" text-anchor="middle" fill="${hex(style.foreground)}">${xmlEscape(style.caption)}</text>""")
            }
        }
        sb.append("</svg>")
        return sb.toString()
    }

    /** Relative luminance contrast ratio (WCAG). Scanners need a clearly dark code on a light background. */
    fun contrastRatio(a: Int, b: Int): Double {
        fun lum(c: Int): Double {
            fun ch(v: Int): Double { val s = v / 255.0; return if (s <= 0.03928) s / 12.92 else Math.pow((s + 0.055) / 1.055, 2.4) }
            return 0.2126 * ch(Color.red(c)) + 0.7152 * ch(Color.green(c)) + 0.0722 * ch(Color.blue(c))
        }
        val la = lum(a); val lb = lum(b)
        return (max(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
    }
}
