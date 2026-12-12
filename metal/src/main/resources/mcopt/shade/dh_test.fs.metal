// SPDX-License-Identifier: Apache-2.0
// DH's diagnostic RGB triangle, evaluated in the existing fullscreen pass.
struct DhTestIn { float2 uv [[user(locn0)]]; };
fragment float4 main0(DhTestIn in [[stage_in]], constant ShadeLook &sl [[buffer(17)]]) {
	float2 p = in.uv * 2.0 - 1.0;
	float blue = p.y + 0.5;
	float green = p.x + (1.0 - blue) * 0.5;
	float3 rgb = float3(1.0 - green - blue, green, blue);
	if (any(rgb < 0.0)) discard_fragment();
#ifdef MCOPT_HDR
	rgb = shadeLdrToHdr(rgb, sl);
#endif
	return float4(rgb, 1.0);
}
