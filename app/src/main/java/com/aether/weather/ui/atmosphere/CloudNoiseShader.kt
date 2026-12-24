package com.aether.weather.ui.atmosphere

import android.graphics.RuntimeShader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ShaderBrush

/**
 * AGSL cloud field: layered value noise, wind advection, density threshold
 * from forecast cover, and lighting from the sun or moon.
 */
internal const val CLOUD_NOISE_AGSL = """
uniform float2 resolution;
uniform float time;
uniform float wind;
uniform float cover;
uniform float lightX;
uniform float lightY;
uniform float night;
uniform float heavy;
uniform float3 body;
uniform float3 lit;
uniform float3 shade;
uniform float3 haze;

float hash(float2 p) {
    float3 p3 = fract(float3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float valueNoise(float2 p) {
    float2 i = floor(p);
    float2 f = fract(p);
    float2 u = f * f * (3.0 - 2.0 * f);
    float a = hash(i);
    float b = hash(i + float2(1.0, 0.0));
    float c = hash(i + float2(0.0, 1.0));
    float d = hash(i + float2(1.0, 1.0));
    return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
}

float fbm(float2 p) {
    float v = 0.0;
    float a = 0.5;
    for (int i = 0; i < 5; i++) {
        v += a * valueNoise(p);
        p = p * 2.03 + float2(17.1, 9.7);
        a *= 0.5;
    }
    return v;
}

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / resolution;
    float2 aspect = float2(resolution.x / resolution.y, 1.0);

    // Three drifting layers. Far is slower and lower-frequency.
    float2 farP = uv * aspect * float2(2.4, 3.1) + float2(-time * wind * 0.035, 0.15);
    float2 midP = uv * aspect * float2(3.6, 4.4) + float2(-time * wind * 0.070, 1.7);
    float2 nearP = uv * aspect * float2(5.1, 6.0) + float2(-time * wind * 0.115, 3.4);

    float farN = fbm(farP);
    float midN = fbm(midP);
    float nearN = fbm(nearP);
    float density = farN * 0.34 + midN * 0.38 + nearN * 0.28;
    // Stretch the noise so cloud cores are solid and gaps stay open.
    density = smoothstep(0.34, 0.70, density);

    // Clouds sit in the sky band and thin toward the very top and the lower UI.
    float band = smoothstep(0.00, 0.10, uv.y) * (1.0 - smoothstep(0.78, 1.0, uv.y));
    density *= mix(0.72, 1.0, band);

    // Forecast cover lowers the threshold so more of the field becomes cloud.
    float threshold = mix(0.62, 0.28, clamp(cover, 0.0, 1.0));
    float edge = mix(0.14, 0.09, cover);
    float mask = smoothstep(threshold, threshold + edge, density);
    if (mask < 0.01) {
        return half4(0.0);
    }

    // Light from the sun or moon: sample density toward the light.
    float2 light = float2(lightX, lightY);
    float2 toLight = normalize(light - uv + float2(0.0001, 0.0001));
    float toward = fbm((uv + toLight * 0.045) * aspect * float2(3.6, 4.4) + float2(-time * wind * 0.070, 1.7));
    toward = smoothstep(0.34, 0.70, toward);
    float litFace = clamp((toward - density) * 3.2 + 0.48, 0.0, 1.0);

    // Underside and thicker cores stay darker.
    float below = fbm((uv + float2(0.0, 0.035)) * aspect * float2(3.6, 4.4) + float2(-time * wind * 0.070, 1.7));
    below = smoothstep(0.34, 0.70, below);
    float belly = clamp((below - density) * 3.4, 0.0, 1.0);
    float thick = smoothstep(threshold + edge, threshold + edge + 0.22, density);

    float contrast = mix(1.0, 0.62, heavy);
    contrast = mix(contrast, contrast * 0.78, night);
    float3 col = mix(shade, body, clamp(litFace * contrast + 0.12, 0.0, 1.0));
    col = mix(col, lit, litFace * 0.70 * contrast);
    col = mix(col, shade, belly * 0.70 * contrast + thick * 0.28);

    // Far / low cloud pales into the horizon.
    float horizon = smoothstep(0.48, 0.98, uv.y);
    col = mix(col, haze, horizon * 0.32 + (1.0 - nearN) * 0.06);

    float alpha = mask * mix(0.96, 0.70, horizon) * mix(0.88, 1.0, cover);
    alpha *= mix(1.0, 0.90, night);
    // Premultiplied output for the Compose canvas.
    return half4(col * alpha, alpha);
}
"""

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class CloudShaderBrush {
    private val shader = RuntimeShader(CLOUD_NOISE_AGSL)
    val brush = ShaderBrush(shader)

    fun update(
        width: Float,
        height: Float,
        time: Float,
        wind: Float,
        cover: Float,
        lightX: Float,
        lightY: Float,
        night: Boolean,
        heavy: Boolean,
        body: FloatArray,
        lit: FloatArray,
        shade: FloatArray,
        haze: FloatArray
    ) {
        shader.setFloatUniform("resolution", width, height)
        shader.setFloatUniform("time", time)
        shader.setFloatUniform("wind", wind)
        shader.setFloatUniform("cover", cover)
        shader.setFloatUniform("lightX", lightX)
        shader.setFloatUniform("lightY", lightY)
        shader.setFloatUniform("night", if (night) 1f else 0f)
        shader.setFloatUniform("heavy", if (heavy) 1f else 0f)
        shader.setFloatUniform("body", body[0], body[1], body[2])
        shader.setFloatUniform("lit", lit[0], lit[1], lit[2])
        shader.setFloatUniform("shade", shade[0], shade[1], shade[2])
        shader.setFloatUniform("haze", haze[0], haze[1], haze[2])
    }
}
