package com.example.engine

import android.opengl.GLES20
import com.example.model.BodyStyle
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class MeshGpu(
    vertices: FloatArray,
    indices: ShortArray,
    val floatsPerVertex: Int = 11
) {
    val vboId: Int
    val iboId: Int
    val indexCount: Int = indices.size
    val strideBytes: Int = floatsPerVertex * 4

    init {
        val ids = IntArray(2)
        GLES20.glGenBuffers(2, ids, 0)
        vboId = ids[0]
        iboId = ids[1]

        val vb: FloatBuffer = ByteBuffer.allocateDirect(vertices.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(vertices)
        vb.position(0)

        val ib: ShortBuffer = ByteBuffer.allocateDirect(indices.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(indices)
        ib.position(0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBufferData(GLES20.GL_ARRAY_BUFFER, vertices.size * 4, vb, GLES20.GL_STATIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES20.glBufferData(GLES20.GL_ELEMENT_ARRAY_BUFFER, indices.size * 2, ib, GLES20.GL_STATIC_DRAW)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun drawLit(shader: LitReflectShader) {
        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, vboId)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, iboId)

        GLES20.glEnableVertexAttribArray(shader.aPosition)
        GLES20.glVertexAttribPointer(shader.aPosition, 3, GLES20.GL_FLOAT, false, strideBytes, 0)

        GLES20.glEnableVertexAttribArray(shader.aNormal)
        GLES20.glVertexAttribPointer(shader.aNormal, 3, GLES20.GL_FLOAT, false, strideBytes, 3 * 4)

        GLES20.glEnableVertexAttribArray(shader.aColor)
        GLES20.glVertexAttribPointer(shader.aColor, 3, GLES20.GL_FLOAT, false, strideBytes, 6 * 4)

        GLES20.glEnableVertexAttribArray(shader.aMatParams)
        GLES20.glVertexAttribPointer(shader.aMatParams, 2, GLES20.GL_FLOAT, false, strideBytes, 9 * 4)

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, 0)

        GLES20.glBindBuffer(GLES20.GL_ARRAY_BUFFER, 0)
        GLES20.glBindBuffer(GLES20.GL_ELEMENT_ARRAY_BUFFER, 0)
    }
}

private class MeshCollector {
    private val verts = ArrayList<Float>(1024)
    private val inds = ArrayList<Short>(1024)

    fun addTri(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        r: Float, g: Float, b: Float,
        shininess: Float, matType: Float
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x2 - x0; val vy = y2 - y0; val vz = z2 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len

        val base = (verts.size / 11).toShort()
        pushVert(x0, y0, z0, nx, ny, nz, r, g, b, shininess, matType)
        pushVert(x1, y1, z1, nx, ny, nz, r, g, b, shininess, matType)
        pushVert(x2, y2, z2, nx, ny, nz, r, g, b, shininess, matType)
        inds.add(base)
        inds.add((base + 1).toShort())
        inds.add((base + 2).toShort())
    }

    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float,
        shininess: Float, matType: Float
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x2 - x0; val vy = y2 - y0; val vz = z2 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len

        val base = (verts.size / 11).toShort()
        pushVert(x0, y0, z0, nx, ny, nz, r, g, b, shininess, matType)
        pushVert(x1, y1, z1, nx, ny, nz, r, g, b, shininess, matType)
        pushVert(x2, y2, z2, nx, ny, nz, r, g, b, shininess, matType)
        pushVert(x3, y3, z3, nx, ny, nz, r, g, b, shininess, matType)
        inds.add(base)
        inds.add((base + 1).toShort())
        inds.add((base + 2).toShort())
        inds.add(base)
        inds.add((base + 2).toShort())
        inds.add((base + 3).toShort())
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float, g: Float, b: Float,
        shininess: Float, matType: Float
    ) {
        val hx = sx * 0.5f; val hy = sy * 0.5f; val hz = sz * 0.5f
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz

        // Top (+Y)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r, g, b, shininess, matType)
        // Bottom (-Y)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.7f, g * 0.7f, b * 0.7f, shininess, matType)
        // Front (-Z)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, shininess, matType)
        // Back (+Z)
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, shininess, matType)
        // Left (-X)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r * 0.92f, g * 0.92f, b * 0.92f, shininess, matType)
        // Right (+X)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r * 0.92f, g * 0.92f, b * 0.92f, shininess, matType)
    }

    /**
     * Tapered wedge / frustum along Z: front face at zFront (smaller z, car nose is -Z),
     * rear face at zBack (+Z).
     */
    fun addWedge(
        wFront: Float, hFrontBot: Float, hFrontTop: Float, zFront: Float,
        wBack: Float, hBackBot: Float, hBackTop: Float, zBack: Float,
        r: Float, g: Float, b: Float,
        shininess: Float, matType: Float,
        xOffset: Float = 0f
    ) {
        val fx0 = xOffset - wFront * 0.5f; val fx1 = xOffset + wFront * 0.5f
        val bx0 = xOffset - wBack * 0.5f; val bx1 = xOffset + wBack * 0.5f

        // Top
        addQuad(bx0, hBackTop, zBack, bx1, hBackTop, zBack, fx1, hFrontTop, zFront, fx0, hFrontTop, zFront, r, g, b, shininess, matType)
        // Bottom
        addQuad(fx0, hFrontBot, zFront, fx1, hFrontBot, zFront, bx1, hBackBot, zBack, bx0, hBackBot, zBack, r * 0.6f, g * 0.6f, b * 0.6f, shininess, matType)
        // Front (-Z)
        addQuad(fx1, hFrontBot, zFront, fx0, hFrontBot, zFront, fx0, hFrontTop, zFront, fx1, hFrontTop, zFront, r, g, b, shininess, matType)
        // Back (+Z)
        addQuad(bx0, hBackBot, zBack, bx1, hBackBot, zBack, bx1, hBackTop, zBack, bx0, hBackTop, zBack, r * 0.9f, g * 0.9f, b * 0.9f, shininess, matType)
        // Left (-X)
        addQuad(fx0, hFrontBot, zFront, bx0, hBackBot, zBack, bx0, hBackTop, zBack, fx0, hFrontTop, zFront, r * 0.95f, g * 0.95f, b * 0.95f, shininess, matType)
        // Right (+X)
        addQuad(bx1, hBackBot, zBack, fx1, hFrontBot, zFront, fx1, hFrontTop, zFront, bx1, hBackTop, zBack, r * 0.95f, g * 0.95f, b * 0.95f, shininess, matType)
    }

    fun addCylinderX(
        cx: Float, cy: Float, cz: Float,
        radius: Float, width: Float, segments: Int,
        r: Float, g: Float, b: Float,
        shininess: Float, matType: Float
    ) {
        val x0 = cx - width * 0.5f
        val x1 = cx + width * 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val y0 = cy + cos(a0) * radius
            val z0 = cz + sin(a0) * radius
            val y1 = cy + cos(a1) * radius
            val z1 = cz + sin(a1) * radius

            // Side tread
            addQuad(x0, y0, z0, x0, y1, z1, x1, y1, z1, x1, y0, z0, r, g, b, shininess, matType)
            // Left cap
            addTri(x0, cy, cz, x0, y1, z1, x0, y0, z0, r, g, b, shininess, matType)
            // Right cap
            addTri(x1, cy, cz, x1, y0, z0, x1, y1, z1, r, g, b, shininess, matType)
        }
    }

    fun addCylinderZ(
        cx: Float, cy: Float, cz: Float,
        radius: Float, depth: Float, segments: Int,
        r: Float, g: Float, b: Float,
        shininess: Float, matType: Float
    ) {
        val z0 = cz - depth * 0.5f
        val z1 = cz + depth * 0.5f
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val x0 = cx + cos(a0) * radius
            val y0 = cy + sin(a0) * radius
            val x1 = cx + cos(a1) * radius
            val y1 = cy + sin(a1) * radius

            addQuad(x0, y0, z0, x1, y1, z0, x1, y1, z1, x0, y0, z1, r, g, b, shininess, matType)
            addTri(cx, cy, z0, x1, y1, z0, x0, y0, z0, r, g, b, shininess, matType)
            addTri(cx, cy, z1, x0, y0, z1, x1, y1, z1, r, g, b, shininess, matType)
        }
    }

    fun addConeY(
        cx: Float, yBot: Float, cz: Float,
        radiusBot: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float,
        shininess: Float, matType: Float
    ) {
        val yTop = yBot + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val x0 = cx + cos(a0) * radiusBot
            val z0 = cz + sin(a0) * radiusBot
            val x1 = cx + cos(a1) * radiusBot
            val z1 = cz + sin(a1) * radiusBot
            addTri(x0, yBot, z0, x1, yBot, z1, cx, yTop, cz, r, g, b, shininess, matType)
            addTri(cx, yBot, cz, x1, yBot, z1, x0, yBot, z0, r * 0.6f, g * 0.6f, b * 0.6f, shininess, matType)
        }
    }

    fun addCylinderY(
        cx: Float, yBot: Float, cz: Float,
        radius: Float, height: Float, segments: Int,
        r: Float, g: Float, b: Float,
        shininess: Float, matType: Float
    ) {
        val yTop = yBot + height
        for (i in 0 until segments) {
            val a0 = (i.toFloat() / segments) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segments) * 2f * PI.toFloat()
            val x0 = cx + cos(a0) * radius
            val z0 = cz + sin(a0) * radius
            val x1 = cx + cos(a1) * radius
            val z1 = cz + sin(a1) * radius
            addQuad(x0, yBot, z0, x0, yTop, z0, x1, yTop, z1, x1, yBot, z1, r, g, b, shininess, matType)
            addTri(cx, yTop, cz, x0, yTop, z0, x1, yTop, z1, r, g, b, shininess, matType)
        }
    }

    private fun pushVert(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        r: Float, g: Float, b: Float,
        shininess: Float, matType: Float
    ) {
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(r); verts.add(g); verts.add(b)
        verts.add(shininess); verts.add(matType)
    }

    fun build(): MeshGpu = MeshGpu(verts.toFloatArray(), inds.toShortArray())
}

object MeshBuilder {

    // MatTypes:
    // 0 = standard colored
    // 1 = emissive headlight (white/cyan)
    // 2 = reflective tinted glass
    // 3 = metallic rim/exhaust (uses uRimColor when uUseCustomPaint=1)
    // 4 = carbon fiber trim
    // 5 = primary car paint (uses uPaintColor when uUseCustomPaint=1)
    // 6 = racing stripe
    // 7 = emissive taillight (red, boosts on brake)
    // 8 = building lit window

    fun buildSupercarBody(
        style: BodyStyle,
        hasRearWing: Boolean,
        hasStripe: Boolean,
        exhaustCount: Int
    ): MeshGpu {
        val m = MeshCollector()

        val noseHeight = when (style) {
            BodyStyle.WEDGE_V12 -> 0.44f
            BodyStyle.HYPER_TEARDROP -> 0.46f
            BodyStyle.MUSCLE_COUPE -> 0.56f
            else -> 0.48f
        }
        val cabinPeak = when (style) {
            BodyStyle.WEDGE_V12 -> 1.07f
            BodyStyle.HYPER_TEARDROP -> 1.10f
            BodyStyle.MUSCLE_COUPE -> 1.24f
            BodyStyle.TRACK_WING -> 1.18f
            BodyStyle.MID_ENGINE_GT -> 1.12f
        }
        val rearDeckH = when (style) {
            BodyStyle.WEDGE_V12 -> 0.78f
            BodyStyle.MUSCLE_COUPE -> 0.88f
            else -> 0.80f
        }

        // Carbon front splitter & underbody floor
        m.addWedge(1.94f, 0.14f, 0.22f, -2.30f, 1.98f, 0.14f, 0.22f, 2.24f, 0.08f, 0.09f, 0.11f, 24f, 4f)
        // Side skirts
        m.addBox(-0.99f, 0.22f, 0.0f, 0.08f, 0.14f, 2.4f, 0.09f, 0.10f, 0.12f, 24f, 4f)
        m.addBox(0.99f, 0.22f, 0.0f, 0.08f, 0.14f, 2.4f, 0.09f, 0.10f, 0.12f, 24f, 4f)

        // Front hood wedge (painted)
        m.addWedge(1.78f, 0.22f, noseHeight, -2.22f, 1.96f, 0.22f, 0.72f, -0.82f, 1f, 1f, 1f, 72f, 5f)
        // Mid waist body (painted)
        m.addWedge(1.96f, 0.22f, 0.72f, -0.82f, 2.02f, 0.22f, rearDeckH, 1.15f, 1f, 1f, 1f, 72f, 5f)
        // Rear haunches & engine deck (painted)
        m.addWedge(2.02f, 0.26f, rearDeckH, 1.15f, 1.90f, 0.34f, rearDeckH - 0.04f, 2.18f, 1f, 1f, 1f, 72f, 5f)

        // Side air intakes (carbon)
        m.addBox(-0.99f, 0.50f, 0.52f, 0.10f, 0.28f, 0.78f, 0.06f, 0.07f, 0.09f, 20f, 4f)
        m.addBox(0.99f, 0.50f, 0.52f, 0.10f, 0.28f, 0.78f, 0.06f, 0.07f, 0.09f, 20f, 4f)

        // Flared front & rear fender arches
        m.addBox(-0.95f, 0.48f, -1.32f, 0.16f, 0.34f, 0.92f, 1f, 1f, 1f, 72f, 5f)
        m.addBox(0.95f, 0.48f, -1.32f, 0.16f, 0.34f, 0.92f, 1f, 1f, 1f, 72f, 5f)
        m.addBox(-0.98f, 0.52f, 1.32f, 0.18f, 0.38f, 1.02f, 1f, 1f, 1f, 72f, 5f)
        m.addBox(0.98f, 0.52f, 1.32f, 0.18f, 0.38f, 1.02f, 1f, 1f, 1f, 72f, 5f)

        // Swept cabin glass canopy + painted roof panel
        m.addWedge(1.44f, 0.70f, cabinPeak, -0.82f, 1.36f, 0.72f, cabinPeak, 0.28f, 0.08f, 0.12f, 0.18f, 96f, 2f)
        m.addWedge(1.36f, 0.72f, cabinPeak, 0.28f, 1.48f, rearDeckH - 0.02f, rearDeckH + 0.05f, 1.45f, 0.08f, 0.12f, 0.18f, 96f, 2f)
        // Painted roof cap
        m.addWedge(1.22f, cabinPeak - 0.04f, cabinPeak + 0.02f, -0.25f, 1.18f, cabinPeak - 0.04f, cabinPeak + 0.02f, 0.55f, 1f, 1f, 1f, 72f, 5f)

        // Side mirrors
        m.addBox(-0.96f, 0.76f, -0.55f, 0.18f, 0.09f, 0.14f, 1f, 1f, 1f, 64f, 5f)
        m.addBox(0.96f, 0.76f, -0.55f, 0.18f, 0.09f, 0.14f, 1f, 1f, 1f, 64f, 5f)

        // Optional dual racing stripe
        if (hasStripe) {
            m.addWedge(0.26f, noseHeight + 0.01f, noseHeight + 0.02f, -2.18f, 0.28f, 0.72f, 0.73f, -0.82f, 0.94f, 0.95f, 0.98f, 48f, 6f)
            m.addBox(0f, cabinPeak + 0.025f, 0.15f, 0.26f, 0.02f, 0.78f, 0.94f, 0.95f, 0.98f, 48f, 6f)
            m.addBox(0f, rearDeckH + 0.01f, 1.75f, 0.26f, 0.02f, 0.72f, 0.94f, 0.95f, 0.98f, 48f, 6f)
        }

        // Front grille & LED headlights
        m.addBox(0f, 0.28f, -2.23f, 1.10f, 0.16f, 0.08f, 0.05f, 0.05f, 0.07f, 16f, 4f)
        m.addBox(-0.68f, 0.39f, -2.21f, 0.36f, 0.10f, 0.08f, 0.95f, 0.98f, 1.0f, 16f, 1f)
        m.addBox(0.68f, 0.39f, -2.21f, 0.36f, 0.10f, 0.08f, 0.95f, 0.98f, 1.0f, 16f, 1f)

        // Rear diffuser & LED taillights
        m.addBox(0f, 0.25f, 2.20f, 1.40f, 0.20f, 0.10f, 0.06f, 0.06f, 0.08f, 24f, 4f)
        m.addBox(-0.64f, 0.58f, 2.19f, 0.44f, 0.10f, 0.06f, 1.0f, 0.10f, 0.12f, 16f, 7f)
        m.addBox(0.64f, 0.58f, 2.19f, 0.44f, 0.10f, 0.06f, 1.0f, 0.10f, 0.12f, 16f, 7f)
        m.addBox(0f, 0.58f, 2.19f, 0.80f, 0.045f, 0.05f, 1.0f, 0.08f, 0.10f, 16f, 7f)

        // Exhaust pipes
        if (exhaustCount >= 4) {
            for (x in listOf(-0.34f, -0.18f, 0.18f, 0.34f)) {
                m.addCylinderZ(x, 0.29f, 2.23f, 0.05f, 0.12f, 8, 0.8f, 0.85f, 0.9f, 80f, 3f)
            }
        } else {
            m.addCylinderZ(-0.28f, 0.29f, 2.23f, 0.065f, 0.12f, 8, 0.8f, 0.85f, 0.9f, 80f, 3f)
            m.addCylinderZ(0.28f, 0.29f, 2.23f, 0.065f, 0.12f, 8, 0.8f, 0.85f, 0.9f, 80f, 3f)
        }

        // GT Rear Wing
        if (hasRearWing) {
            m.addBox(-0.46f, rearDeckH + 0.16f, 1.94f, 0.06f, 0.32f, 0.18f, 0.08f, 0.09f, 0.11f, 24f, 4f)
            m.addBox(0.46f, rearDeckH + 0.16f, 1.94f, 0.06f, 0.32f, 0.18f, 0.08f, 0.09f, 0.11f, 24f, 4f)
            // Wing main plane
            m.addBox(0f, rearDeckH + 0.33f, 1.98f, 1.92f, 0.05f, 0.32f, 0.08f, 0.09f, 0.11f, 32f, 4f)
            // Endplates (painted)
            m.addBox(-0.96f, rearDeckH + 0.32f, 1.98f, 0.05f, 0.18f, 0.38f, 1f, 1f, 1f, 64f, 5f)
            m.addBox(0.96f, rearDeckH + 0.32f, 1.98f, 0.05f, 0.18f, 0.38f, 1f, 1f, 1f, 64f, 5f)
        }

        return m.build()
    }

    fun buildWheel(): MeshGpu {
        val m = MeshCollector()
        // Outer rubber tire
        m.addCylinderX(0f, 0f, 0f, 0.34f, 0.28f, 16, 0.10f, 0.10f, 0.12f, 12f, 0f)
        // Alloy rim face
        m.addCylinderX(0f, 0f, 0f, 0.23f, 0.29f, 14, 0.85f, 0.88f, 0.92f, 80f, 3f)
        // Center hub cap
        m.addCylinderX(0f, 0f, 0f, 0.07f, 0.305f, 10, 0.15f, 0.16f, 0.2f, 40f, 4f)
        return m.build()
    }

    fun buildCockpitFrame(): MeshGpu {
        val m = MeshCollector()
        // Front hood visible through windshield (painted)
        m.addWedge(1.56f, -0.35f, -0.20f, -1.85f, 1.66f, -0.30f, -0.10f, -0.45f, 1f, 1f, 1f, 72f, 5f)
        // Carbon dashboard cowl
        m.addBox(0f, -0.18f, -0.52f, 1.64f, 0.22f, 0.42f, 0.08f, 0.09f, 0.11f, 20f, 4f)
        // Glowing digital cluster strip
        m.addBox(0f, -0.09f, -0.36f, 0.48f, 0.07f, 0.04f, 0.0f, 0.88f, 1.0f, 16f, 1f)
        // Left & Right A-pillars
        m.addBox(-0.78f, 0.24f, -0.48f, 0.09f, 0.78f, 0.14f, 0.07f, 0.08f, 0.10f, 24f, 4f)
        m.addBox(0.78f, 0.24f, -0.48f, 0.09f, 0.78f, 0.14f, 0.07f, 0.08f, 0.10f, 24f, 4f)
        // Top windshield header
        m.addBox(0f, 0.58f, -0.44f, 1.66f, 0.08f, 0.18f, 0.06f, 0.07f, 0.09f, 24f, 4f)
        return m.build()
    }

    fun buildSteeringWheel(): MeshGpu {
        val m = MeshCollector()
        val segs = 16
        val rOuter = 0.17f
        for (i in 0 until segs) {
            val a0 = (i.toFloat() / segs) * 2f * PI.toFloat()
            val a1 = ((i + 1).toFloat() / segs) * 2f * PI.toFloat()
            val x0 = cos(a0) * rOuter; val y0 = sin(a0) * rOuter
            val x1 = cos(a1) * rOuter; val y1 = sin(a1) * rOuter
            val cx = (x0 + x1) * 0.5f; val cy = (y0 + y1) * 0.5f
            val isTopStripe = i == 3 || i == 4
            val colR = if (isTopStripe) 1.0f else 0.10f
            val colG = if (isTopStripe) 0.35f else 0.11f
            val colB = if (isTopStripe) 0.10f else 0.13f
            m.addBox(cx, cy, 0f, 0.045f, 0.045f, 0.035f, colR, colG, colB, 28f, 4f)
        }
        // Center hub + spokes
        m.addBox(0f, 0f, 0f, 0.12f, 0.10f, 0.04f, 0.12f, 0.13f, 0.16f, 36f, 4f)
        m.addBox(0f, 0f, 0f, 0.30f, 0.032f, 0.025f, 0.72f, 0.76f, 0.82f, 64f, 3f)
        m.addBox(0f, -0.07f, 0f, 0.035f, 0.14f, 0.025f, 0.72f, 0.76f, 0.82f, 64f, 3f)
        return m.build()
    }

    /**
     * type: 0=Sedan, 1=SUV, 2=Cargo Truck, 3=Sports Coupe
     */
    fun buildTrafficVehicle(type: Int, r: Float, g: Float, b: Float): MeshGpu {
        val m = MeshCollector()
        when (type) {
            2 -> { // Cargo Truck
                // Cab
                m.addBox(0f, 0.82f, -1.95f, 2.08f, 1.32f, 1.35f, r, g, b, 32f, 0f)
                m.addBox(0f, 1.08f, -2.63f, 1.80f, 0.56f, 0.05f, 0.08f, 0.12f, 0.18f, 80f, 2f)
                // Cargo trailer box
                m.addBox(0f, 1.35f, 0.65f, 2.22f, 2.15f, 3.65f, 0.84f, 0.86f, 0.90f, 20f, 0f)
                // Headlights & Taillights
                m.addBox(-0.76f, 0.48f, -2.64f, 0.30f, 0.14f, 0.05f, 1f, 0.98f, 0.9f, 16f, 1f)
                m.addBox(0.76f, 0.48f, -2.64f, 0.30f, 0.14f, 0.05f, 1f, 0.98f, 0.9f, 16f, 1f)
                m.addBox(-0.82f, 0.52f, 2.48f, 0.34f, 0.16f, 0.05f, 1f, 0.12f, 0.12f, 16f, 7f)
                m.addBox(0.82f, 0.52f, 2.48f, 0.34f, 0.16f, 0.05f, 1f, 0.12f, 0.12f, 16f, 7f)
                // Wheels
                for (wx in listOf(-0.98f, 0.98f)) {
                    for (wz in listOf(-1.85f, 0.3f, 1.75f)) {
                        m.addCylinderX(wx, 0.38f, wz, 0.38f, 0.28f, 12, 0.10f, 0.10f, 0.12f, 10f, 0f)
                    }
                }
            }
            1 -> { // SUV
                m.addBox(0f, 0.66f, 0f, 1.92f, 0.66f, 4.35f, r, g, b, 56f, 0f)
                m.addWedge(1.68f, 0.96f, 1.48f, -0.95f, 1.66f, 0.96f, 1.48f, 1.55f, 0.08f, 0.12f, 0.18f, 80f, 2f)
                m.addBox(0f, 1.49f, 0.35f, 1.56f, 0.06f, 2.15f, r, g, b, 56f, 0f)
                m.addBox(-0.68f, 0.64f, -2.18f, 0.34f, 0.14f, 0.05f, 1f, 0.98f, 0.9f, 16f, 1f)
                m.addBox(0.68f, 0.64f, -2.18f, 0.34f, 0.14f, 0.05f, 1f, 0.98f, 0.9f, 16f, 1f)
                m.addBox(-0.68f, 0.72f, 2.18f, 0.38f, 0.14f, 0.05f, 1f, 0.12f, 0.12f, 16f, 7f)
                m.addBox(0.68f, 0.72f, 2.18f, 0.38f, 0.14f, 0.05f, 1f, 0.12f, 0.12f, 16f, 7f)
                for (wx in listOf(-0.92f, 0.92f)) {
                    for (wz in listOf(-1.32f, 1.32f)) {
                        m.addCylinderX(wx, 0.36f, wz, 0.36f, 0.25f, 12, 0.10f, 0.10f, 0.12f, 12f, 0f)
                    }
                }
            }
            else -> { // Sedan / Sports Coupe
                val roofH = if (type == 3) 1.15f else 1.30f
                m.addWedge(1.74f, 0.24f, 0.62f, -2.12f, 1.84f, 0.24f, 0.78f, 2.08f, r, g, b, 64f, 0f)
                m.addWedge(1.42f, 0.72f, roofH, -0.78f, 1.38f, 0.76f, roofH, 0.95f, 0.08f, 0.12f, 0.18f, 88f, 2f)
                m.addBox(0f, roofH + 0.01f, 0.12f, 1.26f, 0.05f, 1.08f, r, g, b, 64f, 0f)
                m.addBox(-0.62f, 0.46f, -2.13f, 0.32f, 0.11f, 0.05f, 1f, 0.98f, 0.9f, 16f, 1f)
                m.addBox(0.62f, 0.46f, -2.13f, 0.32f, 0.11f, 0.05f, 1f, 0.98f, 0.9f, 16f, 1f)
                m.addBox(-0.62f, 0.58f, 2.09f, 0.36f, 0.12f, 0.05f, 1f, 0.12f, 0.12f, 16f, 7f)
                m.addBox(0.62f, 0.58f, 2.09f, 0.36f, 0.12f, 0.05f, 1f, 0.12f, 0.12f, 16f, 7f)
                for (wx in listOf(-0.88f, 0.88f)) {
                    for (wz in listOf(-1.26f, 1.26f)) {
                        m.addCylinderX(wx, 0.32f, wz, 0.32f, 0.24f, 12, 0.10f, 0.10f, 0.12f, 12f, 0f)
                    }
                }
            }
        }
        return m.build()
    }

    fun buildCoin(): MeshGpu {
        val m = MeshCollector()
        m.addCylinderZ(0f, 0f, 0f, 0.55f, 0.14f, 16, 1.0f, 0.78f, 0.10f, 96f, 3f)
        m.addCylinderZ(0f, 0f, 0f, 0.38f, 0.17f, 12, 1.0f, 0.90f, 0.32f, 96f, 1f)
        return m.build()
    }

    fun buildNitroCanister(): MeshGpu {
        val m = MeshCollector()
        m.addCylinderY(0f, -0.45f, 0f, 0.28f, 0.85f, 12, 0.0f, 0.82f, 1.0f, 64f, 1f)
        m.addCylinderY(0f, 0.40f, 0f, 0.14f, 0.22f, 10, 0.85f, 0.90f, 0.96f, 80f, 3f)
        return m.build()
    }

    fun buildBarrierObstacle(): MeshGpu {
        val m = MeshCollector()
        // Striped construction barrier + warning beacon
        m.addBox(0f, 0.38f, 0f, 2.15f, 0.76f, 0.42f, 0.95f, 0.35f, 0.08f, 24f, 0f)
        m.addBox(-0.62f, 0.48f, 0f, 0.35f, 0.55f, 0.45f, 0.96f, 0.96f, 0.98f, 24f, 0f)
        m.addBox(0.62f, 0.48f, 0f, 0.35f, 0.55f, 0.45f, 0.96f, 0.96f, 0.98f, 24f, 0f)
        m.addBox(-0.85f, 0.85f, 0f, 0.18f, 0.18f, 0.18f, 1.0f, 0.55f, 0.0f, 16f, 1f)
        m.addBox(0.85f, 0.85f, 0f, 0.18f, 0.18f, 0.18f, 1.0f, 0.55f, 0.0f, 16f, 1f)
        return m.build()
    }

    fun buildSkyscraper(height: Float, width: Float, depth: Float): MeshGpu {
        val m = MeshCollector()
        m.addBox(0f, height * 0.5f, 0f, width, height, depth, 0.12f, 0.15f, 0.22f, 32f, 0f)
        // Illuminated vertical window bands (matType 8 glows at night!)
        val floors = (height / 3.8f).toInt().coerceIn(3, 10)
        for (f in 1 until floors) {
            val y = f * (height / floors)
            m.addBox(0f, y, 0f, width + 0.08f, 0.95f, depth + 0.08f, 0.45f, 0.78f, 1.0f, 16f, 8f)
        }
        // Rooftop neon beacon
        m.addBox(0f, height + 0.25f, 0f, width * 0.8f, 0.5f, depth * 0.8f, 0.0f, 0.9f, 1.0f, 16f, 1f)
        return m.build()
    }

    fun buildStreetLamp(): MeshGpu {
        val m = MeshCollector()
        m.addCylinderY(0f, 0f, 0f, 0.10f, 6.2f, 8, 0.35f, 0.38f, 0.44f, 48f, 3f)
        m.addBox(0.85f, 6.1f, 0f, 1.85f, 0.12f, 0.14f, 0.35f, 0.38f, 0.44f, 48f, 3f)
        m.addBox(1.55f, 5.95f, 0f, 0.55f, 0.12f, 0.32f, 1.0f, 0.92f, 0.72f, 16f, 1f)
        return m.build()
    }

    fun buildPineTree(): MeshGpu {
        val m = MeshCollector()
        m.addCylinderY(0f, 0f, 0f, 0.28f, 2.2f, 8, 0.32f, 0.20f, 0.12f, 8f, 0f)
        m.addConeY(0f, 1.6f, 0f, 2.1f, 3.6f, 8, 0.08f, 0.34f, 0.14f, 8f, 0f)
        m.addConeY(0f, 3.4f, 0f, 1.6f, 3.2f, 8, 0.10f, 0.42f, 0.18f, 8f, 0f)
        m.addConeY(0f, 5.2f, 0f, 1.1f, 2.6f, 8, 0.12f, 0.48f, 0.20f, 8f, 0f)
        return m.build()
    }

    fun buildMountainPeak(): MeshGpu {
        val m = MeshCollector()
        m.addConeY(0f, 0f, 0f, 16f, 22f, 6, 0.30f, 0.34f, 0.40f, 8f, 0f)
        // Snow cap
        m.addConeY(0f, 14.5f, 0f, 5.6f, 7.8f, 6, 0.90f, 0.94f, 0.98f, 24f, 0f)
        return m.build()
    }

    fun buildPalmTree(): MeshGpu {
        val m = MeshCollector()
        m.addCylinderY(0f, 0f, 0f, 0.22f, 6.4f, 8, 0.42f, 0.30f, 0.18f, 8f, 0f)
        for (i in 0 until 6) {
            val a = i * (PI.toFloat() / 3f)
            val dx = cos(a) * 1.4f
            val dz = sin(a) * 1.4f
            m.addBox(dx, 6.2f, dz, 1.9f, 0.12f, 0.55f, 0.14f, 0.52f, 0.18f, 12f, 0f)
        }
        return m.build()
    }

    fun buildGuardrailSegment(length: Float): MeshGpu {
        val m = MeshCollector()
        m.addBox(0f, 0.58f, 0f, 0.14f, 0.24f, length, 0.68f, 0.72f, 0.76f, 48f, 3f)
        for (zOff in listOf(-length * 0.35f, 0f, length * 0.35f)) {
            m.addBox(0f, 0.32f, zOff, 0.18f, 0.64f, 0.14f, 0.45f, 0.48f, 0.52f, 24f, 0f)
        }
        return m.build()
    }

    fun buildTurntable(): MeshGpu {
        val m = MeshCollector()
        m.addCylinderY(0f, -0.22f, 0f, 3.25f, 0.22f, 32, 0.12f, 0.15f, 0.22f, 80f, 4f)
        m.addCylinderY(0f, -0.20f, 0f, 3.30f, 0.06f, 32, 0.0f, 0.88f, 1.0f, 16f, 1f)
        return m.build()
    }
}
