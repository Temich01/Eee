package com.example.game.shaders

object GlslShaders {

    const val FULLSCREEN_VERTEX = """
        attribute vec2 aPosition;
        varying vec2 vUv;
        void main() {
            vUv = aPosition * 0.5 + 0.5;
            gl_Position = vec4(aPosition, 0.0, 1.0);
        }
    """

    const val WORLD_ROAD_FRAGMENT = """
        precision highp float;
        varying vec2 vUv;

        uniform float uTime;
        uniform float uDistance;
        uniform float uAspect;
        uniform float uPlayerX;
        uniform float uRoadCurve;
        uniform float uRoadHill;
        uniform float uCameraRoll;
        uniform float uSpeedNorm;
        uniform float uNitro;
        uniform float uWetness;
        uniform int uTrackId;
        uniform vec3 uAccentColor;
        uniform vec3 uSecondaryColor;
        uniform vec3 uUnderglowColor;

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float noise2(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + vec2(1.0, 0.0));
            float c = hash21(i + vec2(0.0, 1.0));
            float d = hash21(i + vec2(1.0, 1.0));
            return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
        }

        vec2 rotate2D(vec2 p, float angle) {
            float s = sin(angle);
            float c = cos(angle);
            return vec2(p.x * c - p.y * s, p.x * s + p.y * c);
        }

        vec3 renderSky(vec2 sp, float horizonY) {
            float y = clamp(sp.y / max(1.0 - horizonY, 0.25), 0.0, 1.0);

            vec3 skyTop = vec3(0.015, 0.02, 0.07);
            vec3 skyMid = vec3(0.06, 0.04, 0.16);
            vec3 skyHor = uSecondaryColor * 0.35 + uAccentColor * 0.15;

            if (uTrackId == 1) {
                skyTop = vec3(0.05, 0.02, 0.14);
                skyMid = vec3(0.24, 0.06, 0.24);
                skyHor = vec3(0.65, 0.18, 0.28);
            } else if (uTrackId == 2) {
                skyTop = vec3(0.01, 0.04, 0.10);
                skyMid = vec3(0.03, 0.12, 0.22);
                skyHor = vec3(0.04, 0.32, 0.34);
            }

            vec3 col = mix(skyHor, skyMid, smoothstep(0.0, 0.38, y));
            col = mix(col, skyTop, smoothstep(0.32, 0.95, y));

            // Twinkling stars in upper sky
            vec2 starGrid = sp * vec2(38.0, 38.0);
            vec2 sid = floor(starGrid);
            vec2 sf = fract(starGrid) - 0.5;
            float rnd = hash21(sid);
            if (rnd > 0.92 && y > 0.18) {
                float twinkle = 0.5 + 0.5 * sin(uTime * 3.5 + rnd * 40.0);
                float d = length(sf);
                float star = smoothstep(0.14, 0.01, d) * twinkle * smoothstep(0.18, 0.55, y);
                col += vec3(0.75, 0.9, 1.0) * star;
            }

            // Centerpiece celestial body / sun / portal
            float sunX = uRoadCurve * 0.16;
            vec2 sunPos = vec2(sunX, 0.15);
            vec2 dSun = vec2((sp.x - sunPos.x) * 1.1, sp.y - sunPos.y);
            float sunDist = length(dSun);

            if (uTrackId == 1) {
                // Segmented synthwave sun
                float sunMask = smoothstep(0.20, 0.19, sunDist);
                float stripe = step(0.18, fract((sp.y - sunPos.y + 0.20) * 18.0));
                float stripeFade = mix(1.0, stripe, smoothstep(0.16, -0.02, sp.y - sunPos.y));
                vec3 sunCol = mix(vec3(1.0, 0.15, 0.55), vec3(1.0, 0.88, 0.22), clamp((sp.y - sunPos.y + 0.18) * 2.8, 0.0, 1.0));
                col += sunCol * sunMask * stripeFade * 1.35;
                col += vec3(1.0, 0.35, 0.55) * exp(-sunDist * 5.2) * 0.55;
            } else if (uTrackId == 2) {
                // Orbital ringed planet + warp lattice
                float planet = smoothstep(0.14, 0.132, sunDist);
                vec3 pCol = mix(vec3(0.05, 0.35, 0.65), vec3(0.1, 0.95, 0.65), smoothstep(-0.1, 0.12, sp.y - sunPos.y));
                col = mix(col, pCol, planet);
                vec2 ringUv = rotate2D(dSun, -0.35);
                ringUv.y *= 3.8;
                float ringD = length(ringUv);
                float ring = smoothstep(0.018, 0.002, abs(ringD - 0.22)) * step(0.0, ringUv.y + 0.05 + (1.0 - planet));
                col += uAccentColor * ring * 1.15;
                col += uAccentColor * exp(-sunDist * 6.5) * 0.45;
            } else {
                // Neon Metropolis cyber-moon + sweeping searchlights
                float moon = smoothstep(0.12, 0.112, sunDist);
                col += mix(uSecondaryColor, uAccentColor, 0.6) * moon * 0.95;
                col += uAccentColor * exp(-sunDist * 6.0) * 0.45;
                float beam1 = exp(-abs(sp.x + 0.25 - sp.y * (0.45 + 0.2 * sin(uTime * 0.7))) * 22.0);
                float beam2 = exp(-abs(sp.x - 0.28 + sp.y * (0.42 + 0.2 * cos(uTime * 0.6))) * 22.0);
                col += uAccentColor * beam1 * 0.22 * (1.0 - y);
                col += uSecondaryColor * beam2 * 0.22 * (1.0 - y);
            }

            // Parallax skyline or mountain silhouette along horizon
            float parallax = sp.x + uRoadCurve * 0.12 + uPlayerX * 0.04;
            if (uTrackId == 0) {
                // Cyber city towers
                float bId = floor(parallax * 18.0);
                float bH = 0.03 + 0.11 * hash21(vec2(bId, 3.0));
                if (sp.y < bH) {
                    col = vec3(0.02, 0.03, 0.07);
                    vec2 winUv = vec2(fract(parallax * 18.0), fract(sp.y * 95.0));
                    float winMask = step(0.22, winUv.x) * step(winUv.x, 0.78) * step(0.3, winUv.y) * step(winUv.y, 0.75);
                    float winOn = step(0.62, hash21(vec2(bId, floor(sp.y * 95.0))));
                    vec3 winCol = mix(uAccentColor, uSecondaryColor, hash21(vec2(bId, 9.0)));
                    col += winCol * winMask * winOn * 0.85;
                    // Neon roof edge
                    float roof = smoothstep(0.004, 0.0, abs(sp.y - bH));
                    col += uAccentColor * roof * 0.9;
                }
            } else {
                // Jagged neon mountains
                float m1 = 0.04 + 0.065 * abs(sin(parallax * 7.5 + 0.5)) + 0.025 * sin(parallax * 19.0);
                if (sp.y < m1) {
                    col = vec3(0.03, 0.02, 0.08);
                    float ridge = smoothstep(0.005, 0.0, abs(sp.y - m1));
                    col += mix(uSecondaryColor, uAccentColor, 0.5) * ridge * 1.1;
                }
            }

            // Horizon glow bloom band
            col += mix(uAccentColor, uSecondaryColor, 0.5) * exp(-sp.y * 16.0) * 0.45;
            return col;
        }

        void main() {
            float horizonY = 0.52 + uRoadHill * 0.10;
            float aspectFactorX = max(uAspect / 0.92, 1.0);

            vec2 centered = vUv - vec2(0.5, horizonY);
            centered.x *= aspectFactorX;
            centered = rotate2D(centered, uCameraRoll);

            if (centered.y >= 0.0) {
                vec3 sky = renderSky(centered, horizonY);
                gl_FragColor = vec4(sky, 1.0);
                return;
            }

            // Perspective projection for ground & wet road
            float ny = -centered.y;
            float persp = ny + 0.025;
            float zDist = 2.2 / persp;
            float wz = uDistance + zDist * 1.65;

            float curve = uRoadCurve * pow(max(0.5 - persp, 0.0), 2.0) * 1.6;
            float roadX = (centered.x - curve) / persp;
            float laneCoord = roadX / 0.90 + uPlayerX;
            float absLane = abs(laneCoord);

            // Ground outside road: synthwave neon cyber-grid + trackside light pylons
            if (absLane > 1.08) {
                vec3 groundCol = vec3(0.015, 0.018, 0.045);
                float gridX = abs(fract(laneCoord * 1.4) - 0.5);
                float gridZ = abs(fract(wz * 0.35) - 0.5);
                float lineX = smoothstep(0.045, 0.0, gridX);
                float lineZ = smoothstep(0.055, 0.0, gridZ);
                float grid = max(lineX, lineZ) * smoothstep(55.0, 4.0, zDist);
                groundCol += mix(uSecondaryColor, uAccentColor, 0.35) * grid * 0.55;

                // Trackside neon pylons rushing past
                float pylonSide = smoothstep(0.18, 0.0, abs(absLane - 1.38));
                float pylonZ = smoothstep(0.12, 0.0, abs(fract(wz * 0.14) - 0.5));
                float pylonGlow = pylonSide * pylonZ * smoothstep(52.0, 3.0, zDist);
                vec3 pylonCol = mix(uAccentColor, uSecondaryColor, step(0.0, laneCoord));
                groundCol += pylonCol * pylonGlow * 1.6;

                // Distance fog
                float fog = smoothstep(14.0, 58.0, zDist);
                vec3 fogCol = uSecondaryColor * 0.25 + uAccentColor * 0.12;
                groundCol = mix(groundCol, fogCol, fog);
                gl_FragColor = vec4(groundCol, 1.0);
                return;
            }

            // Wet asphalt surface
            float grain = noise2(vec2(laneCoord * 18.0, wz * 4.5));
            float puddleNoise = noise2(vec2(laneCoord * 2.2, wz * 0.25));
            float wetMask = smoothstep(0.32, 0.78, puddleNoise) * uWetness;

            vec3 asphalt = vec3(0.032, 0.038, 0.058) + vec3(0.018) * grain;
            // Subtle rumble strip shoulder
            float curb = smoothstep(0.97, 0.995, absLane) * smoothstep(1.08, 1.05, absLane);
            float curbStripe = step(0.5, fract(wz * 0.55));
            vec3 curbCol = mix(uAccentColor, uSecondaryColor, curbStripe);
            asphalt = mix(asphalt, curbCol * 1.35, curb);

            // Outer neon edge glow spilling onto asphalt
            float edgeGlow = exp(-abs(absLane - 1.0) * 10.0);
            asphalt += mix(uAccentColor, uSecondaryColor, 0.4) * edgeGlow * (0.45 + 0.35 * wetMask);

            // 4-lane dashed markings (lanes at -0.5, 0.0, +0.5)
            float dash = smoothstep(0.28, 0.22, abs(fract(wz * 0.32) - 0.5));
            float centerLine = smoothstep(0.024, 0.008, abs(laneCoord)) * dash;
            float sideLineL = smoothstep(0.020, 0.007, abs(laneCoord + 0.50)) * dash;
            float sideLineR = smoothstep(0.020, 0.007, abs(laneCoord - 0.50)) * dash;
            asphalt += uAccentColor * centerLine * 0.85;
            asphalt += vec3(0.75, 0.85, 1.0) * (sideLineL + sideLineR) * 0.50;

            // Wet reflections of sky, sun, and passing neon arches
            vec2 reflUv = vec2(centered.x + (puddleNoise - 0.5) * 0.06, abs(centered.y) * 0.75);
            vec3 skyRefl = renderSky(reflUv, horizonY);
            float fresnel = mix(0.18, 0.68, smoothstep(0.45, 0.02, persp)) * (0.25 + 0.75 * wetMask);
            asphalt += skyRefl * fresnel;

            // Overhead rhythmic light reflection bands on wet asphalt
            float archBand = smoothstep(0.16, 0.0, abs(fract(wz * 0.14) - 0.5));
            asphalt += mix(uAccentColor, uSecondaryColor, 0.5) * archBand * (0.14 + 0.40 * wetMask);

            // Player twin headlight cones projecting onto wet road ahead
            float headZ = smoothstep(2.0, 6.5, zDist) * smoothstep(28.0, 5.5, zDist);
            float dxL = abs(laneCoord - (uPlayerX - 0.12));
            float dxR = abs(laneCoord - (uPlayerX + 0.12));
            float coneSpread = 0.09 + (zDist - 4.0) * 0.022;
            float beamL = exp(-(dxL * dxL) / (coneSpread * coneSpread));
            float beamR = exp(-(dxR * dxR) / (coneSpread * coneSpread));
            vec3 headlightCol = vec3(0.85, 0.96, 1.0) * (beamL + beamR) * headZ * (0.35 + 0.45 * wetMask);
            asphalt += headlightCol;

            // Player underglow bleed near car
            float underZ = smoothstep(6.2, 3.6, zDist);
            float underX = exp(-abs(laneCoord - uPlayerX) * 4.5);
            asphalt += uUnderglowColor * underZ * underX * (0.45 + 0.45 * uNitro);

            // Distance horizon fog
            float fog = smoothstep(18.0, 58.0, zDist);
            vec3 fogCol = uSecondaryColor * 0.25 + uAccentColor * 0.12;
            asphalt = mix(asphalt, fogCol, fog);

            gl_FragColor = vec4(asphalt, 1.0);
        }
    """

    const val ENTITY_QUAD_VERTEX = """
        attribute vec2 aLocalPos;
        varying vec2 vLocal;

        uniform vec2 uCenterUv;
        uniform vec2 uSizeUv;
        uniform float uHorizonY;
        uniform float uAspectFactorX;
        uniform float uCameraRoll;
        uniform float uBankAngle;

        vec2 rotate2D(vec2 p, float angle) {
            float s = sin(angle);
            float c = cos(angle);
            return vec2(p.x * c - p.y * s, p.x * s + p.y * c);
        }

        void main() {
            vLocal = aLocalPos;
            vec2 localOffset = rotate2D(aLocalPos * uSizeUv, uBankAngle);
            vec2 pos = uCenterUv + localOffset;

            // Apply matching camera roll around (0.5, uHorizonY)
            vec2 rel = pos - vec2(0.5, uHorizonY);
            rel.x *= uAspectFactorX;
            rel = rotate2D(rel, -uCameraRoll);
            rel.x /= uAspectFactorX;
            pos = rel + vec2(0.5, uHorizonY);

            vec2 ndc = pos * 2.0 - 1.0;
            gl_Position = vec4(ndc, 0.0, 1.0);
        }
    """

    const val PLAYER_CAR_FRAGMENT = """
        precision highp float;
        varying vec2 vLocal;

        uniform float uTime;
        uniform float uSteer;
        uniform float uNitro;
        uniform float uBraking;
        uniform float uShield;
        uniform float uDrift;
        uniform vec3 uCarColor;
        uniform vec3 uUnderglowColor;

        float sdRoundedBox(vec2 p, vec2 b, float r) {
            vec2 q = abs(p) - b + r;
            return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
        }

        void main() {
            vec2 p = vLocal;
            float ax = abs(p.x);

            // Soft contact shadow + neon underglow on wet road underneath
            float underDist = sdRoundedBox(p - vec2(0.0, -0.24), vec2(0.58, 0.20), 0.12);
            float shadow = exp(-max(underDist, 0.0) * 6.5) * 0.85;
            float pulse = 0.82 + 0.18 * sin(uTime * 6.0);
            vec3 col = vec3(0.0);
            float alpha = 0.0;

            // Underglow pool
            float glowPool = exp(-max(underDist, 0.0) * 5.2) * pulse * (0.7 + 0.45 * uNitro);
            col += uUnderglowColor * glowPool;
            alpha = max(alpha, clamp(shadow * 0.75 + glowPool * 0.65, 0.0, 1.0));

            // Rear wheels
            float wheelX = smoothstep(0.05, 0.0, abs(ax - 0.48) - 0.09);
            float wheelY = smoothstep(0.04, 0.0, abs(p.y + 0.22) - 0.14);
            float wheels = wheelX * wheelY;
            if (wheels > 0.01) {
                col = mix(col, vec3(0.04, 0.05, 0.07), wheels);
                alpha = max(alpha, wheels);
            }

            // Wide aerodynamic chassis silhouette (rear view)
            float lowerBody = sdRoundedBox(p - vec2(0.0, -0.06), vec2(0.52 - max(p.y, 0.0) * 0.15, 0.20), 0.07);
            float cabin = sdRoundedBox(p - vec2(0.0, 0.15), vec2(0.31 - max(p.y - 0.15, 0.0) * 0.28, 0.13), 0.05);
            float bodyMask = smoothstep(0.025, -0.01, min(lowerBody, cabin));

            if (bodyMask > 0.01) {
                // Metallic clearcoat shading + Fresnel highlight
                float fresnel = pow(clamp(abs(p.x) * 1.45 + max(p.y, 0.0) * 0.9, 0.0, 1.0), 2.2);
                float specSweep = exp(-pow((p.x - sin(uTime * 1.8) * 0.35 - uSteer * 0.25) * 4.5, 2.0));
                vec3 metallic = uCarColor * (0.48 + 0.65 * fresnel) + vec3(0.85, 0.95, 1.0) * specSweep * 0.42;

                // Rear tinted glass window
                float glassSdf = sdRoundedBox(p - vec2(0.0, 0.16), vec2(0.24 - max(p.y - 0.16, 0.0) * 0.22, 0.085), 0.03);
                float glassMask = smoothstep(0.015, -0.008, glassSdf);
                vec3 glassCol = mix(vec3(0.03, 0.05, 0.11), uUnderglowColor * 0.5 + vec3(0.3, 0.5, 0.8), smoothstep(-0.05, 0.22, p.y));
                metallic = mix(metallic, glassCol, glassMask);

                // Rear diffuser dark cutout
                float diffSdf = sdRoundedBox(p - vec2(0.0, -0.20), vec2(0.30, 0.06), 0.02);
                float diffMask = smoothstep(0.01, -0.01, diffSdf);
                metallic = mix(metallic, vec3(0.05, 0.06, 0.09), diffMask);

                // GT Rear Wing Spoiler
                float wingBar = smoothstep(0.015, -0.005, sdRoundedBox(p - vec2(0.0, 0.29), vec2(0.52, 0.026), 0.01));
                float wingStrut = smoothstep(0.01, -0.005, sdRoundedBox(vec2(abs(p.x) - 0.24, p.y - 0.23), vec2(0.025, 0.06), 0.005));
                float wingMask = max(wingBar, wingStrut);
                metallic = mix(metallic, uCarColor * 0.35 + vec3(0.12), wingMask);

                col = mix(col, metallic, bodyMask);
                alpha = max(alpha, bodyMask);
            }

            // Twin LED Taillights (crimson glow, intense when braking)
            float tlLeft = sdRoundedBox(p - vec2(-0.33, -0.03), vec2(0.11, 0.032), 0.012);
            float tlRight = sdRoundedBox(p - vec2(0.33, -0.03), vec2(0.11, 0.032), 0.012);
            float tlSdf = min(tlLeft, tlRight);
            float tlCore = smoothstep(0.012, -0.005, tlSdf);
            float tlBloom = exp(-max(tlSdf, 0.0) * 14.0);
            float brakeBoost = 1.0 + uBraking * 1.4;
            vec3 tlCol = vec3(1.0, 0.08, 0.22) * brakeBoost;
            col += tlCol * (tlCore * 1.3 + tlBloom * 0.65);
            alpha = max(alpha, clamp(tlCore + tlBloom * 0.5, 0.0, 1.0));

            // Twin Nitro Plasma Exhaust Flames
            if (uNitro > 0.02) {
                float exL = length(vec2((p.x + 0.16) * 2.2, (p.y + 0.36) * 0.75));
                float exR = length(vec2((p.x - 0.16) * 2.2, (p.y + 0.36) * 0.75));
                float flicker = 0.85 + 0.25 * sin(uTime * 48.0 + p.y * 20.0);
                float flame = (exp(-exL * 6.5 / flicker) + exp(-exR * 6.5 / flicker)) * step(p.y, -0.15) * uNitro;
                vec3 plasma = mix(vec3(0.0, 0.85, 1.0), vec3(1.0, 0.95, 1.0), clamp(flame * 1.2, 0.0, 1.0));
                col += plasma * flame * 1.8;
                alpha = max(alpha, clamp(flame * 0.9, 0.0, 1.0));
            }

            // Drift Sparks from rear tires
            if (uDrift > 0.15) {
                float spL = exp(-length(p - vec2(-0.46, -0.28 + 0.08 * sin(uTime * 40.0))) * 14.0);
                float spR = exp(-length(p - vec2(0.46, -0.28 + 0.08 * cos(uTime * 43.0))) * 14.0);
                float spark = (spL + spR) * uDrift;
                col += vec3(1.0, 0.72, 0.15) * spark * 1.5;
                alpha = max(alpha, clamp(spark, 0.0, 1.0));
            }

            // Energy Shield Fresnel Barrier
            if (uShield > 0.01) {
                float dBubble = length(p * vec2(0.95, 1.35));
                float rim = smoothstep(0.45, 0.68, dBubble) * smoothstep(0.74, 0.66, dBubble);
                float hexWave = 0.7 + 0.3 * sin(p.y * 28.0 - uTime * 8.0);
                vec3 shieldCol = vec3(0.0, 1.0, 0.75) * (rim * 1.4 + smoothstep(0.72, 0.0, dBubble) * 0.18) * hexWave * uShield;
                col += shieldCol;
                alpha = max(alpha, clamp(rim * uShield * 0.9, 0.0, 1.0));
            }

            gl_FragColor = vec4(col, alpha);
        }
    """

    const val TRAFFIC_CAR_FRAGMENT = """
        precision highp float;
        varying vec2 vLocal;

        uniform float uTime;
        uniform vec3 uCarColor;
        uniform float uVehicleType; // 0=sedan, 1=sport, 2=truck, 3=police
        uniform float uFog;

        float sdRoundedBox(vec2 p, vec2 b, float r) {
            vec2 q = abs(p) - b + r;
            return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
        }

        void main() {
            vec2 p = vLocal;
            float ax = abs(p.x);
            vec3 col = vec3(0.0);
            float alpha = 0.0;

            // Shadow + taillight reflection under car
            float sh = exp(-max(sdRoundedBox(p - vec2(0.0, -0.25), vec2(0.56, 0.18), 0.10), 0.0) * 6.0);
            col += vec3(0.8, 0.05, 0.12) * sh * 0.25;
            alpha = max(alpha, sh * 0.75);

            // Wheels
            float wheels = smoothstep(0.04, 0.0, abs(ax - 0.45) - 0.08) * smoothstep(0.04, 0.0, abs(p.y + 0.22) - 0.12);
            col = mix(col, vec3(0.03, 0.04, 0.06), wheels);
            alpha = max(alpha, wheels);

            float isTruck = step(1.5, uVehicleType) * step(uVehicleType, 2.5);
            float isPolice = step(2.5, uVehicleType);

            float bodyH = mix(0.20, 0.34, isTruck);
            float bodySdf = sdRoundedBox(p - vec2(0.0, mix(-0.04, 0.05, isTruck)), vec2(0.49, bodyH), 0.06);
            float cabSdf = sdRoundedBox(p - vec2(0.0, 0.18), vec2(0.32, 0.13), 0.05);
            float sdf = mix(min(bodySdf, cabSdf), bodySdf, isTruck);
            float mask = smoothstep(0.025, -0.01, sdf);

            if (mask > 0.01) {
                float fresnel = pow(clamp(ax * 1.4 + max(p.y, 0.0) * 0.8, 0.0, 1.0), 2.0);
                vec3 baseCol = mix(uCarColor, vec3(0.12, 0.15, 0.24), isPolice * step(0.0, p.y - 0.02));
                vec3 bodyCol = baseCol * (0.45 + 0.65 * fresnel);

                // Rear window
                float winSdf = sdRoundedBox(p - vec2(0.0, mix(0.17, 0.22, isTruck)), vec2(0.26, 0.08), 0.025);
                float winMask = smoothstep(0.015, -0.005, winSdf) * (1.0 - isTruck * 0.8);
                bodyCol = mix(bodyCol, vec3(0.04, 0.07, 0.14), winMask);

                col = mix(col, bodyCol, mask);
                alpha = max(alpha, mask);
            }

            // Glowing red taillights
            float tl = min(
                sdRoundedBox(p - vec2(-0.32, -0.05), vec2(0.10, 0.032), 0.01),
                sdRoundedBox(p - vec2(0.32, -0.05), vec2(0.10, 0.032), 0.01)
            );
            float tlCore = smoothstep(0.01, -0.005, tl);
            float tlGlow = exp(-max(tl, 0.0) * 12.0);
            col += vec3(1.0, 0.06, 0.16) * (tlCore * 1.4 + tlGlow * 0.65);
            alpha = max(alpha, clamp(tlCore + tlGlow * 0.45, 0.0, 1.0));

            // Police strobing red/blue roof lightbar
            if (isPolice > 0.5) {
                float phase = step(0.0, sin(uTime * 16.0));
                float barL = exp(-length((p - vec2(-0.14, 0.34)) * vec2(1.4, 2.2)) * 9.0);
                float barR = exp(-length((p - vec2(0.14, 0.34)) * vec2(1.4, 2.2)) * 9.0);
                vec3 sirenCol = vec3(1.0, 0.1, 0.2) * barL * phase + vec3(0.1, 0.55, 1.0) * barR * (1.0 - phase);
                col += sirenCol * 1.8;
                alpha = max(alpha, clamp((barL + barR) * 0.9, 0.0, 1.0));
            }

            // Distance fog blend
            col = mix(col, vec3(0.08, 0.06, 0.16), uFog * 0.65);
            gl_FragColor = vec4(col, alpha);
        }
    """

    const val PICKUP_FRAGMENT = """
        precision highp float;
        varying vec2 vLocal;

        uniform float uTime;
        uniform float uPickupType; // 0 = boost pad, 1 = shield orb

        void main() {
            vec2 p = vLocal;
            if (uPickupType < 0.5) {
                // Animated holographic Boost Pad chevrons
                float box = smoothstep(0.05, -0.02, max(abs(p.x) - 0.72, abs(p.y) - 0.58));
                float chevron = abs(p.x) * 0.7 + p.y;
                float scroll = fract(chevron * 2.4 - uTime * 3.8);
                float arrow = smoothstep(0.35, 0.15, abs(scroll - 0.5)) * box;
                vec3 padCol = mix(vec3(0.0, 0.95, 1.0), vec3(1.0, 0.85, 0.1), arrow);
                float a = clamp(box * 0.35 + arrow * 0.95, 0.0, 1.0);
                gl_FragColor = vec4(padCol * (0.6 + 1.1 * arrow), a);
            } else {
                // Rotating plasma Shield Orb
                float d = length(p * vec2(1.0, 1.0));
                float core = smoothstep(0.36, 0.08, d);
                float ring = smoothstep(0.045, 0.0, abs(d - (0.48 + 0.06 * sin(uTime * 6.0))));
                float halo = exp(-d * 4.5);
                vec3 orbCol = vec3(0.0, 1.0, 0.68) * (halo * 0.9 + ring * 1.4) + vec3(0.85, 1.0, 0.95) * core;
                float a = clamp(core + ring + halo * 0.7, 0.0, 1.0);
                gl_FragColor = vec4(orbCol, a);
            }
        }
    """

    const val POST_PROCESS_FRAGMENT = """
        precision highp float;
        varying vec2 vUv;

        uniform sampler2D uSceneTex;
        uniform vec2 uTexelSize;
        uniform float uTime;
        uniform float uSpeedNorm;
        uniform float uNitro;
        uniform float uBloom;
        uniform float uChromatic;
        uniform float uRain;
        uniform float uScanlines;
        uniform float uCrashFlash;

        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        vec2 rainOffset(vec2 uv) {
            if (uRain < 0.02) return vec2(0.0);
            vec2 st = uv * vec2(14.0, 7.0);
            st.y += uTime * 2.2;
            vec2 id = floor(st);
            vec2 f = fract(st) - 0.5;
            float n = hash21(id);
            f.x += (n - 0.5) * 0.45;
            float dropY = fract(uTime * (0.45 + 0.35 * n) + n * 6.28) - 0.5;
            vec2 d = vec2(f.x, (f.y - dropY) * 1.6);
            float mask = smoothstep(0.18, 0.04, length(d)) * step(0.55, n);
            return d * mask * 0.032 * uRain;
        }

        void main() {
            vec2 uv = vUv;
            vec2 dir = uv - 0.5;
            float distCenter = length(dir);

            // Screen-space raindrop lens refraction
            vec2 refractedUv = clamp(uv + rainOffset(uv), 0.002, 0.998);

            // Speed-reactive radial chromatic aberration
            float caStrength = uChromatic * (0.0025 + 0.0065 * uSpeedNorm + 0.0085 * uNitro) * distCenter;
            vec2 caShift = dir * caStrength;

            float r = texture2D(uSceneTex, clamp(refractedUv + caShift, 0.002, 0.998)).r;
            float g = texture2D(uSceneTex, refractedUv).g;
            float b = texture2D(uSceneTex, clamp(refractedUv - caShift, 0.002, 0.998)).b;
            vec3 scene = vec3(r, g, b);

            // Multi-tap Neon Bloom pass
            if (uBloom > 0.02) {
                vec3 bloomAcc = vec3(0.0);
                vec2 stepUv = uTexelSize * 3.8;
                vec3 s1 = texture2D(uSceneTex, clamp(refractedUv + vec2(stepUv.x, 0.0), 0.002, 0.998)).rgb;
                vec3 s2 = texture2D(uSceneTex, clamp(refractedUv - vec2(stepUv.x, 0.0), 0.002, 0.998)).rgb;
                vec3 s3 = texture2D(uSceneTex, clamp(refractedUv + vec2(0.0, stepUv.y), 0.002, 0.998)).rgb;
                vec3 s4 = texture2D(uSceneTex, clamp(refractedUv - vec2(0.0, stepUv.y), 0.002, 0.998)).rgb;
                vec3 s5 = texture2D(uSceneTex, clamp(refractedUv + vec2(stepUv.x, stepUv.y) * 1.4, 0.002, 0.998)).rgb;
                vec3 s6 = texture2D(uSceneTex, clamp(refractedUv - vec2(stepUv.x, stepUv.y) * 1.4, 0.002, 0.998)).rgb;
                vec3 s7 = texture2D(uSceneTex, clamp(refractedUv + vec2(stepUv.x, -stepUv.y) * 1.4, 0.002, 0.998)).rgb;
                vec3 s8 = texture2D(uSceneTex, clamp(refractedUv + vec2(-stepUv.x, stepUv.y) * 1.4, 0.002, 0.998)).rgb;

                vec3 avg = (s1 + s2 + s3 + s4 + s5 + s6 + s7 + s8) * 0.125;
                float lum = dot(avg, vec3(0.299, 0.587, 0.114));
                bloomAcc = max(avg - 0.36, 0.0) * smoothstep(0.25, 0.95, lum + 0.25);
                scene += bloomAcc * (0.85 * uBloom);
            }

            // Radial warp speed streaks at high velocity / Nitro
            float speedFx = clamp((uSpeedNorm - 0.52) * 1.8 + uNitro * 0.85, 0.0, 1.0);
            if (speedFx > 0.02) {
                float angle = atan(dir.y, dir.x);
                float streak = pow(max(sin(angle * 46.0 + uTime * 28.0) * sin(angle * 19.0 - uTime * 17.0), 0.0), 3.0);
                float radialMask = smoothstep(0.26, 0.72, distCenter);
                scene += vec3(0.45, 0.88, 1.0) * streak * radialMask * speedFx * 0.55;
            }

            // Cyber visor / CRT scanlines
            if (uScanlines > 0.02) {
                float scan = 0.88 + 0.12 * sin(uv.y * 420.0);
                scene *= mix(1.0, scan, uScanlines);
            }

            // Impact flash & subtle cinematic vignette
            scene = mix(scene, vec3(1.0, 0.12, 0.22), clamp(uCrashFlash * 0.55, 0.0, 0.65));
            float vignette = smoothstep(0.95, 0.30, distCenter);
            scene *= mix(0.65, 1.0, vignette);

            // Soft filmic shoulder compression
            scene = scene / (scene + vec3(0.45)) * 1.38;

            gl_FragColor = vec4(clamp(scene, 0.0, 1.0), 1.0);
        }
    """
}
