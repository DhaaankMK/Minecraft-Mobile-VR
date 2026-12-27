#version 150

uniform sampler2D Sampler0;
uniform float Curve;   // 0 = sem curva
uniform float Aspect;  // largura / altura do olho
uniform float Border;  // 0 = sem borda preta
uniform float Round;   // 1 = circulo, 0 = retangulo arredondado

uniform float Vivid;   // 0 = cores originais
uniform float Sharp;   // 0 = sem realce

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 p = texCoord * 2.0 - 1.0;
    float a = max(Aspect, 1.0);
    float b = max(1.0 / Aspect, 1.0);
    vec2 q = p * vec2(a, b);
    float r2 = dot(q, q) / (a * a + b * b);
    // pre-correcao de barril; as bordas laterais continuam encostando na borda da textura
    float f = (1.0 + Curve * r2) / (1.0 + Curve * (a * a / (a * a + b * b)));
    vec2 uv = 0.5 + 0.5 * p * f;

    vec3 color = vec3(0.0);
    if (uv.x >= 0.0 && uv.x <= 1.0 && uv.y >= 0.0 && uv.y <= 1.0) {
        // 4 amostras por pixel (menos serrilhado) e um leve realce de nitidez
        vec2 d = fwidth(uv) * 0.25;
        color = 0.25 * (texture(Sampler0, uv + vec2(-d.x, -d.y)).rgb
                + texture(Sampler0, uv + vec2(d.x, -d.y)).rgb
                + texture(Sampler0, uv + vec2(-d.x, d.y)).rgb
                + texture(Sampler0, uv + vec2(d.x, d.y)).rgb);
        vec2 o = d * 4.0;
        vec3 around = 0.25 * (texture(Sampler0, uv + vec2(o.x, 0.0)).rgb
                + texture(Sampler0, uv - vec2(o.x, 0.0)).rgb
                + texture(Sampler0, uv + vec2(0.0, o.y)).rgb
                + texture(Sampler0, uv - vec2(0.0, o.y)).rgb);
        color = clamp(color + (color - around) * Sharp * 0.5, 0.0, 1.0);

        // cores vivas: reforca mais o que esta apagado, sem estourar o que ja e forte
        float hi = max(color.r, max(color.g, color.b));
        float lo = min(color.r, min(color.g, color.b));
        float luma = dot(color, vec3(0.2126, 0.7152, 0.0722));
        color = mix(vec3(luma), color, 1.0 + Vivid * 0.6 * (1.0 - (hi - lo)));
        color = clamp((color - 0.5) * (1.0 + Vivid * 0.12) + 0.5, 0.0, 1.0);
    }

    float edge = Round > 0.5
            ? length(p * vec2(a, b))
            : pow(pow(abs(p.x), 5.0) + pow(abs(p.y), 5.0), 0.2);
    color *= 1.0 - Border * smoothstep(0.96, 1.02, edge);
    fragColor = vec4(color, 1.0);
}
