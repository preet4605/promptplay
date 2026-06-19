package com.promptplay.app.data.assets

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import com.promptplay.app.domain.api.AssetCache
import com.promptplay.app.domain.model.AssetType
import com.promptplay.app.domain.model.GeneratedAsset
import java.io.ByteArrayOutputStream

enum class ShapeType { CIRCLE, RECTANGLE, STAR, TRIANGLE }

class ProceduralShapeGenerator(private val assetCache: AssetCache) {
    suspend fun generateSingle(type: ShapeType, seed: Int, color: Int, bgColor: Int): Result<GeneratedAsset> {
        return try {
            val width = 512
            val height = 512
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(bgColor)
            
            val paint = Paint().apply { 
                this.color = color
                this.isAntiAlias = true
                this.style = Paint.Style.FILL
            }

            val cx = width / 2f
            val cy = height / 2f
            val size = width * 0.8f / 2f

            when (type) {
                ShapeType.CIRCLE -> {
                    canvas.drawCircle(cx, cy, size, paint)
                }
                ShapeType.RECTANGLE -> {
                    canvas.drawRect(cx - size, cy - size, cx + size, cy + size, paint)
                }
                ShapeType.TRIANGLE -> {
                    val path = Path()
                    path.moveTo(cx, cy - size)
                    path.lineTo(cx + size, cy + size)
                    path.lineTo(cx - size, cy + size)
                    path.close()
                    canvas.drawPath(path, paint)
                }
                ShapeType.STAR -> {
                    val path = Path()
                    val outerRadius = size
                    val innerRadius = size * 0.4f
                    val points = 5
                    for (i in 0 until points * 2) {
                        val radius = if (i % 2 == 0) outerRadius else innerRadius
                        val angle = i * Math.PI / points - Math.PI / 2
                        val x = (cx + Math.cos(angle) * radius).toFloat()
                        val y = (cy + Math.sin(angle) * radius).toFloat()
                        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                    }
                    path.close()
                    canvas.drawPath(path, paint)
                }
            }

            val stream = ByteArrayOutputStream()
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            val bytes = stream.toByteArray()
            bitmap.recycle()

            val key = "shape_${type.name.lowercase()}_$seed.png"
            val path = assetCache.put(key, bytes, "png")
            Result.success(GeneratedAsset(id = key, type = AssetType.IMAGE, localPath = path, prompt = type.name))
        } catch (e: Exception) {
            // JVM testing catch or memory failure
            Result.failure(e)
        }
    }
}
