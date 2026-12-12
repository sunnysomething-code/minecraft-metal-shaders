// SPDX-License-Identifier: Apache-2.0
#include <metal_stdlib>
using namespace metal;

struct Box {
    packed_int3 cell;
    packed_float3 offset;
    packed_float3 size;
    uchar4 color;
};
struct BoxFrame {
    float4x4 viewProj;
    int4 cell;
    float4 offset;
    float shade[6];
    float2 light;
};
struct ProjectedBox {
    float4 position [[position]];
    float4 color;
};
// North, south, east, west, top, bottom. Corner bits represent X, Y and Z.
constant uchar corners[] = {0,2,3,1, 4,5,7,6, 1,3,7,5, 0,4,6,2, 2,6,7,3, 0,1,5,4};
constant uchar triangles[] = {0,1,2,2,3,0};
constant uchar edges[] = {0,1,1,3,3,2,2,0, 4,5,5,7,7,6,6,4, 0,4,1,5,2,6,3,7};

vertex ProjectedBox projectBox(uint id [[vertex_id]], uint instance [[instance_id]],
                               constant BoxFrame& frame [[buffer(0)]], device const Box* boxes [[buffer(27)]],
                               texture2d<float> lightmap [[texture(2)]], sampler lightSampler [[sampler(2)]]) {
    Box box = boxes[instance];
    bool wire = frame.cell.w != 0;
    uint face = id / 6;
    uint corner = wire ? edges[id] : corners[face * 4 + triangles[id % 6]];
    float3 unit = float3(corner & 1, (corner >> 1) & 1, corner >> 2);
    float3 pos = float3(int3(box.cell) - frame.cell.xyz) * 16.0 + (float3(box.offset) - frame.offset.xyz);
    float4 clip = frame.viewProj * float4(pos + unit * float3(box.size), 1);
    clip.y = -clip.y;
    float4 color = float4(box.color) / 255.0;
    if (!wire) color.rgb *= frame.shade[face] * lightmap.sample(lightSampler, frame.light, level(0)).rgb;
    return {clip, color};
}
fragment float4 boxColor(ProjectedBox in [[stage_in]]) { return in.color; }
