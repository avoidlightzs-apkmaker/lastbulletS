package com.example.game.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

class Mesh(
    private val vertexBuffer: FloatBuffer,
    private val vertexCount: Int
) {
    private val stride = 8 * 4 // 3 pos + 3 normal + 2 uv

    fun draw(posHandle: Int, normalHandle: Int, uvHandle: Int) {
        vertexBuffer.position(0)
        GLES20.glEnableVertexAttribArray(posHandle)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        vertexBuffer.position(3)
        GLES20.glEnableVertexAttribArray(normalHandle)
        GLES20.glVertexAttribPointer(normalHandle, 3, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        vertexBuffer.position(6)
        GLES20.glEnableVertexAttribArray(uvHandle)
        GLES20.glVertexAttribPointer(uvHandle, 2, GLES20.GL_FLOAT, false, stride, vertexBuffer)

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

object MeshBuilder {

    fun createUnitCube(): Mesh {
        // 36 vertices: x, y, z, nx, ny, nz, u, v
        val data = floatArrayOf(
            // Front (+Z) — upright face for portraits
            -0.5f, -0.5f,  0.5f,  0f, 0f, 1f, 0f, 1f,
             0.5f, -0.5f,  0.5f,  0f, 0f, 1f, 1f, 1f,
             0.5f,  0.5f,  0.5f,  0f, 0f, 1f, 1f, 0f,
            -0.5f, -0.5f,  0.5f,  0f, 0f, 1f, 0f, 1f,
             0.5f,  0.5f,  0.5f,  0f, 0f, 1f, 1f, 0f,
            -0.5f,  0.5f,  0.5f,  0f, 0f, 1f, 0f, 0f,

            // Back (-Z)
             0.5f, -0.5f, -0.5f,  0f, 0f, -1f, 0f, 1f,
            -0.5f, -0.5f, -0.5f,  0f, 0f, -1f, 1f, 1f,
            -0.5f,  0.5f, -0.5f,  0f, 0f, -1f, 1f, 0f,
             0.5f, -0.5f, -0.5f,  0f, 0f, -1f, 0f, 1f,
            -0.5f,  0.5f, -0.5f,  0f, 0f, -1f, 1f, 0f,
             0.5f,  0.5f, -0.5f,  0f, 0f, -1f, 0f, 0f,

            // Left (-X)
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, 0f, 1f,
            -0.5f, -0.5f,  0.5f, -1f, 0f, 0f, 1f, 1f,
            -0.5f,  0.5f,  0.5f, -1f, 0f, 0f, 1f, 0f,
            -0.5f, -0.5f, -0.5f, -1f, 0f, 0f, 0f, 1f,
            -0.5f,  0.5f,  0.5f, -1f, 0f, 0f, 1f, 0f,
            -0.5f,  0.5f, -0.5f, -1f, 0f, 0f, 0f, 0f,

            // Right (+X)
             0.5f, -0.5f,  0.5f,  1f, 0f, 0f, 0f, 1f,
             0.5f, -0.5f, -0.5f,  1f, 0f, 0f, 1f, 1f,
             0.5f,  0.5f, -0.5f,  1f, 0f, 0f, 1f, 0f,
             0.5f, -0.5f,  0.5f,  1f, 0f, 0f, 0f, 1f,
             0.5f,  0.5f, -0.5f,  1f, 0f, 0f, 1f, 0f,
             0.5f,  0.5f,  0.5f,  1f, 0f, 0f, 0f, 0f,

            // Top (+Y)
            -0.5f,  0.5f,  0.5f,  0f, 1f, 0f, 0f, 1f,
             0.5f,  0.5f,  0.5f,  0f, 1f, 0f, 1f, 1f,
             0.5f,  0.5f, -0.5f,  0f, 1f, 0f, 1f, 0f,
            -0.5f,  0.5f,  0.5f,  0f, 1f, 0f, 0f, 1f,
             0.5f,  0.5f, -0.5f,  0f, 1f, 0f, 1f, 0f,
            -0.5f,  0.5f, -0.5f,  0f, 1f, 0f, 0f, 0f,

            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f,  0f, -1f, 0f, 0f, 1f,
             0.5f, -0.5f, -0.5f,  0f, -1f, 0f, 1f, 1f,
             0.5f, -0.5f,  0.5f,  0f, -1f, 0f, 1f, 0f,
            -0.5f, -0.5f, -0.5f,  0f, -1f, 0f, 0f, 1f,
             0.5f, -0.5f,  0.5f,  0f, -1f, 0f, 1f, 0f,
            -0.5f, -0.5f,  0.5f,  0f, -1f, 0f, 0f, 0f
        )
        return toMesh(data)
    }

    fun createGroundQuad(size: Float): Mesh {
        val h = size * 0.5f
        val data = floatArrayOf(
            -h, 0f,  h, 0f, 1f, 0f, 0f, 1f,
             h, 0f,  h, 0f, 1f, 0f, 1f, 1f,
             h, 0f, -h, 0f, 1f, 0f, 1f, 0f,
            -h, 0f,  h, 0f, 1f, 0f, 0f, 1f,
             h, 0f, -h, 0f, 1f, 0f, 1f, 0f,
            -h, 0f, -h, 0f, 1f, 0f, 0f, 0f
        )
        return toMesh(data)
    }

    private fun toMesh(data: FloatArray): Mesh {
        val bb = ByteBuffer.allocateDirect(data.size * 4).order(ByteOrder.nativeOrder())
        val fb = bb.asFloatBuffer()
        fb.put(data)
        fb.position(0)
        return Mesh(fb, data.size / 8)
    }
}
