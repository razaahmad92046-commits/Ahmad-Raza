package com.example.engine

import android.opengl.GLES20
import android.util.Log

object ShaderCompiler {
    private const val TAG = "ApexGL"

    fun createProgram(vertexSrc: String, fragmentSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertexSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSrc)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e(TAG, "Program link error: ${GLES20.glGetProgramInfoLog(program)}")
            GLES20.glDeleteProgram(program)
            return 0
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e(TAG, "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }
}

class LitReflectShader {
    val program: Int
    val aPosition: Int
    val aNormal: Int
    val aColor: Int
    val aMatParams: Int

    val uMVPMatrix: Int
    val uModelMatrix: Int
    val uCameraPos: Int
    val uSunDir: Int
    val uSunColor: Int
    val uSkyColor: Int
    val uHorizonColor: Int
    val uGroundColor: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uPaintColor: Int
    val uRimColor: Int
    val uUseCustomPaint: Int
    val uBrakeBoost: Int
    val uNightFactor: Int
    val uCurveStrength: Int
    val uCurvePhase: Int
    val uPlayerZ: Int

    init {
        val vs = """
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            attribute vec3 aColor;
            attribute vec2 aMatParams;

            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            uniform float uCurveStrength;
            uniform float uCurvePhase;
            uniform float uPlayerZ;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec2 vMatParams;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                float dz = max(0.0, uPlayerZ - worldPos.z);
                float bend = sin(dz * 0.012 + uCurvePhase) * (dz * dz * uCurveStrength);
                worldPos.x += bend;
                vWorldPos = worldPos.xyz;
                vNormal = normalize((uModelMatrix * vec4(aNormal, 0.0)).xyz);
                vColor = aColor;
                vMatParams = aMatParams;
                gl_Position = uMVPMatrix * vec4(worldPos.xyz, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;

            varying vec3 vWorldPos;
            varying vec3 vNormal;
            varying vec3 vColor;
            varying vec2 vMatParams;

            uniform vec3 uCameraPos;
            uniform vec3 uSunDir;
            uniform vec3 uSunColor;
            uniform vec3 uSkyColor;
            uniform vec3 uHorizonColor;
            uniform vec3 uGroundColor;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform vec3 uPaintColor;
            uniform vec3 uRimColor;
            uniform float uUseCustomPaint;
            uniform float uBrakeBoost;
            uniform float uNightFactor;

            void main() {
                vec3 N = normalize(vNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 L = normalize(uSunDir);

                float matType = vMatParams.y;
                float shininess = max(4.0, vMatParams.x);

                vec3 baseColor = vColor;
                if (uUseCustomPaint > 0.5) {
                    if (matType > 4.5 && matType < 5.5) {
                        baseColor = uPaintColor;
                    } else if (matType > 2.5 && matType < 3.5) {
                        baseColor = uRimColor;
                    }
                }

                // Emissive headlights (matType == 1)
                if (matType > 0.5 && matType < 1.5) {
                    vec3 emit = baseColor * (1.2 + uNightFactor * 1.4);
                    float dist = length(uCameraPos - vWorldPos);
                    float fog = exp(-dist * dist * uFogDensity * uFogDensity);
                    gl_FragColor = vec4(mix(uFogColor, clamp(emit, 0.0, 1.0), fog), 1.0);
                    return;
                }

                // Emissive taillights (matType == 7)
                if (matType > 6.5 && matType < 7.5) {
                    vec3 emit = baseColor * (0.85 + uNightFactor * 0.9 + uBrakeBoost * 1.4);
                    float dist = length(uCameraPos - vWorldPos);
                    float fog = exp(-dist * dist * uFogDensity * uFogDensity);
                    gl_FragColor = vec4(mix(uFogColor, clamp(emit, 0.0, 1.0), fog), 1.0);
                    return;
                }

                // Lit window glow at night (matType == 8)
                if (matType > 7.5 && matType < 8.5) {
                    float windowGlow = mix(0.25, 1.35, uNightFactor);
                    vec3 winCol = baseColor * windowGlow;
                    float dist = length(uCameraPos - vWorldPos);
                    float fog = exp(-dist * dist * uFogDensity * uFogDensity);
                    gl_FragColor = vec4(mix(uFogColor, clamp(winCol, 0.0, 1.0), fog), 1.0);
                    return;
                }

                // Hemisphere ambient
                float hemi = N.y * 0.5 + 0.5;
                vec3 ambient = mix(uGroundColor, uSkyColor, hemi) * (0.45 - 0.18 * uNightFactor);

                // Diffuse sun/moon
                float diff = max(dot(N, L), 0.0);
                vec3 diffuse = baseColor * (ambient + uSunColor * diff * 0.85);

                // Blinn-Phong Specular
                vec3 H = normalize(L + V);
                float specPow = pow(max(dot(N, H), 0.0), shininess);
                float specStrength = 0.25;
                float reflStrength = 0.08;

                if (matType > 4.5 && matType < 5.5) { // Car clearcoat paint
                    specStrength = 1.15;
                    reflStrength = 0.55;
                } else if (matType > 1.5 && matType < 2.5) { // Tinted glass
                    specStrength = 1.4;
                    reflStrength = 0.78;
                } else if (matType > 2.5 && matType < 3.5) { // Metallic alloy rims/exhaust
                    specStrength = 1.3;
                    reflStrength = 0.65;
                } else if (matType > 3.5 && matType < 4.5) { // Carbon fiber
                    specStrength = 0.55;
                    reflStrength = 0.22;
                }

                vec3 specular = uSunColor * specPow * specStrength;

                // Procedural environment reflection (sky + bright horizon band + ground)
                vec3 R = reflect(-V, N);
                float ry = clamp(R.y, -1.0, 1.0);
                vec3 envCol = (ry >= 0.0)
                    ? mix(uHorizonColor, uSkyColor, pow(ry, 0.65))
                    : mix(uHorizonColor * 0.7, uGroundColor, pow(-ry, 0.7));
                // Studio / horizon bright streak for crisp supercar reflections
                float horizonBand = exp(-abs(R.y) * 10.0) * 0.45;
                envCol += uHorizonColor * horizonBand;

                float ndotv = max(dot(N, V), 0.0);
                float fresnel = 0.05 + 0.95 * pow(1.0 - ndotv, 3.5);
                vec3 color = diffuse + specular + envCol * fresnel * reflStrength;

                // Distance Fog
                float dist = length(uCameraPos - vWorldPos);
                float fog = exp(-dist * dist * uFogDensity * uFogDensity);
                color = mix(uFogColor, clamp(color, 0.0, 1.0), fog);

                gl_FragColor = vec4(color, 1.0);
            }
        """.trimIndent()

        program = ShaderCompiler.createProgram(vs, fs)
        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        aNormal = GLES20.glGetAttribLocation(program, "aNormal")
        aColor = GLES20.glGetAttribLocation(program, "aColor")
        aMatParams = GLES20.glGetAttribLocation(program, "aMatParams")

        uMVPMatrix = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uSunDir = GLES20.glGetUniformLocation(program, "uSunDir")
        uSunColor = GLES20.glGetUniformLocation(program, "uSunColor")
        uSkyColor = GLES20.glGetUniformLocation(program, "uSkyColor")
        uHorizonColor = GLES20.glGetUniformLocation(program, "uHorizonColor")
        uGroundColor = GLES20.glGetUniformLocation(program, "uGroundColor")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uPaintColor = GLES20.glGetUniformLocation(program, "uPaintColor")
        uRimColor = GLES20.glGetUniformLocation(program, "uRimColor")
        uUseCustomPaint = GLES20.glGetUniformLocation(program, "uUseCustomPaint")
        uBrakeBoost = GLES20.glGetUniformLocation(program, "uBrakeBoost")
        uNightFactor = GLES20.glGetUniformLocation(program, "uNightFactor")
        uCurveStrength = GLES20.glGetUniformLocation(program, "uCurveStrength")
        uCurvePhase = GLES20.glGetUniformLocation(program, "uCurvePhase")
        uPlayerZ = GLES20.glGetUniformLocation(program, "uPlayerZ")
    }
}

class RoadShader {
    val program: Int
    val aPosition: Int
    val aUv: Int
    val uMVPMatrix: Int
    val uModelMatrix: Int
    val uRoadPlayerZ: Int
    val uCameraPos: Int
    val uPlayerPos: Int
    val uFogColor: Int
    val uFogDensity: Int
    val uWetness: Int
    val uNightFactor: Int
    val uHorizonColor: Int
    val uShoulderColor: Int
    val uCurveStrength: Int
    val uCurvePhase: Int

    init {
        val vs = """
            attribute vec3 aPosition;
            attribute vec2 aUv;

            uniform mat4 uMVPMatrix;
            uniform mat4 uModelMatrix;
            uniform float uRoadPlayerZ;
            uniform float uCurveStrength;
            uniform float uCurvePhase;

            varying vec3 vWorldPos;
            varying vec2 vUv;
            varying float vRelZ;
            varying float vStripeZ;

            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                float dz = max(0.0, uRoadPlayerZ - worldPos.z);
                float bend = sin(dz * 0.012 + uCurvePhase) * (dz * dz * uCurveStrength);
                worldPos.x += bend;
                vWorldPos = worldPos.xyz;
                vUv = aUv;
                vRelZ = worldPos.z - uRoadPlayerZ;
                vStripeZ = mod(-worldPos.z, 200.0);
                gl_Position = uMVPMatrix * vec4(worldPos.xyz, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;

            varying vec3 vWorldPos;
            varying vec2 vUv;
            varying float vRelZ;
            varying float vStripeZ;

            uniform vec3 uCameraPos;
            uniform vec3 uPlayerPos;
            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uWetness;
            uniform float uNightFactor;
            uniform vec3 uHorizonColor;
            uniform vec3 uShoulderColor;

            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
            }

            void main() {
                // Road width mapped to vUv.x in [0..1], 4 lanes in [0.12..0.88]
                float u = vUv.x;
                float zWorld = vStripeZ;

                // Subtle asphalt grain
                float grain = hash(floor(vec2(u * 260.0, zWorld * 4.0))) * 0.06;
                vec3 asphalt = vec3(0.09 + grain, 0.10 + grain, 0.12 + grain);
                asphalt *= mix(1.0, 0.42, uNightFactor);

                // Shoulder / grass / sidewalk outer edges
                float onRoad = smoothstep(0.08, 0.10, u) * (1.0 - smoothstep(0.90, 0.92, u));
                vec3 ground = uShoulderColor * mix(1.0, 0.28, uNightFactor);
                vec3 col = mix(ground, asphalt, onRoad);

                // Outer solid edge lines
                float leftEdge = smoothstep(0.009, 0.002, abs(u - 0.115));
                float rightEdge = smoothstep(0.009, 0.002, abs(u - 0.885));
                // Rumble curb alternating red/white
                float curbMask = smoothstep(0.014, 0.004, abs(u - 0.098)) + smoothstep(0.014, 0.004, abs(u - 0.902));
                float curbStripe = step(0.5, fract(zWorld * 0.25));
                vec3 curbColor = mix(vec3(0.85, 0.15, 0.15), vec3(0.92, 0.92, 0.92), curbStripe);
                col = mix(col, curbColor * mix(1.0, 0.55, uNightFactor), clamp(curbMask, 0.0, 1.0));

                // 3 dashed lane dividers for 4 lanes (0.115..0.885 -> spacing 0.1925)
                float dash = smoothstep(0.45, 0.52, fract(zWorld * 0.09));
                float lane1 = smoothstep(0.006, 0.001, abs(u - 0.3075)) * dash;
                float lane2 = smoothstep(0.006, 0.001, abs(u - 0.5000)) * dash;
                float lane3 = smoothstep(0.006, 0.001, abs(u - 0.6925)) * dash;

                vec3 lineColor = vec3(0.92, 0.94, 0.98) * mix(1.0, 0.85, uNightFactor);
                vec3 centerColor = vec3(1.0, 0.78, 0.15) * mix(1.0, 0.85, uNightFactor);
                col = mix(col, lineColor, clamp(leftEdge + rightEdge + lane1 + lane3, 0.0, 1.0));
                col = mix(col, centerColor, clamp(lane2, 0.0, 1.0));

                // Wet road reflection shimmer in Rain
                if (uWetness > 0.05) {
                    vec3 V = normalize(uCameraPos - vWorldPos);
                    float fresnel = pow(1.0 - max(V.y, 0.0), 3.0);
                    float puddle = sin(u * 40.0 + zWorld * 0.3) * 0.5 + 0.5;
                    col = mix(col, uHorizonColor * 0.85, uWetness * fresnel * (0.28 + 0.25 * puddle) * onRoad);
                }

                // Player car dual headlight cones projected ahead on the asphalt
                float aheadZ = -vRelZ;
                if (aheadZ > 0.5 && aheadZ < 52.0) {
                    float spread = 0.9 + aheadZ * 0.14;
                    float dxLeft = abs(vWorldPos.x - (uPlayerPos.x - 0.68));
                    float dxRight = abs(vWorldPos.x - (uPlayerPos.x + 0.68));
                    float coneL = smoothstep(spread, 0.1, dxLeft);
                    float coneR = smoothstep(spread, 0.1, dxRight);
                    float fadeZ = (1.0 - aheadZ / 52.0);
                    float beam = (coneL + coneR) * fadeZ * fadeZ;
                    col += vec3(0.85, 0.92, 1.0) * beam * (0.15 + 0.75 * uNightFactor);
                }

                float dist = length(uCameraPos - vWorldPos);
                float fog = exp(-dist * dist * uFogDensity * uFogDensity);
                col = mix(uFogColor, clamp(col, 0.0, 1.0), fog);

                gl_FragColor = vec4(col, 1.0);
            }
        """.trimIndent()

        program = ShaderCompiler.createProgram(vs, fs)
        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        aUv = GLES20.glGetAttribLocation(program, "aUv")
        uMVPMatrix = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uModelMatrix = GLES20.glGetUniformLocation(program, "uModelMatrix")
        uRoadPlayerZ = GLES20.glGetUniformLocation(program, "uRoadPlayerZ")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uPlayerPos = GLES20.glGetUniformLocation(program, "uPlayerPos")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uWetness = GLES20.glGetUniformLocation(program, "uWetness")
        uNightFactor = GLES20.glGetUniformLocation(program, "uNightFactor")
        uHorizonColor = GLES20.glGetUniformLocation(program, "uHorizonColor")
        uShoulderColor = GLES20.glGetUniformLocation(program, "uShoulderColor")
        uCurveStrength = GLES20.glGetUniformLocation(program, "uCurveStrength")
        uCurvePhase = GLES20.glGetUniformLocation(program, "uCurvePhase")
    }
}

class SkyShader {
    val program: Int
    val aPosition: Int
    val uTopColor: Int
    val uHorizonColor: Int
    val uSunColor: Int
    val uSunScreenPos: Int
    val uNightFactor: Int
    val uTime: Int

    init {
        val vs = """
            attribute vec2 aPosition;
            varying vec2 vScreenUv;
            void main() {
                vScreenUv = aPosition * 0.5 + 0.5;
                gl_Position = vec4(aPosition, 0.999, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            varying vec2 vScreenUv;

            uniform vec3 uTopColor;
            uniform vec3 uHorizonColor;
            uniform vec3 uSunColor;
            uniform vec2 uSunScreenPos;
            uniform float uNightFactor;
            uniform float uTime;

            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
            }

            void main() {
                float y = clamp((vScreenUv.y - 0.32) / 0.68, 0.0, 1.0);
                vec3 col = mix(uHorizonColor, uTopColor, pow(y, 0.6));

                // Sun or Moon disc + atmospheric halo
                vec2 d = vScreenUv - uSunScreenPos;
                d.x *= 1.75;
                float dist = length(d);
                float halo = exp(-dist * 5.5) * 0.55;
                float disc = smoothstep(0.048, 0.036, dist);
                col += uSunColor * (halo + disc * 0.95);

                // Stars at night
                if (uNightFactor > 0.2 && vScreenUv.y > 0.48) {
                    vec2 starGrid = floor(vScreenUv * vec2(140.0, 80.0));
                    float rnd = hash(starGrid);
                    if (rnd > 0.985) {
                        float twinkle = 0.5 + 0.5 * sin(uTime * 3.0 + rnd * 50.0);
                        col += vec3(0.85, 0.92, 1.0) * twinkle * uNightFactor * (vScreenUv.y - 0.45);
                    }
                }

                gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
            }
        """.trimIndent()

        program = ShaderCompiler.createProgram(vs, fs)
        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        uTopColor = GLES20.glGetUniformLocation(program, "uTopColor")
        uHorizonColor = GLES20.glGetUniformLocation(program, "uHorizonColor")
        uSunColor = GLES20.glGetUniformLocation(program, "uSunColor")
        uSunScreenPos = GLES20.glGetUniformLocation(program, "uSunScreenPos")
        uNightFactor = GLES20.glGetUniformLocation(program, "uNightFactor")
        uTime = GLES20.glGetUniformLocation(program, "uTime")
    }
}

class EffectShader {
    val program: Int
    val aPosition: Int
    val uMVPMatrix: Int
    val uColor: Int

    init {
        val vs = """
            attribute vec3 aPosition;
            uniform mat4 uMVPMatrix;
            void main() {
                gl_Position = uMVPMatrix * vec4(aPosition, 1.0);
            }
        """.trimIndent()

        val fs = """
            precision mediump float;
            uniform vec4 uColor;
            void main() {
                gl_FragColor = uColor;
            }
        """.trimIndent()

        program = ShaderCompiler.createProgram(vs, fs)
        aPosition = GLES20.glGetAttribLocation(program, "aPosition")
        uMVPMatrix = GLES20.glGetUniformLocation(program, "uMVPMatrix")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
    }
}
