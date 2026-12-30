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
        uniform vec3 uOncomingLightPos;
        uniform vec3 uOncomingLightDir;
        uniform float uOncomingFlash;
        uniform vec3 uTintColor;
        uniform float uTintMix;
        uniform vec3 uTruckShadowPos;
        uniform vec2 uTruckShadowSC;
        uniform vec3 uTrailerShadowPos;
        uniform vec2 uTrailerShadowSC;
        uniform float uQualityLevel;
        uniform float uReflectionsOn;

        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec3 vColor;
        varying vec4 vMat;

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float vehicleShadowFactor(vec3 wp, vec3 center, vec2 sc, float halfW, float halfL) {
            vec2 d = wp.xz - center.xz;
            float dy = abs(wp.y - center.y);
            if (dy > 1.2) return 1.0;
            // Rotate delta into vehicle local frame
            float lx = d.x * sc.y - d.y * sc.x;
            float lz = d.x * sc.x + d.y * sc.y;
            float ox = smoothstep(halfW + 0.55, halfW - 0.15, abs(lx));
            float oz = smoothstep(halfL + 0.70, halfL - 0.15, abs(lz));
            return 1.0 - ox * oz * 0.58;
        }

        void main() {
            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 H = normalize(L + V);

            float metallic = vMat.x;
            float roughness = clamp(vMat.y, 0.07, 1.0);
            float emissive = vMat.z;
            float detailType = vMat.w;

            vec3 albedo = mix(vColor, uTintColor, uTintMix * step(0.5, 1.0 - abs(detailType - 5.0)));

            // Procedural micro-detailing
            if (detailType > 0.5 && detailType < 1.5) {
                // Multi-frequency asphalt grain + realistic wheel track polish
                float g = hash21(floor(vWorldPos.xz * 4.2));
                albedo *= (0.89 + g * 0.17);
                if (uQualityLevel > 0.5) {
                    float micro = hash21(floor(vWorldPos.xz * 14.0));
                    albedo *= (0.96 + micro * 0.08);
                }
                float tireWear = smoothstep(1.15, 0.1, abs(fract(vWorldPos.x * 0.22) - 0.5));
                albedo *= (1.0 - tireWear * 0.07);
                roughness = mix(roughness, 0.36, tireWear * 0.35);
            } else if (detailType > 1.5 && detailType < 2.5) {
                // Stratified Iranian Zagros rock / desert terrain shading with micro-relief normals
                float bands = sin(vWorldPos.y * 0.95 + sin(vWorldPos.x * 0.085) * 2.2) * 0.5 + 0.5;
                float grain = hash21(floor(vWorldPos.xz * 0.85));
                albedo *= mix(0.82, 1.16, bands * 0.68 + grain * 0.32);
                N = normalize(N + vec3(sin(vWorldPos.z * 0.42), 0.0, cos(vWorldPos.x * 0.42)) * 0.09);
            } else if (detailType > 3.5 && detailType < 4.5) {
                // Glossy cab glass reflecting sky gradient + crisp sun glint
                float reflY = clamp(reflect(-V, N).y * 0.5 + 0.5, 0.0, 1.0);
                vec3 skyRefl = mix(uFogColor, uSkyColor, reflY);
                float sunGlint = pow(max(dot(reflect(-V, N), L), 0.0), 48.0);
                albedo = mix(albedo, skyRefl, 0.68) + uSunColor * sunGlint * 1.25;
                roughness = 0.07;
                metallic = 0.78;
            } else if (detailType > 5.5 && detailType < 6.5) {
                // Character skin: warm pore softness & gentle velvet sheen
                float cheekNoise = hash21(floor(vWorldPos.xz * 32.0 + vWorldPos.y * 24.0));
                albedo *= (0.98 + cheekNoise * 0.04);
                roughness = 0.48;
                metallic = 0.02;
            } else if (detailType > 6.5) {
                // Character clothing: woven textile micro-texture
                float weave = sin(vWorldPos.x * 95.0 + vWorldPos.y * 95.0) * sin(vWorldPos.z * 95.0 - vWorldPos.y * 95.0);
                albedo *= (0.94 + weave * 0.06);
                roughness = 0.86;
                metallic = 0.03;
            }

            // Stylized wrap diffuse (keeps shadow side rich & colorful, never muddy black)
            float ndlRaw = dot(N, L);
            float ndlWrap = clamp((ndlRaw + 0.26) / 1.26, 0.0, 1.0);
            float shadowSoft = smoothstep(0.0, 0.34, ndlRaw + 0.15);
            vec3 sunLight = uSunColor * (ndlWrap * mix(0.64, 1.08, shadowSoft));
            if (detailType > 5.5 && detailType < 6.5) {
                // Warm reddish-peach subsurface scattering across skin light/shadow terminator
                float sssBand = smoothstep(-0.50, 0.18, ndlRaw) * (1.0 - smoothstep(0.05, 0.65, ndlRaw));
                sunLight += vec3(1.0, 0.45, 0.30) * sssBand * 0.38;
            }

            // Ground contact shadow under player tractor & semi-trailer (medium/high/ultra)
            float contactShadow = 1.0;
            if (uQualityLevel > 0.5 && detailType > 0.5 && detailType < 2.6) {
                float s1 = vehicleShadowFactor(vWorldPos, uTruckShadowPos, uTruckShadowSC, 1.48, 3.25);
                float s2 = vehicleShadowFactor(vWorldPos, uTrailerShadowPos, uTrailerShadowSC, 1.48, 4.75);
                contactShadow = min(s1, s2);
            }

            // Hemisphere ambient bounce (warm desert earth below, cool/golden sky above)
            float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
            vec3 groundBounce = uFogColor * 0.36;
            vec3 ambient = mix(groundBounce, uAmbientColor, hemi);

            // PBR-inspired specular lobe + clear-coat sheen on vehicles
            float specPow = mix(128.0, 10.0, roughness * roughness);
            float ndh = max(dot(N, H), 0.0);
            float spec = pow(ndh, specPow) * mix(0.24, 1.22, metallic + (1.0 - roughness) * 0.52);
            if (uQualityLevel > 1.5 && uReflectionsOn > 0.5 && detailType > 4.5) {
                // Sharp automotive clear-coat highlight
                spec += pow(ndh, 160.0) * 0.85;
            }
            vec3 specColor = mix(uSunColor, albedo * 1.18 + uSunColor * 0.45, metallic);

            // Fresnel sky rim & environment reflection on metallic paint & chrome
            float fresnel = pow(1.0 - max(dot(N, V), 0.0), 3.0);
            vec3 reflDir = reflect(-V, N);
            vec3 envCol = mix(uFogColor, uSkyColor, clamp(reflDir.y * 0.5 + 0.5, 0.0, 1.0));
            float reflStrength = (uReflectionsOn > 0.5) ? mix(0.16, 0.72, metallic + (1.0 - roughness) * 0.45) : 0.14;
            vec3 rim = envCol * fresnel * reflStrength;

            // Subtle grounded ambient occlusion near terrain
            float ao = clamp(0.78 + vWorldPos.y * 0.028, 0.78, 1.0);
            if (detailType > 1.5 && detailType < 2.5) ao = 1.0;

            vec3 lit = albedo * (ambient * 0.74 + sunLight * contactShadow * (1.0 - metallic * 0.32)) * ao * mix(0.72, 1.0, contactShadow)
                     + specColor * spec * contactShadow
                     + rim
                     + albedo * emissive * 1.60;

            // Dual truck headlight cones shining onto the highway ahead
            if (uHeadlightOn > 0.5 && detailType < 3.0) {
                vec3 hDir = normalize(uHeadlightDir);
                vec3 hRight = normalize(cross(hDir, vec3(0.0, 1.0, 0.0)));
                for (int b = -1; b <= 1; b += 2) {
                    vec3 lampPos = uHeadlightPos + hRight * (float(b) * 0.86);
                    vec3 toFrag = vWorldPos - lampPos;
                    float dist = length(toFrag);
                    if (dist > 0.4 && dist < 52.0) {
                        vec3 fDir = toFrag / dist;
                        float cone = smoothstep(0.72, 0.95, dot(fDir, hDir));
                        float atten = 1.0 / (1.0 + dist * dist * 0.0065);
                        float upFace = max(dot(N, -fDir), 0.15);
                        lit += vec3(1.0, 0.92, 0.72) * cone * atten * upFace * 0.88;
                    }
                }
            }

            // Oncoming NPC car flashing high-beam headlights illuminating road & truck
            if (uOncomingFlash > 0.01 && detailType < 3.0) {
                vec3 oDir = normalize(uOncomingLightDir);
                vec3 oRight = normalize(cross(oDir, vec3(0.0, 1.0, 0.0)));
                for (int ob = -1; ob <= 1; ob += 2) {
                    vec3 oLamp = uOncomingLightPos + oRight * (float(ob) * 0.62);
                    vec3 toFragO = vWorldPos - oLamp;
                    float oDist = length(toFragO);
                    if (oDist > 0.3 && oDist < 58.0) {
                        vec3 ofDir = toFragO / oDist;
                        float oCone = smoothstep(0.76, 0.96, dot(ofDir, oDir));
                        float oAtten = 1.0 / (1.0 + oDist * oDist * 0.0042);
                        float oFace = max(dot(N, -ofDir), 0.22);
                        lit += vec3(0.95, 0.97, 1.0) * oCone * oAtten * oFace * uOncomingFlash;
                    }
                }
            }

            // Soft horizon atmospheric perspective fog
            float camDist = length(uCamPos - vWorldPos);
            float fogFactor = 1.0 - exp(-pow(camDist * uFogDensity, 1.45));
            fogFactor = clamp(fogFactor, 0.0, 0.94);

            // Subtle golden aerial glow looking toward sun
            float sunLook = pow(max(dot(-V, L), 0.0), 5.0);
            vec3 finalFog = mix(uFogColor, uSunColor, sunLook * 0.52);
            vec3 color = mix(lit, finalFog, fogFactor);

            // ACES-inspired filmic tone mapping for richer shadows and crisp automotive highlights
            color *= 1.18;
            color = (color * (2.51 * color + 0.03)) / (color * (2.43 * color + 0.59) + 0.14);
            color = pow(clamp(color, 0.0, 1.0), vec3(0.92));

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
        uniform float uQualityLevel;
        varying vec3 vDir;

        float cloudNoise(vec2 p) {
            return sin(p.x) * cos(p.y * 1.2) + sin(p.x * 2.1 + p.y * 0.8) * 0.45;
        }

        float starHash(vec2 p) {
            p = fract(p * vec2(234.34, 435.345));
            p += dot(p, p + 34.23);
            return fract(p.x * p.y);
        }

        void main() {
            vec3 d = normalize(vDir);
            float h = clamp(d.y, 0.0, 1.0);

            vec3 col = mix(uSkyHorizon, uSkyMid, smoothstep(0.0, 0.28, h));
            col = mix(col, uSkyTop, smoothstep(0.22, 0.85, h));

            // Glowing stylized sun disc, warm Mie scattering & subtle god-ray glow
            float sunAmt = max(dot(d, normalize(uSunDir)), 0.0);
            col += uSunColor * pow(sunAmt, 6.0) * 0.68;
            col += vec3(1.0, 0.98, 0.90) * smoothstep(0.993, 0.9985, sunAmt) * 1.55;

            // High twilight stars near zenith on medium+ quality
            if (uQualityLevel > 0.5 && d.y > 0.35 && uSkyTop.r < 0.25) {
                vec2 sUv = floor(d.xz / (d.y + 0.2) * 58.0);
                float st = starHash(sUv);
                if (st > 0.985) {
                    float twinkle = 0.55 + 0.45 * sin(uTime * 3.0 + st * 90.0);
                    col += vec3(0.9, 0.92, 1.0) * smoothstep(0.35, 0.78, d.y) * twinkle * 0.55;
                }
            }

            // Stylized multi-layered drifting golden clouds with sunlit rim
            if (d.y > 0.04) {
                vec2 uv = d.xz / (d.y + 0.16) * 2.4 + vec2(uTime * 0.014, uTime * 0.005);
                float c = cloudNoise(uv) * 0.5 + cloudNoise(uv * 2.1 + 3.0) * 0.25;
                if (uQualityLevel > 1.5) {
                    c += cloudNoise(uv * 4.3 + 7.2) * 0.12;
                }
                float mask = smoothstep(0.32, 0.88, c) * smoothstep(0.04, 0.24, d.y) * smoothstep(0.95, 0.38, d.y);
                vec3 cloudCol = mix(uSkyHorizon * 1.18, vec3(1.0, 0.96, 0.90) + uSunColor * 0.18, sunAmt * 0.76 + 0.24);
                col = mix(col, cloudCol, mask * 0.56);
            }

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

    private const val TEXTURED_VS = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        attribute vec3 aPos;
        attribute vec2 aUv;
        varying vec2 vUv;
        varying vec3 vWorldPos;
        void main() {
            vUv = aUv;
            vec4 wp = uModel * vec4(aPos, 1.0);
            vWorldPos = wp.xyz;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    private const val TEXTURED_FS = """
        precision mediump float;
        uniform sampler2D uTex;
        uniform vec3 uCamPos;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        varying vec2 vUv;
        varying vec3 vWorldPos;
        void main() {
            vec4 tex = texture2D(uTex, vUv);
            float camDist = length(uCamPos - vWorldPos);
            float fogFactor = 1.0 - exp(-pow(camDist * uFogDensity, 1.45));
            fogFactor = clamp(fogFactor, 0.0, 0.94);
            vec3 color = mix(tex.rgb, uFogColor, fogFactor);
            gl_FragColor = vec4(color, tex.a);
        }
    """

    fun compileWorldProgram(): Int = linkProgram(WORLD_VS, WORLD_FS)
    fun compileSkyProgram(): Int = linkProgram(SKY_VS, SKY_FS)
    fun compileParticleProgram(): Int = linkProgram(PARTICLE_VS, PARTICLE_FS)
    fun compileTexturedProgram(): Int = linkProgram(TEXTURED_VS, TEXTURED_FS)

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
