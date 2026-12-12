// SPDX-License-Identifier: Apache-2.0
// Metal implementation of DH 3.4's vanilla fade. Both sampled depths are reversed [0,1],
// but their clip planes differ. Reconstruct each with the inverse used to draw that view.
struct DhNearIn { float2 uv [[user(locn0)]]; };
struct DhNearParams {
	float start, end, maxHeight;
	uint lodOnly;
	float4x4 lodInverse;
};

fragment float4 main0(DhNearIn in [[stage_in]], float4 pixel [[position]], float4 scene [[color(0)]],
                      constant DhNearParams &u [[buffer(0)]], constant ShadeFrame &sf [[buffer(16)]],
                      constant ShadeLook &sl [[buffer(17)]], texture2d<float> lod [[texture(0)]],
                      depth2d<float> lodDepth [[texture(1)]], depth2d<float> nearDepth [[texture(2)]]) {
	uint2 xy = uint2(pixel.xy);
	float z = nearDepth.read(xy);
	if (z <= 0.0 && !u.lodOnly) discard_fragment();
	float2 ndc = in.uv * 2.0 - 1.0;
	float weight = 1.0;
	if (!u.lodOnly) {
		float4 p = sf.invViewProj * float4(ndc, z, 1.0);
		float distance = length(p.xyz / p.w);
		if (distance <= u.start) discard_fragment();
		weight = smoothstep(u.start, u.end, distance);
	}
	float4 c = lod.read(xy);
	if (c.a <= 0.0) discard_fragment();
	if (!u.lodOnly) {
		float4 q = u.lodInverse * float4(ndc, lodDepth.read(xy), 1.0);
		if (q.y / q.w > u.maxHeight) discard_fragment();
	}
#ifdef MCOPT_HDR
	c.rgb = shadeLdrToHdr(c.rgb, sl);
#endif
	return float4(mix(scene.rgb, c.rgb, weight * saturate(c.a)), scene.a);
}
