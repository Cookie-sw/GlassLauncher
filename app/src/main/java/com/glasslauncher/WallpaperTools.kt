package com.glasslauncher

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File
import java.util.concurrent.ConcurrentHashMap

object WallpaperCatalog {
    val day = (1..16).map { "day_%02d".format(it) }
    val night = (1..16).map { "night_%02d".format(it) }
}

object ThumbCache {
    private val map = ConcurrentHashMap<String, ImageBitmap>()

    fun get(name: String): ImageBitmap? = map[name]

    fun load(ctx: Context, name: String): ImageBitmap? {
        map[name]?.let { return it }
        val bmp = WallpaperTools.loadAsset(ctx, name, 8) ?: return null
        val img = bmp.asImageBitmap()
        map[name] = img
        return img
    }
}

object WallpaperTools {

    fun loadAsset(ctx: Context, name: String, sample: Int = 1): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            ctx.assets.open("wallpapers/$name.jpg").use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (e: Throwable) {
            null
        }
    }

    /** key: "asset:day_01" или "file" */
    fun loadByKey(ctx: Context, key: String): Bitmap? =
        if (key.startsWith("asset:")) loadAsset(ctx, key.removePrefix("asset:")) else load(ctx)

    /** Средняя яркость картинки 0..1 (чтобы выбрать светлый или тёмный текст). */
    fun luminance(b: Bitmap): Float {
        val s = Bitmap.createScaledBitmap(b, 32, 18, true)
        val px = IntArray(32 * 18)
        s.getPixels(px, 0, 32, 0, 0, 32, 18)
        var sum = 0f
        for (p in px) {
            val r = (p shr 16) and 255
            val g = (p shr 8) and 255
            val bl = p and 255
            sum += 0.299f * r + 0.587f * g + 0.114f * bl
        }
        return sum / px.size / 255f
    }

    private fun file(ctx: Context) = File(ctx.filesDir, "wallpaper.img")

    /** Копирует выбранную картинку внутрь приложения (разрешения на файл потом не нужны). */
    fun saveFrom(ctx: Context, uri: Uri): Boolean {
        return try {
            val input = ctx.contentResolver.openInputStream(uri) ?: return false
            input.use { i -> file(ctx).outputStream().use { o -> i.copyTo(o) } }
            true
        } catch (e: Exception) {
            false
        }
    }

    fun reset(ctx: Context) {
        file(ctx).delete()
    }

    fun load(ctx: Context): Bitmap? {
        val f = file(ctx)
        if (!f.exists()) return null
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.path, bounds)
            var sample = 1
            while (bounds.outWidth / sample > 3840) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = BitmapFactory.decodeFile(f.path, opts) ?: return null
            val cropped = crop169(raw)
            if (cropped.width > 1920) {
                Bitmap.createScaledBitmap(cropped, 1920, 1080, true)
            } else {
                cropped
            }
        } catch (e: Throwable) {
            null
        }
    }

    private fun crop169(b: Bitmap): Bitmap {
        val target = 16f / 9f
        val cur = b.width.toFloat() / b.height
        return if (cur > target) {
            val nw = (b.height * target).toInt()
            Bitmap.createBitmap(b, (b.width - nw) / 2, 0, nw, b.height)
        } else {
            val nh = (b.width / target).toInt()
            Bitmap.createBitmap(b, 0, (b.height - nh) / 2, b.width, nh)
        }
    }

    /** Обои по умолчанию: градиент с цветными пятнами (есть что размывать). */
    fun default(): Bitmap {
        val w = 960
        val h = 540
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.shader = LinearGradient(
            0f, 0f, w.toFloat(), h.toFloat(),
            intArrayOf(0xFF1B2A49.toInt(), 0xFF4B3A7A.toInt(), 0xFFD9667A.toInt()),
            null, Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        fun blob(x: Float, y: Float, r: Float, color: Int) {
            val q = Paint(Paint.ANTI_ALIAS_FLAG)
            q.shader = RadialGradient(x, y, r, color, color and 0x00FFFFFF, Shader.TileMode.CLAMP)
            c.drawCircle(x, y, r, q)
        }
        blob(220f, 160f, 260f, 0xCC4FC3F7.toInt())
        blob(740f, 130f, 220f, 0xCCFFB74D.toInt())
        blob(560f, 430f, 300f, 0xCC81C784.toInt())
        return bmp
    }

    /** Размытая копия обоев: уменьшаем и размываем один раз, дальше рисуется почти бесплатно. */
    fun blur(src: Bitmap, strength: Int): Bitmap {
        val w = 256
        val h = maxOf(1, (src.height * w.toFloat() / src.width).toInt())
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        val r = strength.coerceIn(1, 12)
        repeat(3) {
            boxH(px, w, h, r)
            boxV(px, w, h, r)
        }
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(px, 0, w, 0, 0, w, h)
        return out
    }

    private fun boxH(px: IntArray, w: Int, h: Int, r: Int) {
        val div = 2 * r + 1
        val tmp = IntArray(w)
        for (y in 0 until h) {
            val o = y * w
            var rs = 0
            var gs = 0
            var bs = 0
            for (i in -r..r) {
                val p = px[o + i.coerceIn(0, w - 1)]
                rs += (p shr 16) and 255
                gs += (p shr 8) and 255
                bs += p and 255
            }
            for (x in 0 until w) {
                tmp[x] = (0xFF shl 24) or ((rs / div) shl 16) or ((gs / div) shl 8) or (bs / div)
                val add = px[o + (x + r + 1).coerceAtMost(w - 1)]
                val sub = px[o + (x - r).coerceAtLeast(0)]
                rs += ((add shr 16) and 255) - ((sub shr 16) and 255)
                gs += ((add shr 8) and 255) - ((sub shr 8) and 255)
                bs += (add and 255) - (sub and 255)
            }
            System.arraycopy(tmp, 0, px, o, w)
        }
    }

    private fun boxV(px: IntArray, w: Int, h: Int, r: Int) {
        val div = 2 * r + 1
        val tmp = IntArray(h)
        for (x in 0 until w) {
            var rs = 0
            var gs = 0
            var bs = 0
            for (i in -r..r) {
                val p = px[i.coerceIn(0, h - 1) * w + x]
                rs += (p shr 16) and 255
                gs += (p shr 8) and 255
                bs += p and 255
            }
            for (y in 0 until h) {
                tmp[y] = (0xFF shl 24) or ((rs / div) shl 16) or ((gs / div) shl 8) or (bs / div)
                val add = px[(y + r + 1).coerceAtMost(h - 1) * w + x]
                val sub = px[(y - r).coerceAtLeast(0) * w + x]
                rs += ((add shr 16) and 255) - ((sub shr 16) and 255)
                gs += ((add shr 8) and 255) - ((sub shr 8) and 255)
                bs += (add and 255) - (sub and 255)
            }
            for (y in 0 until h) px[y * w + x] = tmp[y]
        }
    }
}
