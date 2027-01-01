package com.example.engine

import android.opengl.GLES20

object GameShaders {

    // Interleaved vertex format: pos(3), normal(3), color(3), mat(metallic, roughness, emissive, detailType)
    const val STRIDE_FLOATS = 13
    const val STRIDE_BYTES = STRIDE_FLOATS * 4

    // detailType map:
    //  0 = standard metal/plastic/painted body
    //  1 = asphalt road (POM micro-relief + planar reflection)
    //  2 = terrain & mountains (elevation/slope multi-layer blending + POM rock strata)
    //  3 = always-emissive glow (beacons, brake/tail lights, amber signals, garage neon)
    //  4 = glossy cab glass (real-time environment reflections)
    //  5 = player truck metallic flake & clear-coat paint (uTintColor / uAccentColor)
    //  6 = character skin (subsurface scattering)
    //  7 = character clothing (woven textile)
    //  8 = garage showroom turntable floor (planar reflections)
    //  9 = procedural grass, bushes, wildflowers & foliage (GPU wind sway + translucency)
    // 10 = stone / brick / tunnel masonry wall (POM recessed mortar)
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

            // Live GPU wind sway on procedural grass blades, bushes & foliage (detailType == 9)
            if (aMat.w > 8.5 && aMat.w < 9.5) {
                float gust = sin(uTime * 2.1 + wpBase.x * 0.32 + wpBase.z * 0.24)
                           + 0.45 * sin(uTime * 3.7 + wpBase.z * 0.65 - wpBase.x * 0.18);
                float bend = clamp(aNormal.y * 0.65 + 0.35, 0.15, 1.0);
                pos.x += gust * 0.065 * bend;
                pos.z += gust * 0.032 * bend;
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

        float fbm(vec2 p) {
            float v = 0.0;
            v += 0.50 * valueNoise(p);
            v += 0.25 * valueNoise(p * 2.07 + 1.3);
            v += 0.125 * valueNoise(p * 4.13 + 3.7);
            return v / 0.875;
        }

        float envCloudNoise(vec2 p) {
            return sin(p.x) * cos(p.y * 1.2) + sin(p.x * 2.1 + p.y * 0.8) * 0.45;
        }

        // Procedural heightfields for multi-step Parallax Occlusion Mapping (POM)
        // mode 0 = road asphalt aggregate & seams, mode 1 = stratified rock/terrain, mode 2 = masonry/brick
        float pomHeight(vec2 uv, float mode) {
            if (mode < 0.5) {
                float coarse = valueNoise(uv * 3.8);
                float fine = valueNoise(uv * 11.5);
                float crackLine = abs(sin(uv.x * 1.45 + valueNoise(uv * 0.85) * 1.8));
                float crack = smoothstep(0.015, 0.09, crackLine);
                return clamp((coarse * 0.55 + fine * 0.45) * mix(0.28, 1.0, crack), 0.0, 1.0);
            } else if (mode < 1.5) {
                float strata = sin(uv.y * 5.2 + valueNoise(uv * 1.1) * 3.6) * 0.5 + 0.5;
                float crags = fbm(uv * 1.8);
                return clamp(strata * 0.58 + crags * 0.42, 0.0, 1.0);
            } else {
                // Recessed mortar courses + weathered brick relief
                vec2 bUv = uv * vec2(1.4, 2.8);
                float row = floor(bUv.y);
                bUv.x += mod(row, 2.0) * 0.5;
                vec2 f = fract(bUv);
                float gx = smoothstep(0.04, 0.11, f.x) * smoothstep(0.04, 0.11, 1.0 - f.x);
                float gy = smoothstep(0.06, 0.15, f.y) * smoothstep(0.06, 0.15, 1.0 - f.y);
                float brick = gx * gy;
                float rough = valueNoise(uv * 9.0) * 0.25;
                return clamp(brick * (0.78 + rough), 0.0, 1.0);
            }
        }

        // Fast raymarched Parallax Occlusion Mapping (6 constant slices for snappy GLSL ES 2.0 compile & runtime)
        vec3 computePOM(vec2 baseUv, vec3 viewDirTS, float heightScale, float mode, float quality) {
            float numLayers = (quality > 1.5) ? 6.0 : 4.0;
            float layerDepth = 1.0 / numLayers;
            float currLayerDepth = 0.0;

            float vz = max(abs(viewDirTS.z), 0.24);
            vec2 deltaUv = (viewDirTS.xy / vz * heightScale) / numLayers;

            vec2 currUv = baseUv;
            float currDepth = 1.0 - pomHeight(currUv, mode);
            float prevDepth = currDepth;
            float prevLayerDepth = 0.0;

            for (int i = 0; i < 6; i++) {
                if (currLayerDepth < currDepth) {
                    prevDepth = currDepth;
                    prevLayerDepth = currLayerDepth;
                    currUv -= deltaUv;
                    currLayerDepth += layerDepth;
                    currDepth = 1.0 - pomHeight(currUv, mode);
                }
            }

            float afterDepth = currDepth - currLayerDepth;
            float beforeDepth = prevDepth - prevLayerDepth;
            float denom = afterDepth - beforeDepth;
            float weight = (abs(denom) > 0.0001) ? clamp(afterDepth / denom, 0.0, 1.0) : 0.0;
            vec2 finalUv = mix(currUv, currUv + deltaUv, weight);
            return vec3(finalUv, pomHeight(finalUv, mode));
        }

        float vehicleShadowFactor(vec3 wp, vec3 center, vec2 sc, float halfW, float halfL) {
            vec2 d = wp.xz - center.xz;
            float dy = abs(wp.y - center.y);
            if (dy > 1.2) return 1.0;
            float lx = d.x * sc.y - d.y * sc.x;
            float lz = d.x * sc.x + d.y * sc.y;
            float ox = smoothstep(halfW + 0.55, halfW - 0.15, abs(lx));
            float oz = smoothstep(halfL + 0.70, halfL - 0.15, abs(lz));
            return 1.0 - ox * oz * 0.58;
        }

        vec3 sampleRealtimeEnv(vec3 reflDir, vec3 wp, vec3 sunDir) {
            vec3 d = normalize(reflDir);
            float h = clamp(d.y, -1.0, 1.0);

            vec3 skyEnv = mix(uFogColor, uSkyColor, smoothstep(0.0, 0.75, max(h, 0.0)));
            float sunAmt = max(dot(d, sunDir), 0.0001);
            float sunVis = 1.0 - uNightFactor * 0.92;
            skyEnv += uSunColor * pow(sunAmt, 14.0) * 0.95 * sunVis;
            skyEnv += vec3(1.0, 0.98, 0.92) * smoothstep(0.986, 0.996, sunAmt) * 2.2 * sunVis;

            if (d.y > 0.04 && uQualityLevel > 0.5 && uIsGarage < 0.5) {
                vec2 cuv = d.xz / (d.y + 0.18) * 2.4 + vec2(uTime * 0.014, uTime * 0.005);
                float c = envCloudNoise(cuv) * 0.5 + envCloudNoise(cuv * 2.1 + 3.0) * 0.25;
                float cmask = smoothstep(0.32, 0.88, c) * smoothstep(0.04, 0.24, d.y) * smoothstep(0.95, 0.38, d.y);
                vec3 cloudCol = mix(uFogColor * 1.15, vec3(1.0, 0.97, 0.91) + uSunColor * 0.22, sunAmt * 0.7 + 0.3);
                skyEnv = mix(skyEnv, cloudCol, cmask * 0.58 * (1.0 - uNightFactor * 0.55));
            }

            vec3 roadDark = mix(uFogColor * 0.28, vec3(0.08, 0.08, 0.11), 0.78);
            float stripeWave = smoothstep(0.45, 0.95, sin(wp.z * 0.85)) * smoothstep(0.25, 0.02, abs(d.x));
            vec3 groundEnv = roadDark + vec3(0.55, 0.44, 0.20) * stripeWave * (1.0 - uIsGarage) * 0.38;
            vec3 env = mix(groundEnv, skyEnv, smoothstep(-0.08, 0.08, h));

            // Mountain tunnel warm sodium ceiling strip reflections
            if (uIsGarage < 0.5 && wp.z > 453.0 && wp.z < 512.0) {
                float lampStrip = pow(max(d.y, 0.0001), 2.5) * (0.55 + 0.45 * sin(wp.z * 0.65));
                env = mix(vec3(0.14, 0.11, 0.10), vec3(1.0, 0.80, 0.45), clamp(lampStrip, 0.0, 1.0));
            }

            // Garage studio overhead softbox lights (branch-free analytic highlights for fast shader compile)
            if (uIsGarage > 0.5) {
                vec3 studioEnv = mix(vec3(0.08, 0.07, 0.12), vec3(0.24, 0.22, 0.34), smoothstep(-0.2, 0.8, h));
                float spotA = pow(max(dot(d, normalize(vec3(11.88, 8.1, 6.12) - wp)), 0.0001), 28.0);
                float spotB = pow(max(dot(d, normalize(vec3(0.0, 8.1, 12.3) - wp)), 0.0001), 28.0);
                float spotC = pow(max(dot(d, normalize(vec3(-11.88, 8.1, 6.12) - wp)), 0.0001), 28.0);
                float spotD = pow(max(dot(d, normalize(vec3(0.0, 8.1, -16.7) - wp)), 0.0001), 28.0);
                studioEnv += vec3(1.0, 0.90, 0.68) * (spotA + spotB + spotC + spotD) * 1.45;
                float floorRing = smoothstep(0.05, -0.35, d.y) * smoothstep(-0.75, -0.25, d.y);
                studioEnv += vec3(0.08, 0.45, 0.42) * floorRing * 0.45;
                env = studioEnv;
            }

            // Flashing oncoming headlights glint ONLY when oncoming flash > 0 (night/tunnel!)
            if (uOncomingFlash > 0.05 && uIsGarage < 0.5) {
                vec3 toOncoming = normalize(uOncomingLightPos - wp);
                float glint = pow(max(dot(d, toOncoming), 0.0001), 26.0);
                env += vec3(0.95, 0.97, 1.0) * glint * uOncomingFlash * 0.85;
            }

            return env;
        }

        void main() {
            if (vWorldPos.y < uClipBelowY) discard;
            float detailType = vMat.w;
            if (uClipBelowY > -500.0 && ((detailType > 0.5 && detailType < 1.5) || (detailType > 7.5 && detailType < 8.5))) {
                discard;
            }

            vec3 N = normalize(vNormal);
            vec3 V = normalize(uCamPos - vWorldPos);
            vec3 L = normalize(uSunDir);
            vec3 H = normalize(L + V);
            float camDist = length(uCamPos - vWorldPos);

            float metallic = vMat.x;
            float roughness = clamp(vMat.y, 0.06, 1.0);
            float emissive = vMat.z;

            float isCabPaint = step(0.5, 1.0 - abs(detailType - 5.0));
            vec3 albedo = mix(vColor, uTintColor, uTintMix * isCabPaint);

            float flakeSparkle = 0.0;
            float tireWear = 0.0;
            float pomShadow = 1.0;

            // === MATERIAL & PROCEDURAL TEXTURE / POM PIPELINE ===
            if (detailType > 0.5 && detailType < 1.5) {
                // Asphalt road with Parallax Occlusion Mapping (aggregate micro-relief + tar seams)
                vec2 roadUv = vWorldPos.xz * 0.42;
                float pomFade = smoothstep(82.0, 10.0, camDist);
                if (uQualityLevel > 0.5 && pomFade > 0.02) {
                    vec3 vTS = vec3(V.x, V.z, V.y);
                    vec3 pom = computePOM(roadUv, vTS, 0.045 * pomFade, 0.0, uQualityLevel);
                    vec2 pUv = pom.xy;
                    float hC = pom.z;
                    float hX = pomHeight(pUv + vec2(0.03, 0.0), 0.0);
                    float hZ = pomHeight(pUv + vec2(0.0, 0.03), 0.0);
                    N = normalize(N + vec3((hC - hX) * 2.8, 0.0, (hC - hZ) * 2.8) * pomFade);

                    // Subtle POM self-shadowing inside asphalt pores/cracks
                    float hSun = pomHeight(pUv + L.xz * 0.06, 0.0);
                    pomShadow = 1.0 - clamp((hSun - hC) * 0.95, 0.0, 0.42) * pomFade;
                    albedo *= mix(0.76, 1.15, hC);
                } else {
                    float g = hash21(floor(vWorldPos.xz * 4.2));
                    albedo *= (0.89 + g * 0.17);
                }
                tireWear = smoothstep(1.15, 0.1, abs(fract(vWorldPos.x * 0.22) - 0.5));
                albedo *= (1.0 - tireWear * 0.09);
                roughness = mix(roughness, 0.22, max(tireWear * 0.45, uWetness * 0.65));
                metallic = max(metallic, uWetness * 0.42);
            } else if (detailType > 1.5 && detailType < 2.5) {
                // === TERRAIN ELEVATION & SLOPE MULTI-LAYER TEXTURE BLENDING + POM ===
                float relElev = vWorldPos.y - uRoadBaseY;
                float slope = clamp(N.y, 0.0, 1.0);
                float nMacro = fbm(vWorldPos.xz * 0.035);
                float nMicro = valueNoise(vWorldPos.xz * 0.28);

                // Biome-aware natural palette layers
                vec3 sandSoil = mix(vec3(0.68, 0.52, 0.34), vec3(0.54, 0.43, 0.29), nMicro);
                vec3 meadowGrass = mix(vec3(0.24, 0.46, 0.22), vec3(0.36, 0.56, 0.26), nMacro);
                vec3 drySteppe = mix(vec3(0.60, 0.52, 0.30), vec3(0.46, 0.42, 0.25), nMicro);
                vec3 rockCliff = mix(vec3(0.42, 0.30, 0.24), vec3(0.56, 0.41, 0.32), nMacro);
                vec3 snowCap = vec3(0.92, 0.94, 0.97);

                // Tune biome lushness: 0=Zagros, 1=Kavir, 2=Isfahan, 3=Shiraz, 4=Caspian
                float lushness = 0.42;
                if (uBiomeId > 3.5) {
                    lushness = 0.95; // Caspian lush emerald forest
                    rockCliff = mix(vec3(0.30, 0.34, 0.32), vec3(0.44, 0.46, 0.42), nMacro);
                } else if (uBiomeId > 2.5) {
                    lushness = 0.72; // Shiraz gardens
                } else if (uBiomeId > 0.5 && uBiomeId < 1.5) {
                    lushness = 0.12; // Kavir arid desert
                    rockCliff = mix(vec3(0.60, 0.42, 0.28), vec3(0.72, 0.54, 0.36), nMacro);
                }

                // Height-based ground blend: sand/soil in valley floors -> grass/steppe on hills
                float grassMask = smoothstep(-2.5, 4.5, relElev + (nMacro - 0.5) * 6.0) * lushness;
                vec3 lowCol = mix(sandSoil, mix(drySteppe, meadowGrass, lushness), clamp(grassMask + 0.18 * lushness, 0.0, 1.0));
                // Subtle warm blending with original vertex color for biome continuity
                lowCol = mix(vColor, lowCol, 0.62);

                // Slope-based rock cliff exposure on steep mountain sides & gullies
                float rockMask = smoothstep(0.84, 0.52, slope) + smoothstep(14.0, 32.0, relElev + (nMacro - 0.5) * 10.0) * 0.78;
                vec3 blended = mix(lowCol, rockCliff, clamp(rockMask, 0.0, 1.0));

                // Sedimentary horizontal rock strata lines
                float strata = sin(vWorldPos.y * 0.85 + nMacro * 5.2) * 0.5 + 0.5;
                blended *= mix(0.84, 1.14, strata * clamp(rockMask, 0.18, 1.0));

                // High-elevation alpine snow caps on mountain peaks facing skyward
                float snowLine = (uBiomeId > 0.5 && uBiomeId < 1.5) ? 58.0 : 34.0;
                float snowMask = smoothstep(snowLine - 6.0, snowLine + 9.0, relElev + (nMacro - 0.5) * 9.0) * smoothstep(0.46, 0.78, slope);
                blended = mix(blended, snowCap, clamp(snowMask, 0.0, 0.92));

                // Parallax Occlusion Mapping on nearby rock & terrain slopes
                float pomFade = smoothstep(95.0, 14.0, camDist);
                if (uQualityLevel > 0.5 && pomFade > 0.02) {
                    vec2 tUv = vec2(vWorldPos.x * 0.14 + vWorldPos.z * 0.10, vWorldPos.y * 0.22 + vWorldPos.z * 0.08);
                    vec3 vTS = vec3(V.x, V.y, max(abs(V.z), abs(V.x)) + 0.15);
                    vec3 pom = computePOM(tUv, vTS, 0.085 * pomFade, 1.0, uQualityLevel);
                    float hC = pom.z;
                    float hU = pomHeight(pom.xy + vec2(0.05, 0.0), 1.0);
                    float hV = pomHeight(pom.xy + vec2(0.0, 0.05), 1.0);
                    N = normalize(N + vec3((hC - hU) * 1.45, (hC - hV) * 0.95, (hC - hU) * 1.45) * pomFade);
                    float hSun = pomHeight(pom.xy + L.xy * 0.08, 1.0);
                    pomShadow = 1.0 - clamp((hSun - hC) * 0.85, 0.0, 0.36) * pomFade;
                    blended *= mix(0.84, 1.16, hC);
                } else {
                    N = normalize(N + vec3(sin(vWorldPos.z * 0.42), 0.0, cos(vWorldPos.x * 0.42)) * 0.09);
                }

                albedo = blended;
                roughness = mix(0.94, 0.42, snowMask);
                metallic = mix(0.02, 0.18, snowMask);
            } else if (detailType > 3.5 && detailType < 4.5) {
                // Glossy cab glass reflecting live sky & environment + crisp sun glint
                vec3 glassRefl = sampleRealtimeEnv(reflect(-V, N), vWorldPos, L);
                float sunGlint = pow(max(dot(reflect(-V, N), L), 0.0001), 54.0) * (1.0 - uNightFactor * 0.85);
                albedo = mix(albedo, glassRefl, 0.72) + uSunColor * sunGlint * 1.35;
                roughness = 0.06;
                metallic = 0.84;
            } else if (detailType > 4.5 && detailType < 5.5) {
                // Multi-layer automotive metallic flake & clear-coat paint on Khavar cab
                metallic = max(metallic, uPaintMetallic);
                roughness = clamp(min(roughness, uPaintRoughness), 0.08, 0.42);

                float distFade = smoothstep(46.0, 5.0, camDist);
                vec3 flakeCell = floor(vLocalPos * 64.0 + vec3(0.37, 1.13, 2.71));
                float fRand1 = hash21(flakeCell.xy + flakeCell.zy * 1.73);
                float fRand2 = hash21(flakeCell.xz + flakeCell.yx * 2.19);
                vec3 flakeN = normalize(N + vec3(fRand1 - 0.5, fRand2 - 0.5, (fRand1 * fRand2) - 0.25) * (0.30 * uFlakeStrength * distFade));

                float viewFlop = pow(max(1.0 - max(dot(N, V), 0.0), 0.0001), 2.2);
                vec3 pearlTint = mix(uTintColor, mix(uTintColor, uAccentColor, 0.36), viewFlop * 0.48);
                albedo = mix(pearlTint, pearlTint * (0.94 + fRand1 * 0.14), uFlakeStrength * distFade * 0.42);
                flakeSparkle = pow(max(dot(flakeN, H), 0.0001), 42.0) * smoothstep(0.55, 0.98, fRand1) * uFlakeStrength * distFade;
            } else if (detailType > 5.5 && detailType < 6.5) {
                float cheekNoise = hash21(floor(vWorldPos.xz * 32.0 + vWorldPos.y * 24.0));
                albedo *= (0.98 + cheekNoise * 0.04);
                roughness = 0.48;
                metallic = 0.02;
            } else if (detailType > 6.5 && detailType < 7.5) {
                float weave = sin(vWorldPos.x * 95.0 + vWorldPos.y * 95.0) * sin(vWorldPos.z * 95.0 - vWorldPos.y * 95.0);
                albedo *= (0.94 + weave * 0.06);
                roughness = 0.86;
                metallic = 0.03;
            } else if (detailType > 7.5 && detailType < 8.5) {
                float radialDist = length(vWorldPos.xz - vec2(0.0, -2.2));
                float brushed = sin(radialDist * 18.0) * 0.5 + 0.5;
                albedo *= (0.93 + brushed * 0.10);
                roughness = clamp(roughness, 0.10, 0.24);
                metallic = max(metallic, 0.72);
            } else if (detailType > 8.5 && detailType < 9.5) {
                // Procedural swaying grass, bushes & wildflowers micro variation
                float leafNoise = valueNoise(vWorldPos.xz * 2.6 + vWorldPos.y * 3.1);
                albedo *= mix(0.80, 1.24, leafNoise);
                roughness = 0.78;
                metallic = 0.02;
            } else if (detailType > 9.5 && detailType < 10.5) {
                // Stone / brick / tunnel masonry wall with Parallax Occlusion Mapping
                vec2 mUv = vec2(vWorldPos.z * 0.45 + vWorldPos.x * 0.45, vWorldPos.y * 0.55);
                float pomFade = smoothstep(75.0, 8.0, camDist);
                if (uQualityLevel > 0.5 && pomFade > 0.02) {
                    vec3 vTS = vec3(V.z, V.y, max(abs(V.x), 0.18));
                    vec3 pom = computePOM(mUv, vTS, 0.075 * pomFade, 2.0, uQualityLevel);
                    float hC = pom.z;
                    float hX = pomHeight(pom.xy + vec2(0.04, 0.0), 2.0);
                    float hY = pomHeight(pom.xy + vec2(0.0, 0.04), 2.0);
                    N = normalize(N + vec3(0.0, (hC - hY) * 1.9, (hC - hX) * 1.9) * pomFade);
                    float hSun = pomHeight(pom.xy + L.zy * 0.06, 2.0);
                    pomShadow = 1.0 - clamp((hSun - hC) * 0.90, 0.0, 0.45) * pomFade;
                    albedo *= mix(0.68, 1.16, hC);
                }
                roughness = 0.88;
                metallic = 0.05;
            } else if (detailType > 10.5) {
                // Night-only headlights & streetlamps!
                bool inTunnelFrag = (uIsGarage < 0.5 && vWorldPos.z > 453.0 && vWorldPos.z < 512.0);
                float activeLamp = inTunnelFrag ? 1.0 : uLightsActive;
                if (activeLamp < 0.5) {
                    // Unlit silver-glass reflector lens in broad daylight
                    albedo = vec3(0.68, 0.72, 0.78);
                    metallic = 0.82;
                    roughness = 0.14;
                    emissive = 0.0;
                } else {
                    emissive = max(emissive, 1.85);
                }
            }

            // Stylized wrap diffuse
            float ndlRaw = dot(N, L);
            float ndlWrap = clamp((ndlRaw + 0.26) / 1.26, 0.0, 1.0);
            float shadowSoft = smoothstep(0.0, 0.34, ndlRaw + 0.15);
            vec3 sunLight = uSunColor * (ndlWrap * mix(0.64, 1.08, shadowSoft)) * pomShadow;

            if (detailType > 5.5 && detailType < 6.5) {
                float sssBand = smoothstep(-0.50, 0.18, ndlRaw) * (1.0 - smoothstep(0.05, 0.65, ndlRaw));
                sunLight += vec3(1.0, 0.45, 0.30) * sssBand * 0.38;
            } else if (detailType > 8.5 && detailType < 9.5) {
                // Foliage warm backlit subsurface translucency!
                float backLight = pow(clamp(dot(-V, L), 0.0001, 1.0), 3.0) * (1.0 - uNightFactor * 0.88);
                sunLight += uSunColor * vec3(0.55, 0.92, 0.28) * backLight * 0.62;
            }

            // Ground contact shadow under player tractor & semi-trailer
            float contactShadow = 1.0;
            if (uQualityLevel > 0.5 && detailType > 0.5 && detailType < 2.6) {
                float s1 = vehicleShadowFactor(vWorldPos, uTruckShadowPos, uTruckShadowSC, 1.48, 3.25);
                float s2 = vehicleShadowFactor(vWorldPos, uTrailerShadowPos, uTrailerShadowSC, 1.48, 4.75);
                contactShadow = min(s1, s2);
            }

            // Hemisphere ambient bounce
            float hemi = clamp(N.y * 0.5 + 0.5, 0.0, 1.0);
            vec3 groundBounce = uFogColor * 0.36;
            vec3 ambient = mix(groundBounce, uAmbientColor, hemi);

            // PBR-inspired specular lobe + metallic flake + clear-coat sheen
            float specPow = mix(145.0, 10.0, roughness * roughness);
            float ndh = max(dot(N, H), 0.0001);
            float spec = pow(ndh, specPow) * mix(0.24, 1.35, metallic + (1.0 - roughness) * 0.52);
            float clearCoat = 0.0;
            if (uReflectionsOn > 0.5 && (isCabPaint > 0.5 || metallic > 0.45)) {
                clearCoat = pow(ndh, 220.0) * mix(0.45, 1.08, uQualityLevel / 3.0);
            }
            vec3 specColor = mix(uSunColor, albedo * 1.18 + uSunColor * 0.48, metallic);

            // Real-time environment reflection & Fresnel metallic sheen
            float fresnel = pow(max(1.0 - max(dot(N, V), 0.0), 0.0001), 3.0);
            vec3 reflDir = reflect(-V, N);
            vec3 envCol = (uReflectionsOn > 0.5)
                ? sampleRealtimeEnv(reflDir, vWorldPos, L)
                : mix(uFogColor, uSkyColor, clamp(reflDir.y * 0.5 + 0.5, 0.0, 1.0));

            // Real-time planar reflection sampling on garage showroom floor & glossy highway asphalt
            if (uReflectionsOn > 0.5 && uReflReady > 0.5 && ((detailType > 7.5 && detailType < 8.5) || (detailType > 0.5 && detailType < 1.5))) {
                vec2 baseUv = vec2(gl_FragCoord.x / max(uScreenSize.x, 1.0), 1.0 - gl_FragCoord.y / max(uScreenSize.y, 1.0));
                float rippleAmp = (detailType > 7.5) ? 0.0022 : 0.0048 * (1.0 - uWetness * 0.45);
                vec2 ripple = vec2(
                    sin(vWorldPos.z * 3.8 + uTime * 0.6),
                    cos(vWorldPos.x * 4.4)
                ) * rippleAmp;
                vec2 uv0 = clamp(baseUv + ripple, vec2(0.002), vec2(0.998));
                vec3 planarCol = texture2D(uReflTex, uv0).rgb;
                if (uQualityLevel > 1.5) {
                    float blurStep = (detailType > 7.5) ? 0.0032 : 0.0055;
                    vec3 p1 = texture2D(uReflTex, clamp(uv0 + vec2(blurStep, 0.0), vec2(0.002), vec2(0.998))).rgb;
                    vec3 p2 = texture2D(uReflTex, clamp(uv0 - vec2(blurStep, 0.0), vec2(0.002), vec2(0.998))).rgb;
                    planarCol = planarCol * 0.5 + (p1 + p2) * 0.25;
                }
                float planarWeight = (detailType > 7.5)
                    ? mix(0.36, 0.74, fresnel)
                    : (uWetness * 0.58 + tireWear * 0.22) * mix(0.28, 0.86, fresnel);
                envCol = mix(envCol, planarCol, clamp(planarWeight, 0.0, 0.92));
            }

            float metalReflBoost = metallic * (1.0 - roughness) * 0.55;
            float reflStrength = (uReflectionsOn > 0.5)
                ? mix(0.16, 0.86, clamp(metallic * 0.78 + (1.0 - roughness) * 0.44, 0.0, 1.0))
                : 0.14;
            vec3 rim = envCol * mix(fresnel, 1.0, metalReflBoost * 0.45) * reflStrength;
            if (isCabPaint > 0.5 && uReflectionsOn > 0.5) {
                rim = mix(envCol * albedo * 1.15, envCol, fresnel * 0.65) * reflStrength;
            }

            float ao = clamp(0.78 + vWorldPos.y * 0.028, 0.78, 1.0);
            if (detailType > 1.5 && detailType < 2.5) ao = 1.0;

            vec3 lit = albedo * (ambient * 0.74 + sunLight * contactShadow * (1.0 - metallic * 0.36)) * ao * mix(0.72, 1.0, contactShadow)
                     + specColor * spec * contactShadow
                     + (uSunColor + albedo * 0.45) * flakeSparkle * 1.25 * contactShadow
                     + vec3(1.0, 0.98, 0.95) * clearCoat * contactShadow
                     + rim
                     + albedo * emissive * 1.60;

            // Dual truck headlight cones shining onto the highway ahead (active only when headlights ON)
            if (uHeadlightOn > 0.5 && detailType < 3.0) {
                vec3 hDir = normalize(uHeadlightDir);
                vec3 hRight = normalize(cross(hDir, vec3(0.0, 1.0, 0.0)));
                for (int b = -1; b <= 1; b += 2) {
                    vec3 lampPos = uHeadlightPos + hRight * (float(b) * 0.86);
                    vec3 toFrag = vWorldPos - lampPos;
                    float dist = length(toFrag);
                    if (dist > 0.4 && dist < 56.0) {
                        vec3 fDir = toFrag / dist;
                        float cone = smoothstep(0.72, 0.95, dot(fDir, hDir));
                        float atten = 1.0 / (1.0 + dist * dist * 0.0055);
                        float upFace = max(dot(N, -fDir), 0.15);
                        lit += vec3(1.0, 0.92, 0.72) * cone * atten * upFace * 1.08;
                    }
                }
            }

            // Oncoming NPC car flashing high-beam headlights (strictly night/tunnel only via uOncomingFlash)
            if (uOncomingFlash > 0.01 && detailType < 3.0) {
                vec3 oDir = normalize(uOncomingLightDir);
                vec3 oRight = normalize(cross(oDir, vec3(0.0, 1.0, 0.0)));
                for (int ob = -1; ob <= 1; ob += 2) {
                    vec3 oLamp = uOncomingLightPos + oRight * (float(ob) * 0.62);
                    vec3 toFragO = vWorldPos - oLamp;
                    float oDist = length(toFragO);
                    if (oDist > 0.3 && oDist < 60.0) {
                        vec3 ofDir = toFragO / oDist;
                        float oCone = smoothstep(0.76, 0.96, dot(ofDir, oDir));
                        float oAtten = 1.0 / (1.0 + oDist * oDist * 0.0040);
                        float oFace = max(dot(N, -ofDir), 0.22);
                        lit += vec3(0.95, 0.97, 1.0) * oCone * oAtten * oFace * uOncomingFlash;
                    }
                }
            }

            // === COMBINED ATMOSPHERIC PERSPECTIVE + EXPONENTIAL HEIGHT FOG + BLOWING DUST ===
            float distFog = 1.0 - exp(-pow(max(camDist * uFogDensity, 0.0001), 1.38));

            float fragHeightAboveFog = max(vWorldPos.y - uFogBaseY, 0.0);
            float heightLayer = exp(-fragHeightAboveFog * 0.088);
            float heightFog = (1.0 - exp(-camDist * uHeightFogDensity)) * heightLayer;

            // Drifting wind-blown desert/valley dust haze near the roadbed
            float dustWisp = 0.0;
            if (uDustAmount > 0.01 && uIsGarage < 0.5) {
                float wNoise = valueNoise(vec2(vWorldPos.x * 0.055 + uTime * 0.48, vWorldPos.z * 0.032 - uTime * 0.16));
                dustWisp = smoothstep(0.32, 0.85, wNoise) * heightLayer * uDustAmount * smoothstep(8.0, 68.0, camDist) * 0.46;
            }

            float fogFactor = clamp(max(distFog, heightFog * 0.88) + dustWisp, 0.0, 0.95);

            // Mie forward scattering golden halo looking toward the sun
            float sunLook = pow(max(dot(-V, L), 0.0001), 4.5) * (1.0 - uNightFactor * 0.85);
            vec3 dustColor = mix(uFogColor, vec3(0.88, 0.72, 0.48), 0.55 * (1.0 - uNightFactor * 0.75));
            vec3 finalFog = mix(uFogColor, dustColor, clamp(dustWisp * 1.4, 0.0, 0.65));
            finalFog = mix(finalFog, uSunColor, sunLook * 0.56);
            vec3 color = mix(lit, finalFog, fogFactor);

            // ACES-inspired filmic tone mapping
            color *= 1.18;
            color = (color * (2.51 * color + 0.03)) / (color * (2.43 * color + 0.59) + 0.14);
            color = pow(clamp(color, 0.0001, 1.0), vec3(0.92));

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
            return sin(p.x) * cos(p.y * 1.2) + sin(p.x * 2.1 + p.y * 0.8) * 0.45;
        }

        float starHash(vec2 p) {
            p = fract(p * vec2(234.34, 435.345));
            p += dot(p, p + 34.23);
            return fract(p.x * p.y);
        }

        void main() {
            vec3 d = normalize(vDir);
            vec3 sDir = normalize(uSunDir);
            float h = clamp(d.y, 0.0, 1.0);

            vec3 col = mix(uSkyHorizon, uSkyMid, smoothstep(0.0, 0.28, h));
            col = mix(col, uSkyTop, smoothstep(0.22, 0.85, h));

            // Glowing stylized sun disc, Mie scattering & subtle crepuscular sky shafts
            float sunAmt = max(dot(d, sDir), 0.0);
            float sunVis = 1.0 - uNightFactor * 0.94;
            col += uSunColor * pow(sunAmt, 5.5) * 0.72 * sunVis;
            col += vec3(1.0, 0.98, 0.90) * smoothstep(0.992, 0.9985, sunAmt) * 1.65 * sunVis;

            // Soft radial God Rays radiating through clouds in the sky dome
            if (sunAmt > 0.25 && sunVis > 0.15) {
                vec3 right = normalize(cross(vec3(0.0, 1.0, 0.0), sDir));
                vec3 up = cross(sDir, right);
                float ang = atan(dot(d, up), dot(d, right));
                float shaft = pow(0.5 + 0.5 * sin(ang * 9.0 + uTime * 0.12), 4.0)
                            * pow(0.5 + 0.5 * cos(ang * 5.0 - uTime * 0.07), 2.0);
                col += uSunColor * shaft * pow(sunAmt, 3.0) * 0.42 * sunVis;
            }

            // Moon glow at night opposite the sun
            if (uNightFactor > 0.25) {
                vec3 moonDir = normalize(vec3(-sDir.x, max(abs(sDir.y), 0.35), sDir.z));
                float moonAmt = max(dot(d, moonDir), 0.0);
                col += vec3(0.55, 0.68, 0.92) * pow(moonAmt, 16.0) * 0.42 * uNightFactor;
                col += vec3(0.92, 0.95, 1.0) * smoothstep(0.995, 0.9988, moonAmt) * 1.15 * uNightFactor;
            }

            // Twinkling stars at night & twilight
            if (d.y > 0.12 && (uNightFactor > 0.18 || uSkyTop.r < 0.25)) {
                vec2 sUv = floor(d.xz / (d.y + 0.22) * 64.0);
                float st = starHash(sUv);
                if (st > 0.982) {
                    float twinkle = 0.55 + 0.45 * sin(uTime * 3.0 + st * 90.0);
                    float starAlpha = max(uNightFactor, 0.45 * step(uSkyTop.r, 0.25));
                    col += vec3(0.92, 0.94, 1.0) * smoothstep(0.12, 0.55, d.y) * twinkle * starAlpha * 0.85;
                }
            }

            // Multi-layered drifting clouds with sunlit rim
            if (d.y > 0.04) {
                vec2 uv = d.xz / (d.y + 0.16) * 2.4 + vec2(uTime * 0.014, uTime * 0.005);
                float c = cloudNoise(uv) * 0.5 + cloudNoise(uv * 2.1 + 3.0) * 0.25;
                if (uQualityLevel > 1.5) {
                    c += cloudNoise(uv * 4.3 + 7.2) * 0.12;
                }
                float mask = smoothstep(0.32, 0.88, c) * smoothstep(0.04, 0.24, d.y) * smoothstep(0.95, 0.38, d.y);
                vec3 cloudCol = mix(uSkyHorizon * 1.18, vec3(1.0, 0.96, 0.90) + uSunColor * 0.18, sunAmt * 0.76 + 0.24);
                cloudCol *= mix(1.0, 0.32, uNightFactor);
                col = mix(col, cloudCol, mask * 0.56);
            }

            if (d.y < 0.0) {
                col = mix(uSkyHorizon, uSkyMid * 0.45, clamp(-d.y * 3.0, 0.0, 1.0));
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
