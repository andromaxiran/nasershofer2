package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.opengl.GLES20
import android.opengl.GLUtils
import androidx.core.content.res.ResourcesCompat
import com.example.R

enum class SignKind {
    HIGHWAY_TEHRAN,
    SLOW_DOWN_CURVE,
    POLICE_RADAR,
    FUEL_AHEAD,
    SPEED_LIMIT_75,
    ZAGROS_HEAVY_GEAR,
    TERMINAL_WELCOME
}

data class WorldSignPlacement(
    val z: Float,
    val x: Float,
    val y: Float,
    val width: Float,
    val height: Float,
    val kind: SignKind,
    val yawDeg: Float = 0f
)

/**
 * Generates crisp RTL Persian highway & roadside sign bitmaps using bundled Lalezar/Vazirmatn fonts
 * and uploads them as OpenGL ES 2.0 textures.
 */
class SignTextureCache(context: Context) {

    private val textures = mutableMapOf<SignKind, Int>()
    private val appContext = context.applicationContext
    private val displayTypeface: Typeface by lazy {
        ResourcesCompat.getFont(appContext, R.font.lalezar) ?: Typeface.DEFAULT_BOLD
    }
    private val bodyTypeface: Typeface by lazy {
        ResourcesCompat.getFont(appContext, R.font.vazirmatn) ?: Typeface.DEFAULT_BOLD
    }

    fun initTextures() {
        release()
        while (initNextSign()) { /* upload all */ }
    }

    /** Uploads one missing sign texture and returns true if more remain. */
    fun initNextSign(): Boolean {
        val next = SignKind.entries.firstOrNull { !textures.containsKey(it) } ?: return false
        val bmp = renderSignBitmap(next)
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val texId = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        bmp.recycle()
        textures[next] = texId
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, 0)
        return SignKind.entries.any { !textures.containsKey(it) }
    }

    fun textureFor(kind: SignKind): Int = textures[kind] ?: 0

    fun release() {
        if (textures.isNotEmpty()) {
            val arr = textures.values.toIntArray()
            GLES20.glDeleteTextures(arr.size, arr, 0)
            textures.clear()
        }
    }

    private fun renderSignBitmap(kind: SignKind): Bitmap {
        val w = 512
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val bgColor: Int
        val borderColor: Int
        val titleText: String
        val subText: String
        val badgeText: String
        val badgeBg: Int
        val titleColor: Int
        val subColor: Int

        when (kind) {
            SignKind.HIGHWAY_TEHRAN -> {
                bgColor = Color.rgb(12, 102, 68)
                borderColor = Color.WHITE
                titleText = "تهران ۵۵ کیلومتر"
                subText = "قم ۳۵ کیلومتر • مسیر ترانزیت"
                badgeText = "۷"
                badgeBg = Color.rgb(245, 166, 35)
                titleColor = Color.WHITE
                subColor = Color.rgb(255, 228, 150)
            }
            SignKind.SLOW_DOWN_CURVE -> {
                bgColor = Color.rgb(245, 185, 24)
                borderColor = Color.rgb(30, 26, 24)
                titleText = "آهسته برانید"
                subText = "پیچ خطرناک و جاده کوهستانی"
                badgeText = "!"
                badgeBg = Color.rgb(200, 32, 38)
                titleColor = Color.rgb(24, 20, 20)
                subColor = Color.rgb(55, 35, 25)
            }
            SignKind.POLICE_RADAR -> {
                bgColor = Color.rgb(20, 62, 130)
                borderColor = Color.WHITE
                titleText = "پست کنترل پلیس راه"
                subText = "سرعت بالای ۷۸ جریمه دارد!"
                badgeText = "۱۱۰"
                badgeBg = Color.rgb(210, 38, 48)
                titleColor = Color.WHITE
                subColor = Color.rgb(255, 214, 92)
            }
            SignKind.FUEL_AHEAD -> {
                bgColor = Color.rgb(16, 88, 148)
                borderColor = Color.WHITE
                titleText = "جایگاه سوخت پیش رو"
                subText = "گازوئیل و چایی تازه"
                badgeText = "پمپ"
                badgeBg = Color.rgb(34, 175, 96)
                titleColor = Color.WHITE
                subColor = Color.rgb(185, 245, 215)
            }
            SignKind.SPEED_LIMIT_75 -> {
                bgColor = Color.WHITE
                borderColor = Color.rgb(204, 28, 36)
                titleText = "حداکثر سرعت ۷۵"
                subText = "کامیون‌های سنگین خط راست"
                badgeText = "۷۵"
                badgeBg = Color.rgb(204, 28, 36)
                titleColor = Color.rgb(22, 24, 30)
                subColor = Color.rgb(75, 78, 88)
            }
            SignKind.ZAGROS_HEAVY_GEAR -> {
                bgColor = Color.rgb(14, 108, 72)
                borderColor = Color.WHITE
                titleText = "گردنه زاگرس • دنده سنگین"
                subText = "فاصله ایمنی را رعایت کنید"
                badgeText = "۸٪"
                badgeBg = Color.rgb(235, 130, 20)
                titleColor = Color.WHITE
                subColor = Color.rgb(232, 245, 236)
            }
            SignKind.TERMINAL_WELCOME -> {
                bgColor = Color.rgb(22, 34, 62)
                borderColor = Color.rgb(255, 196, 60)
                titleText = "پایانه حمل و نقل بار"
                subText = "خوش آمدید • ناصر شوفر ۲"
                badgeText = "بار"
                badgeBg = Color.rgb(20, 184, 166)
                titleColor = Color.rgb(255, 218, 120)
                subColor = Color.WHITE
            }
        }

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
        c.drawRoundRect(RectF(4f, 4f, w - 4f, h - 4f), 20f, 20f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 10f
        }
        c.drawRoundRect(RectF(12f, 12f, w - 12f, h - 12f), 16f, 16f, borderPaint)

        // Small route/warning badge on left side
        val badgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = badgeBg }
        c.drawRoundRect(RectF(28f, 34f, 118f, 118f), 16f, 16f, badgePaint)

        val badgeTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = displayTypeface
            textSize = 40f
            textAlign = Paint.Align.CENTER
        }
        while (badgeTextPaint.measureText(badgeText) > 78f && badgeTextPaint.textSize > 22f) {
            badgeTextPaint.textSize -= 2f
        }
        c.drawText(badgeText, 73f, 88f, badgeTextPaint)

        // Title fits cleanly to the right of the badge (x = 132 .. 486, center = 309)
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            typeface = displayTypeface
            textSize = 52f
            textAlign = Paint.Align.CENTER
        }
        val maxTitleW = 344f
        while (titlePaint.measureText(titleText) > maxTitleW && titlePaint.textSize > 26f) {
            titlePaint.textSize -= 2f
        }
        c.drawText(titleText, 309f, 114f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subColor
            typeface = bodyTypeface
            textSize = 30f
            textAlign = Paint.Align.CENTER
        }
        val maxSubW = 448f
        while (subPaint.measureText(subText) > maxSubW && subPaint.textSize > 18f) {
            subPaint.textSize -= 1.5f
        }
        c.drawText(subText, w * 0.50f, 198f, subPaint)

        return bmp
    }
}
