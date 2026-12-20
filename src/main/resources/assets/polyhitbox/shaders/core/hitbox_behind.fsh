#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

#ifdef DEPTH_BOUNDS_ATTACHMENT
layout (input_attachment_index = 0) uniform subpassInput DepthBoundsSampler;
#define DEPTH_BOUNDS subpassLoad(DepthBoundsSampler)
#else
uniform sampler2D DepthBoundsSampler;
#define DEPTH_BOUNDS texelFetch(DepthBoundsSampler, ivec2(gl_FragCoord.xy), 0)
#endif

layout(location = 0) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

void main() {
    if (vertexColor.a == 0.0 || gl_FragCoord.z >= DEPTH_BOUNDS.b) {
        discard;
    }
    fragColor = vertexColor * ColorModulator;
}
