package com.example.engine

import android.opengl.GLES20

object GameShaders {

    // Interleaved vertex format: pos(3), normal(3), color(3), mat(metallic, roughness, emissive, detailType)
    const val STRIDE_FLOATS = 13
    const val STRIDE_BYTES = STRIDE_FLOATS * 4

    // detailType map:
    //  0 = standard metal/plastic/painted body
    //  1 = asphalt road (fast flat 2D grain, cracks & tire wear — zero POM / zero heavy reflections)
    //  2 = terrain & mountains (fast elevation/slope blending + rock strata)
    //  3 = always-emissive glow (beacons, brake/tail lights, amber signals, garage neon)
    //  4 = glossy cab glass (lightweight sky reflection)
    //  5 = player truck metallic flake & clear-coat paint (uTintColor / uAccentColor)
    //  6 = character skin (soft subsurface tint)
    //  7 = character clothing (woven textile)
    //  8 = garage showroom turntable floor (optional planar reflection)
    //  9 = procedural grass, bushes, wildflowers & foliage (GPU wind sway)
    // 10 = stone / brick / tunnel masonry wall (fast flat 2D brick & mortar courses)
    // 11 = night-only headlights & highway streetlamps (controlled by uLightsActive)

    private const val WORLD_VS = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform mat4 uNormalMat;
        uniform float uTime;

        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec3 aColor;
        attribute vec4 aMat; // x=metallic, y=roughness, z=emissive, w=detailType

        varying vec3 vWorldPos;
        varying vec3 vLocalPos;
        varying vec3 vNormal;
        varying vec3 vColor;
        varying vec4 vMat;

        void main() {
            vec3 pos = aPos;
            vec4 wpBase = uModel * vec4(pos, 1.0);

            // Lightweight GPU wind sway on grass blades, bushes & foliage (detailType == 9)
            if (aMat.w > 8.5 && aMat.w < 9.5) {
                float gust = sin(uTime * 2.0 + wpBase.x * 0.30 + wpBase.z * 0.22);
                float bend = clamp(aNormal.y * 0.65 + 0.35, 0.15, 1.0);
                pos.x += gust * 0.055 * bend;
                pos.z += gust * 0.025 * bend;
            }

            vec4 wp = uModel * vec4(pos, 1.0);
            vWorldPos = wp.xyz;
            vLocalPos = pos;
            vNormal = normalize((uNormalMat * vec4(aNormal, 0.0)).xyz);
            vColor = aColor;
            vMat = aMat;
            gl_Position = uMVP * vec4(pos, 1.0);
        }
    """

    private const val WORLD_FS = """
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        precision highp float;
        #else
        precision mediump float;
        #endif

        uniform vec3 uCamPos;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uSkyColor;
        uniform vec3 uAmbientColor;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform float uFogBaseY;
        uniform float uHeightFogDensity;
        uniform float uDustAmount;
        uniform float uTime;
        uniform float uNightFactor;
        uniform float uLightsActive;
        uniform vec3 uHeadlightPos;
        uniform vec3 uHeadlightDir;
        uniform float uHeadlightOn;
        uniform vec3 uOncomingLightPos;
        uniform vec3 uOncomingLightDir;
        uniform float uOncomingFlash;
        uniform vec3 uTintColor;
        uniform vec3 uAccentColor;
        uniform float uTintMix;
        uniform float uPaintMetallic;
        uniform float uPaintRoughness;
        uniform float uFlakeStrength;
        uniform vec3 uTruckShadowPos;
        uniform vec2 uTruckShadowSC;
        uniform vec3 uTrailerShadowPos;
        uniform vec2 uTrailerShadowSC;
        uniform float uQualityLevel;
        uniform float uReflectionsOn;
        uniform sampler2D uReflTex;
        uniform vec2 uScreenSize;
        uniform float uReflReady;
        uniform float uClipBelowY;
        uniform float uIsGarage;
        uniform float uWetness;
        uniform float uRoadBaseY;
        uniform float uBiomeId;

        varying vec3 vWorldPos;
        varying vec3 vLocalPos;
        varying vec3 vNormal;
        varying vec3 vColor;
        varying vec4 vMat;

        float hash21(vec2 p) {
            p = mod(p, 256.0);
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float valueNoise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + vec2(1.0, 0.0));
            float c = hash21(i + vec2(0.0, 1.0));
            float d = hash21(i + vec2(1.0, 1.0));
            return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
        }

        float vehicleShadowFactor(vec3 wp, vec3 center, vec2 sc, float halfW, float halfL) {
            vec2 d = wp.xz - center.xz;
            float dy = abs(wp.y - center.y);
            if (dy > 1.2) return 1.0;
            float lx = d.x * sc.y - d.y * sc.x;
            float lz = d.x * sc.x + d.y * sc.y;
            float ox = smoothstep(halfW + 0.55, halfW - 0.15, abs(lx));
            float oz = smoothstep(halfL + 0.70, halfL - 0.15, abs(lz));
            return 1.0 - ox * oz * 0.56;
        }

        vec3 sampleFastEnv(vec3 reflDir, vec3 wp, vec3 sunDir) {
            vec3 d = normalize(reflDir);
            float h = clamp(d.y, -1.0, 1.0);
            vec3 skyEnv = mix(uFogColor, uSkyColor, smoothstep(0.0, 0.72, max(h, 0.0)));
            float sunAmt = max(dot(d, sunDir), 0.0001);
            float sunVis = 1.0 - uNightFactor * 0.92;
            skyEnv += uSunColor * pow(sunAmt, 12.0) * 0.75 * sunVis;

            vec3 groundEnv = mix(uFogColor * 0.35, vec3(0.10, 0.10, 0.13), 0.72);
            vec3 env = mix(groundEnv, skyEnv, smoothstep(-0.08, 0.10, h));

            // Tunnel warm sodium ceiling reflection tint
            if (uIsGarage < 0.5 && wp.z > 453.0 && wp.z < 512.0) {
                float lampStrip = clamp(d.y * 0.8 + 0.2, 0.0, 1.0) * (0.55 + 0.45 * sin(wp.z * 0.65));
                env = mix(vec3(0.14, 0.11, 0.10), vec3(1.0, 0.80, 0.45), lampStrip);
            }

            // Garage studio lights
            if (uIsGarage > 0.5) {
                vec3 studioEnv = mix(vec3(0.10, 0.09, 0.15), vec3(0.30, 0.32, 0.46), smoothstep(-0.2, 0.8, h));
                float spotA = pow(max(dot(d, normalize(vec3(10.0, 8.0, 6.0) - wp)), 0.0001), 22.0);
                float spotB = pow(max(dot(d, normalize(vec3(-10.0, 8.0, 6.0) - wp)), 0.0001), 22.0);
                studioEnv += vec3(1.0, 0.92, 0.76) * (spotA + spotB) * 1.25;
                env = studioEnv;
            }
            return env;
        }

        void main() {
            if (vWorldPos.y < uClipBelowY) discard;
            float detailType = vMat.w;
            if (uClipBelowY > -500.0 && (detailType > 7.5 && detailType < 8.5)) {
                discard;
            }

            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 H = normalize(L + V);
            float camDist = length(uCamPos - vWorldPos);

            float metallic = vMat.x;
            float roughness = clamp(vMat.y, 0.08, 1.0);
            float emissive = vMat.z;

            float isCabPaint = step(0.5, 1.0 - abs(detailType - 5.0));
            vec3 albedo = mix(vColor, uTintColor, uTintMix * isCabPaint);

            float tireWear = 0.0;

            // === FAST 2D PROCEDURAL SURFACE DETAIL (ZERO POM RAY-MARCHING) ===
            if (detailType > 0.5 && detailType < 1.5) {
                // Flat 2D asphalt texture: subtle grain + longitudinal tire wear + 2D hairline cracks & tar seams
                float grain = hash21(floor(vWorldPos.xz * 2.4));
                albedo *= (0.91 + grain * 0.13);

                // Flat 2D cracks & tar repair lines fading cleanly with distance (zero normal bump lag!)
                float crackFade = smoothstep(70.0, 12.0, camDist);
                if (crackFade > 0.02) {
                    float warp = sin(vWorldPos.z * 0.34 + vWorldPos.x * 0.21) * 0.24
                               + sin(vWorldPos.x * 0.85 - vWorldPos.z * 0.14) * 0.08;
                    float seamA = abs(sin((vWorldPos.x * 0.36 + warp) * 3.14159));
                    float seamB = abs(sin((vWorldPos.z * 0.16 - warp * 0.7) * 3.14159));
                    float patchMask = smoothstep(0.20, 0.75, sin(vWorldPos.z * 0.075 + vWorldPos.x * 0.11));
                    float crack = max(
                        1.0 - smoothstep(0.012, 0.042, seamA),
                        1.0 - smoothstep(0.010, 0.032, seamB)
                    ) * patchMask;
                    albedo *= (1.0 - crack * 0.28 * crackFade);

                    // Subtle pale aggregate speckle patch
                    float wearPatch = smoothstep(0.55, 0.90, sin(vWorldPos.z * 0.23 - vWorldPos.x * 0.31));
                    albedo *= (1.0 + wearPatch * 0.04 * crackFade);
                }

                tireWear = smoothstep(1.30, 0.20, abs(fract(vWorldPos.x * 0.18) - 0.5));
                albedo *= (1.0 - tireWear * 0.08);
                roughness = mix(0.84, 0.52, uWetness * 0.65);
                metallic = 0.04 + uWetness * 0.12;
            } else if (detailType > 1.5 && detailType < 2.5) {
                // Lightweight elevation & slope terrain blending (single noise lookup, zero fbm/POM)
                float relElev = vWorldPos.y - uRoadBaseY;
                float slope = clamp(N.y, 0.0, 1.0);
                float n = valueNoise(vWorldPos.xz * 0.042);

                vec3 sandSoil = mix(vec3(0.68, 0.54, 0.36), vec3(0.56, 0.45, 0.31), n);
                vec3 meadowGrass = mix(vec3(0.26, 0.50, 0.24), vec3(0.38, 0.60, 0.28), n);
                vec3 drySteppe = mix(vec3(0.60, 0.53, 0.32), vec3(0.48, 0.44, 0.27), n);
                vec3 rockCliff = mix(vec3(0.44, 0.34, 0.27), vec3(0.58, 0.44, 0.35), n);
                vec3 snowCap = vec3(0.93, 0.95, 0.98);

                float lushness = 0.45;
                if (uBiomeId > 3.5) {
                    lushness = 0.95;
                    rockCliff = mix(vec3(0.32, 0.37, 0.34), vec3(0.45, 0.48, 0.44), n);
                } else if (uBiomeId > 2.5) {
                    lushness = 0.72;
                } else if (uBiomeId > 0.5 && uBiomeId < 1.5) {
                    lushness = 0.12;
                    rockCliff = mix(vec3(0.62, 0.44, 0.30), vec3(0.74, 0.56, 0.38), n);
                }

                float grassMask = smoothstep(-2.5, 4.5, relElev + (n - 0.5) * 5.0) * lushness;
                vec3 lowCol = mix(sandSoil, mix(drySteppe, meadowGrass, lushness), clamp(grassMask + 0.18 * lushness, 0.0, 1.0));
                lowCol = mix(vColor, lowCol, 0.58);

                float rockMask = smoothstep(0.84, 0.52, slope) + smoothstep(14.0, 32.0, relElev + (n - 0.5) * 8.0) * 0.75;
                vec3 blended = mix(lowCol, rockCliff, clamp(rockMask, 0.0, 1.0));

                float strata = sin(vWorldPos.y * 0.75 + n * 4.5) * 0.5 + 0.5;
                blended *= mix(0.88, 1.10, strata * clamp(rockMask, 0.15, 1.0));

                float snowLine = (uBiomeId > 0.5 && uBiomeId < 1.5) ? 58.0 : 34.0;
                float snowMask = smoothstep(snowLine - 6.0, snowLine + 9.0, relElev + (n - 0.5) * 8.0) * smoothstep(0.46, 0.78, slope);
                blended = mix(blended, snowCap, clamp(snowMask, 0.0, 0.92));

                albedo = blended;
                roughness = mix(0.94, 0.48, snowMask);
                metallic = 0.02;
            } else if (detailType > 3.5 && detailType < 4.5) {
                // Glossy cab glass reflecting blue sky
                vec3 glassRefl = sampleFastEnv(reflect(-V, N), vWorldPos, L);
                float sunGlint = pow(max(dot(reflect(-V, N), L), 0.0001), 38.0) * (1.0 - uNightFactor * 0.85);
                albedo = mix(albedo, glassRefl, 0.68) + uSunColor * sunGlint * 1.15;
                roughness = 0.08;
                metallic = 0.78;
            } else if (detailType > 4.5 && detailType < 5.5) {
                // Clean metallic clear-coat paint on Khavar cab (lightweight pearlescent flop)
                metallic = max(metallic, uPaintMetallic);
                roughness = clamp(min(roughness, uPaintRoughness), 0.10, 0.42);
                float viewFlop = pow(max(1.0 - max(dot(N, V), 0.0), 0.0001), 2.2);
                albedo = mix(uTintColor, mix(uTintColor, uAccentColor, 0.34), viewFlop * 0.42);
            } else if (detailType > 5.5 && detailType < 6.5) {
                roughness = 0.52;
                metallic = 0.02;
            } else if (detailType > 6.5 && detailType < 7.5) {
                roughness = 0.86;
                metallic = 0.02;
            } else if (detailType > 7.5 && detailType < 8.5) {
                float radialDist = length(vWorldPos.xz - vec2(0.0, -2.2));
                float brushed = sin(radialDist * 14.0) * 0.5 + 0.5;
                albedo *= (0.94 + brushed * 0.08);
                roughness = clamp(roughness, 0.12, 0.26);
                metallic = max(metallic, 0.68);
            } else if (detailType > 8.5 && detailType < 9.5) {
                // Fast trigonometric leaf variation on grass & foliage
                float leafVar = sin(vWorldPos.x * 1.3 + vWorldPos.z * 1.1) * 0.5 + 0.5;
                albedo *= mix(0.84, 1.18, leafVar);
                roughness = 0.80;
                metallic = 0.02;
            } else if (detailType > 9.5 && detailType < 10.5) {
                // Fast flat 2D brick & mortar pattern (zero POM!)
                vec2 bUv = vec2(vWorldPos.z * 0.65 + vWorldPos.x * 0.65, vWorldPos.y * 1.45);
                float row = floor(bUv.y);
                bUv.x += mod(row, 2.0) * 0.5;
                vec2 f = fract(bUv);
                float gx = smoothstep(0.04, 0.10, f.x) * smoothstep(0.04, 0.10, 1.0 - f.x);
                float gy = smoothstep(0.06, 0.14, f.y) * smoothstep(0.06, 0.14, 1.0 - f.y);
                float brick = gx * gy;
                albedo *= mix(0.68, 1.08, brick);
                roughness = 0.88;
                metallic = 0.04;
            } else if (detailType > 10.5) {
                // Night-only headlights & streetlamps!
                bool inTunnelFrag = (uIsGarage < 0.5 && vWorldPos.z > 453.0 && vWorldPos.z < 512.0);
                float activeLamp = inTunnelFrag ? 1.0 : uLightsActive;
                if (activeLamp < 0.5) {
                    albedo = vec3(0.72, 0.76, 0.82);
                    metallic = 0.78;
                    roughness = 0.14;
                    emissive = 0.0;
                } else {
                    emissive = max(emissive, 1.85);
                }
            }

            // Crisp stylized daylight wrap diffuse
            float ndlRaw = dot(N, L);
            float ndlWrap = clamp((ndlRaw + 0.30) / 1.30, 0.0, 1.0);
            vec3 sunLight = uSunColor * (ndlWrap * 0.98);

            // Ground contact shadow under player tractor & semi-trailer (cheap analytic box)
            float contactShadow = 1.0;
            if (detailType > 0.5 && detailType < 2.6) {
                float s1 = vehicleShadowFactor(vWorldPos, uTruckShadowPos, uTruckShadowSC, 1.48, 3.25);
                float s2 = vehicleShadowFactor(vWorldPos, uTrailerShadowPos, uTrailerShadowSC, 1.48, 4.75);
                contactShadow = min(s1, s2);
            }

            // Hemisphere ambient bounce
            float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
            vec3 ambient = mix(uFogColor * 0.42, uAmbientColor, hemi);

            // Specular highlight
            float specPow = mix(96.0, 10.0, roughness * roughness);
            float ndh = max(dot(N, H), 0.0001);
            float spec = pow(ndh, specPow) * mix(0.18, 1.05, metallic + (1.0 - roughness) * 0.40);
            vec3 specColor = mix(uSunColor, albedo + uSunColor * 0.4, metallic);

            // Fast analytic sky Fresnel reflection (garage floor optionally blends single-tap planar texture)
            float fresnel = pow(max(1.0 - max(dot(N, V), 0.0), 0.0001), 3.0);
            vec3 reflDir = reflect(-V, N);
            vec3 envCol = (isCabPaint > 0.5 || metallic > 0.45 || (detailType > 3.5 && detailType < 4.5) || (detailType > 7.5 && detailType < 8.5))
                ? sampleFastEnv(reflDir, vWorldPos, L)
                : mix(uFogColor, uSkyColor, clamp(reflDir.y * 0.5 + 0.5, 0.0, 1.0));

            if (uIsGarage > 0.5 && uReflectionsOn > 0.5 && uReflReady > 0.5 && (detailType > 7.5 && detailType < 8.5)) {
                vec2 uv0 = clamp(vec2(gl_FragCoord.x / max(uScreenSize.x, 1.0), 1.0 - gl_FragCoord.y / max(uScreenSize.y, 1.0)), vec2(0.002), vec2(0.998));
                vec3 planarCol = texture2D(uReflTex, uv0).rgb;
                envCol = mix(envCol, planarCol, mix(0.32, 0.65, fresnel));
            }

            float reflStrength = (detailType > 0.5 && detailType < 1.5)
                ? 0.05
                : mix(0.10, 0.62, clamp(metallic * 0.72 + (1.0 - roughness) * 0.35, 0.0, 1.0));
            vec3 rim = envCol * fresnel * reflStrength;
            if (isCabPaint > 0.5) {
                rim = mix(envCol * albedo * 0.85, envCol, fresnel * 0.6) * (0.28 + uPaintMetallic * 0.35);
            }

            vec3 lit = albedo * (ambient * 0.82 + sunLight * contactShadow * (1.0 - metallic * 0.30)) * mix(0.74, 1.0, contactShadow)
                     + specColor * spec * contactShadow
                     + rim
                     + albedo * emissive * 1.55;

            // Dual truck headlight cones shining onto the road ahead (active only when headlights ON)
            if (uHeadlightOn > 0.5 && detailType < 3.0) {
                vec3 hDir = normalize(uHeadlightDir);
                vec3 toFrag = vWorldPos - uHeadlightPos;
                float dist = length(toFrag);
                if (dist > 0.4 && dist < 56.0) {
                    vec3 fDir = toFrag / dist;
                    float cone = smoothstep(0.70, 0.94, dot(fDir, hDir));
                    float atten = 1.0 / (1.0 + dist * dist * 0.0052);
                    lit += vec3(1.0, 0.93, 0.74) * cone * atten * 1.15;
                }
            }

            // Oncoming NPC flashing headlights (strictly night/tunnel only via uOncomingFlash)
            if (uOncomingFlash > 0.01 && detailType < 3.0) {
                vec3 oDir = normalize(uOncomingLightDir);
                vec3 toFragO = vWorldPos - uOncomingLightPos;
                float oDist = length(toFragO);
                if (oDist > 0.3 && oDist < 58.0) {
                    vec3 ofDir = toFragO / oDist;
                    float oCone = smoothstep(0.74, 0.95, dot(ofDir, oDir));
                    float oAtten = 1.0 / (1.0 + oDist * oDist * 0.0040);
                    lit += vec3(0.95, 0.97, 1.0) * oCone * oAtten * uOncomingFlash;
                }
            }

            // Fast atmospheric distance + height fog + lightweight dust haze
            float distFog = 1.0 - exp(-pow(max(camDist * uFogDensity, 0.0001), 1.32));
            float fragHeightAboveFog = max(vWorldPos.y - uFogBaseY, 0.0);
            float heightFog = (1.0 - exp(-camDist * uHeightFogDensity)) * exp(-fragHeightAboveFog * 0.09);
            float dustWisp = 0.0;
            if (uDustAmount > 0.01 && uIsGarage < 0.5) {
                float wave = sin(vWorldPos.x * 0.06 + uTime * 0.45) * 0.5 + 0.5;
                dustWisp = wave * exp(-fragHeightAboveFog * 0.10) * uDustAmount * smoothstep(14.0, 75.0, camDist) * 0.22;
            }
            float fogFactor = clamp(max(distFog, heightFog * 0.72) + dustWisp, 0.0, 0.92);

            vec3 color = mix(lit, uFogColor, fogFactor);

            // Lightweight crisp tone balance
            color *= 1.08;
            color = (color * (2.51 * color + 0.03)) / (color * (2.43 * color + 0.59) + 0.14);
            color = pow(clamp(color, 0.0001, 1.0), vec3(0.94));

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
        uniform float uNightFactor;
        uniform float uQualityLevel;
        varying vec3 vDir;

        float cloudNoise(vec2 p) {
            return sin(p.x) * cos(p.y * 1.15) + sin(p.x * 2.0 + p.y * 0.75) * 0.40;
        }

        float starHash(vec2 p) {
            p = mod(p, 256.0);
            p = fract(p * vec2(234.34, 435.345));
            p += dot(p, p + 34.23);
            return fract(p.x * p.y);
        }

        void main() {
            vec3 d = normalize(vDir);
            vec3 sDir = normalize(uSunDir);
            float h = clamp(d.y, 0.0, 1.0);

            vec3 col = mix(uSkyHorizon, uSkyMid, smoothstep(0.0, 0.30, h));
            col = mix(col, uSkyTop, smoothstep(0.24, 0.86, h));

            // Clean glowing daytime sun disc & soft halo
            float sunAmt = max(dot(d, sDir), 0.0);
            float sunVis = 1.0 - uNightFactor * 0.94;
            col += uSunColor * pow(sunAmt, 8.0) * 0.45 * sunVis;
            col += vec3(1.0, 0.99, 0.94) * smoothstep(0.993, 0.9985, sunAmt) * 1.45 * sunVis;

            // Moon glow at night
            if (uNightFactor > 0.25) {
                vec3 moonDir = normalize(vec3(-sDir.x, max(abs(sDir.y), 0.35), sDir.z));
                float moonAmt = max(dot(d, moonDir), 0.0);
                col += vec3(0.55, 0.68, 0.92) * pow(moonAmt, 16.0) * 0.40 * uNightFactor;
                col += vec3(0.92, 0.95, 1.0) * smoothstep(0.995, 0.9988, moonAmt) * 1.15 * uNightFactor;
            }

            // Twinkling stars only at night
            if (d.y > 0.14 && uNightFactor > 0.28) {
                vec2 sUv = floor(d.xz / (d.y + 0.22) * 56.0);
                float st = starHash(sUv);
                if (st > 0.983) {
                    float twinkle = 0.6 + 0.4 * sin(uTime * 2.8 + st * 90.0);
                    col += vec3(0.92, 0.95, 1.0) * smoothstep(0.14, 0.55, d.y) * twinkle * uNightFactor * 0.85;
                }
            }

            // Soft white fluffy daytime drifting clouds over blue sky
            if (d.y > 0.04) {
                vec2 uv = d.xz / (d.y + 0.18) * 2.2 + vec2(uTime * 0.012, uTime * 0.004);
                float c = cloudNoise(uv) * 0.55 + cloudNoise(uv * 1.9 + 2.8) * 0.28;
                float mask = smoothstep(0.38, 0.92, c) * smoothstep(0.04, 0.22, d.y) * smoothstep(0.95, 0.40, d.y);
                vec3 cloudCol = mix(vec3(0.92, 0.96, 1.0), vec3(1.0, 0.99, 0.96), sunAmt * 0.6 + 0.4);
                cloudCol *= mix(1.0, 0.30, uNightFactor);
                col = mix(col, cloudCol, mask * 0.52);
            }

            if (d.y < 0.0) {
                col = mix(uSkyHorizon, uSkyMid * 0.55, clamp(-d.y * 2.5, 0.0, 1.0));
            }

            gl_FragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
        }
    """

    // Screen-space volumetric God Rays additive overlay pass
    private const val GOD_RAY_VS = """
        attribute vec2 aPos;
        varying vec2 vUv;
        void main() {
            vUv = aPos * 0.5 + 0.5;
            gl_Position = vec4(aPos, 0.0, 1.0);
        }
    """

    private const val GOD_RAY_FS = """
        precision mediump float;
        uniform vec2 uSunScreenPos;
        uniform vec3 uSunColor;
        uniform float uIntensity;
        uniform float uTime;
        uniform float uAspect;
        varying vec2 vUv;

        void main() {
            if (uIntensity <= 0.01) discard;
            vec2 delta = (vUv - uSunScreenPos);
            delta.x *= uAspect;
            float dist = length(delta);
            float ang = atan(delta.y, delta.x);

            // Multi-frequency rotating volumetric shafts streaming across the viewport
            float r1 = pow(max(sin(ang * 7.0 + uTime * 0.11) * 0.5 + 0.5, 0.0), 3.6);
            float r2 = pow(max(cos(ang * 13.0 - uTime * 0.08 + 1.4) * 0.5 + 0.5, 0.0), 4.8);
            float r3 = 0.55 + 0.45 * sin(ang * 3.0 + 0.7);
            float rays = (r1 * 0.62 + r2 * 0.48) * r3;

            float radialFalloff = exp(-dist * 1.45) * smoothstep(0.0, 0.12, dist + 0.08);
            float hazeGlow = exp(-dist * 3.4) * 0.28;
            float alpha = clamp((rays * radialFalloff + hazeGlow) * uIntensity, 0.0, 0.72);
            gl_FragColor = vec4(uSunColor * alpha, alpha);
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
    fun compileGodRayProgram(): Int = linkProgram(GOD_RAY_VS, GOD_RAY_FS)
    fun compileParticleProgram(): Int = linkProgram(PARTICLE_VS, PARTICLE_FS)
    fun compileTexturedProgram(): Int = linkProgram(TEXTURED_VS, TEXTURED_FS)

    private fun linkProgram(vs: String, fs: String): Int {
        val vShader = compileShader(GLES20.GL_VERTEX_SHADER, vs)
        val fShader = compileShader(GLES20.GL_FRAGMENT_SHADER, fs)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vShader)
        GLES20.glAttachShader(program, fShader)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            android.util.Log.e("GameShaders", "Program link failed: " + GLES20.glGetProgramInfoLog(program))
        }
        GLES20.glDeleteShader(vShader)
        GLES20.glDeleteShader(fShader)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compileStatus = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compileStatus, 0)
        if (compileStatus[0] == 0) {
            val kind = if (type == GLES20.GL_VERTEX_SHADER) "VS" else "FS"
            android.util.Log.e("GameShaders", "$kind compile failed: " + GLES20.glGetShaderInfoLog(shader))
        }
        return shader
    }
}
