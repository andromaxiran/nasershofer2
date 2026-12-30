package com.example.engine

import android.opengl.GLES20

object GameShaders {

    // Interleaved vertex format: pos(3), normal(3), color(3), mat(metallic, roughness, emissive, detailType)
    const val STRIDE_FLOATS = 13
    const val STRIDE_BYTES = STRIDE_FLOATS * 4

    private const val WORLD_VS = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform mat4 uNormalMat;

        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec3 aColor;
        attribute vec4 aMat; // x=metallic, y=roughness, z=emissive, w=detailType

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;
        varying vec4 vMat;

        void main() {
            vec4 wp = uModel * vec4(aPos, 1.0);
            vWorldPos = wp.xyz;
            vNormal = normalize((uNormalMat * vec4(aNormal, 0.0)).xyz);
            vColor = aColor;
            vMat = aMat;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    private const val WORLD_FS = """
        precision mediump float;

        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uSkyColor;
        uniform vec3 uAmbientColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform float uTime;
        uniform vec3 uHeadlightPos;
        uniform vec3 uHeadlightDir;
        uniform float uHeadlightOn;
        uniform vec3 uTintColor;
        uniform float uTintMix;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;
        varying vec4 vMat;

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        void main() {
            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 H = normalize(L + V);

            float metallic = vMat.x;
            float roughness = clamp(vMat.y, 0.08, 1.0);
            float emissive = vMat.z;
            float detailType = vMat.w;

            vec3 albedo = mix(vColor, uTintColor, uTintMix * step(0.5, 1.0 - abs(detailType - 5.0)));

            // Procedural micro-detailing for richness without heavy texture assets
            if (detailType > 0.5 && detailType < 1.5) {
                // Asphalt grain + subtle warm sheen
                float g = hash21(floor(vWorldPos.xz * 3.5));
                albedo *= (0.90 + g * 0.16);
                float tireWear = smoothstep(1.2, 0.1, abs(fract(vWorldPos.x * 0.18) - 0.5));
                albedo *= (1.0 - tireWear * 0.05);
            } else if (detailType > 1.5 && detailType < 2.5) {
                // Stratified Iranian Zagros rock / desert terrain shading
                float bands = sin(vWorldPos.y * 0.9 + sin(vWorldPos.x * 0.09) * 2.0) * 0.5 + 0.5;
                float grain = hash21(floor(vWorldPos.xz * 0.8));
                albedo *= mix(0.84, 1.12, bands * 0.7 + grain * 0.3);
            } else if (detailType > 3.5 && detailType < 4.5) {
                // Glossy cab glass reflecting sky gradient
                float reflY = clamp(reflect(-V, N).y * 0.5 + 0.5, 0.0, 1.0);
                vec3 skyRefl = mix(uFogColor, uSkyColor, reflY);
                float sunGlint = pow(max(dot(reflect(-V, N), L), 0.0), 42.0);
                albedo = mix(albedo, skyRefl, 0.62) + uSunColor * sunGlint * 1.1;
                roughness = 0.09;
                metallic = 0.75;
            }

            // Stylized wrap diffuse (keeps shadow side rich & colorful, never muddy black)
            float ndlRaw = dot(N, L);
            float ndlWrap = clamp((ndlRaw + 0.25) / 1.25, 0.0, 1.0);
            float shadowSoft = smoothstep(0.0, 0.35, ndlRaw + 0.15);
            vec3 sunLight = uSunColor * (ndlWrap * mix(0.65, 1.05, shadowSoft));

            // Hemisphere ambient bounce (warm desert earth below, cool/golden sky above)
            float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
            vec3 groundBounce = uFogColor * 0.35;
            vec3 ambient = mix(groundBounce, uAmbientColor, hemi);

            // PBR-inspired specular lobe
            float specPow = mix(110.0, 10.0, roughness * roughness);
            float ndh = max(dot(N, H), 0.0);
            float spec = pow(ndh, specPow) * mix(0.22, 1.15, metallic + (1.0 - roughness) * 0.5);
            vec3 specColor = mix(uSunColor, albedo * 1.2 + uSunColor * 0.4, metallic);

            // Fresnel sky rim sheen (huge pop for metallic truck paint & chrome!)
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0);
            vec3 rim = mix(uFogColor, uSkyColor, 0.45) * fresnel * mix(0.14, 0.68, metallic + (1.0 - roughness) * 0.4);

            // Subtle grounded ambient occlusion near terrain
            float ao = clamp(0.76 + vWorldPos.y * 0.03, 0.76, 1.0);
            if (detailType > 1.5 && detailType < 2.5) ao = 1.0;

            vec3 lit = albedo * (ambient * 0.72 + sunLight * (1.0 - metallic * 0.35)) * ao
                     + specColor * spec
                     + rim
                     + albedo * emissive * 1.55;

            // Dynamic truck headlight cones shining onto the highway ahead
            if (uHeadlightOn > 0.5 && detailType < 3.0) {
                vec3 toFrag = vWorldPos - uHeadlightPos;
                float dist = length(toFrag);
                if (dist > 0.5 && dist < 46.0) {
                    vec3 fDir = toFrag / dist;
                    float cone = smoothstep(0.68, 0.94, dot(fDir, normalize(uHeadlightDir)));
                    float atten = 1.0 / (1.0 + dist * dist * 0.008);
                    float upFace = max(dot(N, -fDir), 0.15);
                    lit += vec3(1.0, 0.90, 0.68) * cone * atten * upFace * 1.15;
                }
            }

            // Soft horizon atmospheric perspective fog
            float camDist = length(uCamPos - vWorldPos);
            float fogFactor = 1.0 - exp(-pow(camDist * uFogDensity, 1.45));
            fogFactor = clamp(fogFactor, 0.0, 0.94);

            // Subtle golden aerial glow looking toward sun
            float sunLook = pow(max(dot(-V, L), 0.0), 5.0);
            vec3 finalFog = mix(uFogColor, uSunColor, sunLook * 0.45);
            vec3 color = mix(lit, finalFog, fogFactor);

            // Soft filmic tone curve for vibrant commercial look
            color = color / (color + vec3(0.88)) * 1.48;
            color = pow(clamp(color, 0.0, 1.0), vec3(0.95));

            gl_FragColor = vec4(color, 1.0);
        }
    """

    private const val SKY_VS = """
        uniform mat4 uVPNoTrans;
        attribute vec3 aPos;
        varying vec3 vDir;
        void main() {
            vDir = aPos;
            vec4 p = uVPNoTrans * vec4(aPos, 1.0);
            gl_Position = p.xyww;
        }
    """

    private const val SKY_FS = """
        precision mediump float;
        uniform vec3 uSkyTop;
        uniform vec3 uSkyMid;
        uniform vec3 uSkyHorizon;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform float uTime;
        varying vec3 vDir;

        float cloudNoise(vec2 p) {
            return sin(p.x) * cos(p.y * 1.2) + sin(p.x * 2.1 + p.y * 0.8) * 0.45;
        }

        void main() {
            vec3 d = normalize(vDir);
            float h = clamp(d.y, 0.0, 1.0);

            vec3 col = mix(uSkyHorizon, uSkyMid, smoothstep(0.0, 0.28, h));
            col = mix(col, uSkyTop, smoothstep(0.22, 0.85, h));

            // Glowing stylized sun disc & warm halo
            float sunAmt = max(dot(d, normalize(uSunDir)), 0.0);
            col += uSunColor * pow(sunAmt, 10.0) * 0.55;
            col += vec3(1.0, 0.98, 0.90) * smoothstep(0.994, 0.9985, sunAmt) * 1.35;

            // Stylized drifting golden clouds
            if (d.y > 0.05) {
                vec2 uv = d.xz / (d.y + 0.16) * 2.4 + vec2(uTime * 0.014, uTime * 0.005);
                float c = cloudNoise(uv) * 0.5 + cloudNoise(uv * 2.1 + 3.0) * 0.25;
                float mask = smoothstep(0.38, 0.92, c) * smoothstep(0.05, 0.25, d.y) * smoothstep(0.95, 0.4, d.y);
                vec3 cloudCol = mix(uSkyHorizon * 1.15, vec3(1.0, 0.95, 0.88), sunAmt * 0.7 + 0.25);
                col = mix(col, cloudCol, mask * 0.48);
            }

            // Below horizon mirrors warm haze
            if (d.y < 0.0) {
                col = mix(uSkyHorizon, uSkyMid * 0.45, clamp(-d.y * 3.0, 0.0, 1.0));
            }

            gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
        }
    """

    private const val PARTICLE_VS = """
        uniform mat4 uVP;
        attribute vec3 aPos;
        attribute float aSize;
        attribute vec4 aColor;
        varying vec4 vColor;
        void main() {
            vColor = aColor;
            gl_Position = uVP * vec4(aPos, 1.0);
            gl_PointSize = aSize;
        }
    """

    private const val PARTICLE_FS = """
        precision mediump float;
        varying vec4 vColor;
        void main() {
            vec2 c = gl_PointCoord - vec2(0.5);
            float r = dot(c, c);
            if (r > 0.25) discard;
            float soft = smoothstep(0.25, 0.03, r);
            gl_FragColor = vec4(vColor.rgb, vColor.a * soft);
        }
    """

    fun compileWorldProgram(): Int = linkProgram(WORLD_VS, WORLD_FS)
    fun compileSkyProgram(): Int = linkProgram(SKY_VS, SKY_FS)
    fun compileParticleProgram(): Int = linkProgram(PARTICLE_VS, PARTICLE_FS)

    private fun linkProgram(vs: String, fs: String): Int {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vShader)
        GLES20.glAttachShader(program, fShader)
        GLES20.glLinkProgram(program)
        GLES20.glDeleteShader(vShader)
        GLES20.glDeleteShader(fShader)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        return shader
    }
}
