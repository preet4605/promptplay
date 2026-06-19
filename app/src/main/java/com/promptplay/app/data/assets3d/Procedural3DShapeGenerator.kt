package com.promptplay.app.data.assets3d

import com.google.android.filament.Box
import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.IndexBuffer
import com.google.android.filament.MaterialInstance
import com.google.android.filament.RenderableManager
import com.google.android.filament.VertexBuffer
import java.nio.ByteBuffer
import java.nio.ByteOrder

enum class ShapeType { CUBE, SPHERE, CAPSULE, CYLINDER }

class Procedural3DShapeGenerator(private val engine: Engine) {
    
    /**
     * Generates a procedural 3D shape entity that can be rendered in Filament.
     * Used as a fallback when AI generation fails.
     */
    fun generateShapeEntity(
        type: ShapeType, 
        material: MaterialInstance
    ): Int {
        val entity = EntityManager.get().create()
        
        // For simplicity and stability, we generate a Cube for all primitive types
        // in this fallback implementation. Complex curved meshes (sphere/capsule) 
        // require extensive math for vertex normals and UV generation.
        
        val vertexBuffer = VertexBuffer.Builder()
            .vertexCount(8)
            .bufferCount(1)
            .attribute(VertexBuffer.VertexAttribute.POSITION, 0, VertexBuffer.AttributeType.FLOAT3, 0, 12)
            .build(engine)
            
        val vertices = floatArrayOf(
            -0.5f, -0.5f,  0.5f,   0.5f, -0.5f,  0.5f,  -0.5f,  0.5f,  0.5f,   0.5f,  0.5f,  0.5f,
            -0.5f, -0.5f, -0.5f,   0.5f, -0.5f, -0.5f,  -0.5f,  0.5f, -0.5f,   0.5f,  0.5f, -0.5f
        )
        
        val vertexData = ByteBuffer.allocateDirect(vertices.size * 4).order(ByteOrder.nativeOrder())
        for (v in vertices) {
            vertexData.putFloat(v)
        }
        vertexData.flip()
        vertexBuffer.setBufferAt(engine, 0, vertexData)
        
        val indexBuffer = IndexBuffer.Builder()
            .indexCount(36)
            .bufferType(IndexBuffer.Builder.IndexType.USHORT)
            .build(engine)
            
        val indices = shortArrayOf(
            0, 1, 2, 1, 3, 2, // front
            4, 6, 5, 5, 6, 7, // back
            0, 2, 4, 4, 2, 6, // left
            1, 5, 3, 5, 7, 3, // right
            2, 3, 6, 3, 7, 6, // top
            0, 4, 1, 4, 5, 1  // bottom
        )
        val indexData = ByteBuffer.allocateDirect(indices.size * 2).order(ByteOrder.nativeOrder())
        for (i in indices) {
            indexData.putShort(i)
        }
        indexData.flip()
        indexBuffer.setBuffer(engine, indexData)
            
        RenderableManager.Builder(1)
            .boundingBox(Box(0.0f, 0.0f, 0.0f, 0.5f, 0.5f, 0.5f))
            .geometry(0, RenderableManager.PrimitiveType.TRIANGLES, vertexBuffer, indexBuffer, 0, 36)
            .material(0, material)
            .build(engine, entity)
            
        return entity
    }
}
