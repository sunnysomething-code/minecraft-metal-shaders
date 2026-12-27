// DH composites colour without overwriting Minecraft depth. Use the same
// reversed depth and inverse as dh_vanilla_fade for the volume and its
// bilateral resolve. The alpha already includes the horizontal far fade.
static inline float shadeLodDistance(float2 uv, float nearDist, float4 fade, constant float4x4 &inverse,
                                    texture2d<half> color, depth2d<float> depth, thread float &sky, thread float &lodWeight) {
	lodWeight = 0.0;
	if (fade.y <= 0.0 || nearDist <= fade.x) return nearDist;
	uint2 size = uint2(depth.get_width(), depth.get_height());
	uint2 px = min(uint2(saturate(uv) * float2(size)), size - 1u);
	float weight = saturate(float(color.read(px).a));
	if (weight <= 0.0) return nearDist;
	float z = depth.read(px);
	if (z <= 0.0) return nearDist;
	float4 q = inverse * float4(uv * 2.0 - 1.0, z, 1.0);
	if (abs(q.w) < 1e-7) return nearDist;
	float3 pos = q.xyz / q.w;
	if (sky == 0.0 && fade.x >= 0.0) {
		if (pos.y > fade.z) return nearDist;
		weight *= smoothstep(fade.x, fade.y, nearDist);
	}
	float distance = length(pos);
	if (!(distance > 0.0 && distance < 9000.0)) return nearDist;
	lodWeight = weight;
	if (sky == 0.0) return mix(nearDist, distance, weight);
	// Never interpolate a surface distance with the sky sentinel.
	sky *= 1.0 - weight;
	return distance;
}
