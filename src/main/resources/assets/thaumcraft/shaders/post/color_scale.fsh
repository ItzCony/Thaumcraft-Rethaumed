#version 330

// 1.12 color_convolve2 (and color_convolve, with a scale of 1) without the colour matrix, which nothing changed
uniform sampler2D InSampler;

in vec2 texCoord;

layout(std140) uniform ColorConfig {
    vec3 ColorScale;
    float Saturation;
};

const vec3 Gray = vec3(0.3, 0.59, 0.11);

out vec4 fragColor;

void main() {
    vec4 InTexel = texture(InSampler, texCoord);
    vec3 OutColor = InTexel.rgb * ColorScale;
    float Luma = dot(OutColor, Gray);
    OutColor = (OutColor - Luma) * Saturation + Luma;
    fragColor = vec4(OutColor, InTexel.a);
}
