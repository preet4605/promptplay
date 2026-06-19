package com.promptplay.app.data.assets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import java.io.ByteArrayOutputStream
import kotlin.random.Random

enum class TextureType { NOISE, GRADIENT, GRID, CHECKERBOARD }

class ProceduralTextureGenerator(private val assetCache: AssetCache) {
    suspend fun generateSingle(type: TextureType, seed: Int, color1: Int, color2: Int): Result<GeneratedAsset> {
        return try {
            val width = 512
            val height = 512
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val paint = Paint().apply { isAntiAlias = true }
            val random = Random(seed)

            when (type) {
                TextureType.NOISE -> {
                    val pixels = IntArray(width * height)
                    for (i in pixels.indices) {
                        pixels[i] = if (random.nextBoolean()) color1 else color2
                    }
                    bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
                }
                TextureType.GRADIENT -> {
                    paint.shader = LinearGradient(
                        0f, 0f, width.toFloat(), height.toFloat(),
                        color1, color2, Shader.TileMode.CLAMP
                    )
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
                }
                TextureType.GRID -> {
                    canvas.drawColor(color1)
                    paint.color = color2
                    paint.strokeWidth = 4f
                    val step = 32
                    for (x in 0..width step step) {
                        canvas.drawLine(x.toFloat(), 0f, x.toFloat(), height.toFloat(), paint)
                    }
                    for (y in 0..height step step) {
                        canvas.drawLine(0f, y.toFloat(), width.toFloat(), y.toFloat(), paint)
                    }
                }
                TextureType.CHECKERBOARD -> {
                    val step = 64
                    for (y in 0 until height step step) {
                        for (x in 0 until width step step) {
                            val color = if (((x / step) + (y / step)) % 2 == 0) color1 else color2
                            paint.color = color
                            canvas.drawRect(x.toFloat(), y.toFloat(), (x + step).toFloat(), (y + step).toFloat(), paint)
                        }
                    }
                }
            }

            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            val bytes = stream.toByteArray()
            bitmap.recycle()

            val key = "tex_${type.name.lowercase()}_$seed.png"
            val path = assetCache.put(key, bytes, "png")
            Result.success(GeneratedAsset(id = key, type = AssetType.IMAGE, localPath = path, prompt = type.name))
        } catch (e: Exception) {
            // JVM testing catch or memory failure
            Result.failure(e)
        }
    }
}
