// SPDX-License-Identifier: Apache-2.0
#include <metal_stdlib>
using namespace metal;

struct RigidInstance {
	float4x4 model;
	float3x3 normal;
	uint colour, overlay, light, reserved;
};

// Input and probe output are nine packed words. The live vertex stage would
// consume the results here, without a writeback, completion wait or readback.
struct MeshVertex {
	packed_float3 position;
	uint colour;
	packed_float2 uv;
	uint overlay, light, normal;
};
static_assert(sizeof(MeshVertex) == 36);
static_assert(sizeof(RigidInstance) == 128);

static inline uint modulate(uint a, uint b) {
	uint4 shifts(0, 8, 16, 24);
	uint4 x = (uint4(a) >> shifts) & 255u, y = (uint4(b) >> shifts) & 255u;
	return as_type<uint>(uchar4((x * y + 255u) >> 8u));
}

vertex void replay(uint i [[vertex_id]], uint j [[instance_id]],
                   device const MeshVertex *mesh [[buffer(0)]],
                   device const RigidInstance *instances [[buffer(1)]],
                   device MeshVertex *result [[buffer(2)]],
                   constant uint &count [[buffer(3)]]) {
	MeshVertex v = mesh[i];
	RigidInstance inst = instances[j];
	float3 p = inst.model[0].xyz * v.position.x + inst.model[1].xyz * v.position.y
	         + inst.model[2].xyz * v.position.z + inst.model[3].xyz;
	v.position = packed_float3(p);
	float3 n = float3(as_type<char4>(v.normal).xyz) / 127.0;
	n = clamp(inst.normal * n, -1.0, 1.0);
	v.normal = as_type<uint>(char4(char3(n * 127.0), 0));
	v.colour = modulate(v.colour, inst.colour);
	if (inst.overlay != 0xffffffffu) v.overlay = inst.overlay;
	v.light = as_type<uint>(max(as_type<ushort2>(v.light), as_type<ushort2>(inst.light)));
	result[j * count + i] = v;
}
