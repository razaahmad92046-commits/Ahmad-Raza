package com.example.engine

import android.opengl.Matrix
import kotlin.math.PI

object Math3D {
    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun clamp(v: Float, min: Float, max: Float): Float =
        if (v < min) min else if (v > max) max else v

    fun smoothstep(edge0: Float, edge1: Float, x: Float): Float {
        val t = clamp((x - edge0) / (edge1 - edge0), 0f, 1f)
        return t * t * (3f - 2f * t)
    }

    fun setPerspective(
        matrix: FloatArray,
        fovYDeg: Float,
        aspect: Float,
        near: Float,
        far: Float
    ) {
        Matrix.perspectiveM(matrix, 0, fovYDeg, aspect, near, far)
    }

    fun setLookAt(
        matrix: FloatArray,
        eyeX: Float, eyeY: Float, eyeZ: Float,
        centerX: Float, centerY: Float, centerZ: Float,
        upX: Float = 0f, upY: Float = 1f, upZ: Float = 0f
    ) {
        Matrix.setLookAtM(
            matrix, 0,
            eyeX, eyeY, eyeZ,
            centerX, centerY, centerZ,
            upX, upY, upZ
        )
    }

    fun degToRad(deg: Float): Float = deg * (PI.toFloat() / 180f)
}
