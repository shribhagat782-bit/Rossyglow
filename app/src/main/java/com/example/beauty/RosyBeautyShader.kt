package com.example.beauty

import android.opengl.GLES20
import android.util.Log

/**
 * Shared OpenGL ES 2.0 GLSL shaders for real-time edge-preserving skin smoothing,
 * porcelain fairness lift, and luminous sakura-pink rosy glow.
 */
object RosyBeautyShader {
    private const val TAG = "RosyBeautyShader"

    const val VERTEX_SHADER = """
        attribute vec4 aPosition;
        attribute vec4 aTextureCoord;
        uniform mat4 uTexMatrix;
        varying vec2 vTexCoord;
        void main() {
            gl_Position = aPosition;
            vTexCoord = (uTexMatrix * aTextureCoord).xy;
        }
    """

    private const val BEAUTY_CORE_GLSL = """
        uniform vec2 uTexelSize;
        uniform float uSmooth;
        uniform float uFairness;
        uniform float uRosyPink;
        uniform float uSoftGlow;
        uniform float uCompareRaw;

        vec4 sampleSafe(vec2 uv) {
            return texture2D(uTexture, clamp(uv, vec2(0.001), vec2(0.999)));
        }

        vec3 applyRosyBeauty(vec2 uv) {
            vec3 center = sampleSafe(uv).rgb;
            if (uCompareRaw > 0.5) {
                return center;
            }

            // 1. Edge-preserving multi-ring bilateral smoothing for silky, poreless skin
            float sigma = mix(0.035, 0.23, uSmooth);
            float invTwoSigmaSq = 1.0 / (2.0 * sigma * sigma);

            vec3 sum = center;
            float totalWeight = 1.0;

            vec2 r1 = uTexelSize * 1.8;
            vec2 r2 = uTexelSize * 3.8;
            vec2 r3 = uTexelSize * 6.0;

            // Inner ring (4 cardinal)
            vec3 s0 = sampleSafe(uv + vec2( r1.x,  0.0)).rgb;
            vec3 s1 = sampleSafe(uv + vec2(-r1.x,  0.0)).rgb;
            vec3 s2 = sampleSafe(uv + vec2( 0.0,  r1.y)).rgb;
            vec3 s3 = sampleSafe(uv + vec2( 0.0, -r1.y)).rgb;

            // Mid ring (4 diagonal)
            vec3 s4 = sampleSafe(uv + vec2( r2.x,  r2.y)).rgb;
            vec3 s5 = sampleSafe(uv + vec2(-r2.x,  r2.y)).rgb;
            vec3 s6 = sampleSafe(uv + vec2( r2.x, -r2.y)).rgb;
            vec3 s7 = sampleSafe(uv + vec2(-r2.x, -r2.y)).rgb;

            // Outer ring (4 cardinal) for creamy velvet skin finish
            vec3 s8  = sampleSafe(uv + vec2( r3.x,  0.0)).rgb;
            vec3 s9  = sampleSafe(uv + vec2(-r3.x,  0.0)).rgb;
            vec3 s10 = sampleSafe(uv + vec2( 0.0,  r3.y)).rgb;
            vec3 s11 = sampleSafe(uv + vec2( 0.0, -r3.y)).rgb;

            float d0 = dot(s0 - center, s0 - center);
            float d1 = dot(s1 - center, s1 - center);
            float d2 = dot(s2 - center, s2 - center);
            float d3 = dot(s3 - center, s3 - center);
            float d4 = dot(s4 - center, s4 - center);
            float d5 = dot(s5 - center, s5 - center);
            float d6 = dot(s6 - center, s6 - center);
            float d7 = dot(s7 - center, s7 - center);
            float d8 = dot(s8 - center, s8 - center);
            float d9 = dot(s9 - center, s9 - center);
            float d10 = dot(s10 - center, s10 - center);
            float d11 = dot(s11 - center, s11 - center);

            float w0 = exp(-d0 * invTwoSigmaSq) * 0.95;
            float w1 = exp(-d1 * invTwoSigmaSq) * 0.95;
            float w2 = exp(-d2 * invTwoSigmaSq) * 0.95;
            float w3 = exp(-d3 * invTwoSigmaSq) * 0.95;
            float w4 = exp(-d4 * invTwoSigmaSq) * 0.75;
            float w5 = exp(-d5 * invTwoSigmaSq) * 0.75;
            float w6 = exp(-d6 * invTwoSigmaSq) * 0.75;
            float w7 = exp(-d7 * invTwoSigmaSq) * 0.75;
            float w8 = exp(-d8 * invTwoSigmaSq) * 0.50;
            float w9 = exp(-d9 * invTwoSigmaSq) * 0.50;
            float w10 = exp(-d10 * invTwoSigmaSq) * 0.50;
            float w11 = exp(-d11 * invTwoSigmaSq) * 0.50;

            sum += s0 * w0 + s1 * w1 + s2 * w2 + s3 * w3;
            sum += s4 * w4 + s5 * w5 + s6 * w6 + s7 * w7;
            sum += s8 * w8 + s9 * w9 + s10 * w10 + s11 * w11;
            totalWeight += w0 + w1 + w2 + w3 + w4 + w5 + w6 + w7 + w8 + w9 + w10 + w11;

            vec3 smoothed = sum / totalWeight;

            // Soft skin likelihood mask so eyes/lashes/brows stay crisp while skin turns silky
            float maxC = max(center.r, max(center.g, center.b));
            float minC = min(center.r, min(center.g, center.b));
            float skinMask = smoothstep(-0.02, 0.08, center.r - center.b)
                           * smoothstep(-0.03, 0.05, center.r - center.g)
                           * smoothstep(0.05, 0.24, center.r)
                           * (1.0 - smoothstep(0.55, 0.88, maxC - minC));
            float smoothBlend = clamp(uSmooth * mix(0.55, 1.0, skinMask), 0.0, 1.0);
            vec3 baseColor = mix(center, smoothed, smoothBlend);

            // 2. Porcelain Fairness / Brightening Lift (preserves dark eye/brow contrast)
            float lum = dot(baseColor, vec3(0.299, 0.587, 0.114));
            float shadowProtect = smoothstep(0.04, 0.26, lum);
            float fairStrength = uFairness * mix(0.45, 1.0, shadowProtect);

            vec3 gammaBright = pow(max(baseColor, vec3(0.0005)), vec3(1.0 - fairStrength * 0.36));
            vec3 screenLift = 1.0 - (1.0 - baseColor) * (1.0 - vec3(fairStrength * 0.30));
            vec3 fairColor = mix(baseColor, mix(gammaBright, screenLift, 0.45), 0.90);

            // 3. Signature Rosy-Pink Fair Glow ("Ekdam Pink Wala Gora")
            float fairLum = dot(fairColor, vec3(0.299, 0.587, 0.114));
            float midtoneMask = smoothstep(0.08, 0.40, fairLum) * (1.0 - smoothstep(0.90, 1.0, min(fairColor.r, min(fairColor.g, fairColor.b))));
            vec3 sakuraShift = vec3(
                fairColor.r * (1.0 + 0.08 * uRosyPink) + 0.075 * uRosyPink,
                fairColor.g * (1.0 - 0.035 * uRosyPink) + 0.015 * uRosyPink,
                fairColor.b * (1.0 + 0.02 * uRosyPink) + 0.048 * uRosyPink
            );
            // Soft sakura-rose screen blush for luminous rosy porcelain complexion
            vec3 blushTint = vec3(1.0, 0.80, 0.88);
            vec3 softBlush = 1.0 - (1.0 - fairColor) * (1.0 - blushTint * (0.22 * uRosyPink));
            vec3 rosyTarget = mix(sakuraShift, softBlush, 0.42);
            vec3 rosyColor = mix(fairColor, clamp(rosyTarget, 0.0, 1.0), uRosyPink * (0.48 + 0.52 * midtoneMask));

            // 4. Dreamy Pearl Radiance / Soft Glow Bloom
            vec3 highlightBloom = max(smoothed - vec3(0.42), vec3(0.0)) * 1.35;
            vec3 finalRgb = rosyColor + highlightBloom * (uSoftGlow * vec3(0.36, 0.24, 0.31));

            return clamp(finalRgb, 0.0, 1.0);
        }
    """

    const val FRAGMENT_SHADER_OES = """
        #extension GL_OES_EGL_image_external : require
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif
        uniform samplerExternalOES uTexture;
        varying vec2 vTexCoord;
        $BEAUTY_CORE_GLSL
        void main() {
            gl_FragColor = vec4(applyRosyBeauty(vTexCoord), 1.0);
        }
    """

    const val FRAGMENT_SHADER_2D = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif
        uniform sampler2D uTexture;
        varying vec2 vTexCoord;
        $BEAUTY_CORE_GLSL
        void main() {
            gl_FragColor = vec4(applyRosyBeauty(vTexCoord), 1.0);
        }
    """

    fun createProgram(vertexSource: String, fragmentSource: String): Int {
        val vertexShader = compileShader(GLES20.GL_VERTEX_SHADER, vertexSource)
        if (vertexShader == 0) return 0
        val fragmentShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        if (fragmentShader == 0) {
            GLES20.glDeleteShader(vertexShader)
            return 0
        }
        val program = GLES20.glCreateProgram()
        if (program == 0) return 0
        GLES20.glAttachShader(program, vertexShader)
        GLES20.glAttachShader(program, fragmentShader)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        GLES20.glDeleteShader(vertexShader)
        GLES20.glDeleteShader(fragmentShader)
        if (linkStatus[0] != GLES20.GL_TRUE) {
            Log.e(TAG, "Program link failed: ${GLES20.glGetProgramInfoLog(program)}")
            GLES20.glDeleteProgram(program)
            return 0
        }
        return program
    }

    private fun compileShader(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) return 0
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e(TAG, "Shader compile failed: ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }
}
