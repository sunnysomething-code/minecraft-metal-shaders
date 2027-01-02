// SPDX-License-Identifier: Apache-2.0
// From the repository root, compile with clang -fobjc-arc -framework Foundation -framework Metal.
#import <Foundation/Foundation.h>
#import <Metal/Metal.h>
#include <math.h>

static NSString *definition(NSString *src, NSString *start) {
	NSRange pos = [src rangeOfString:start];
	if (pos.location == NSNotFound) return nil;
	NSString *rest = [src substringFromIndex:pos.location];
	NSRange end = [rest rangeOfString:@"\n}"];
	if (end.location == NSNotFound) return nil;
	return [rest substringToIndex:NSMaxRange(end)];
}

int main(void) {
	@autoreleasepool {
		NSString *file = @"metal/src/main/resources/mcopt/shade/water.metal";
		NSString *water = [NSString stringWithContentsOfFile:file encoding:NSUTF8StringEncoding error:NULL];
		if (!water) return 2;
		NSString *hash = definition(water, @"static inline float shadeWaterHash2(");
		NSString *noise = definition(water, @"static inline float shadeFallNoise(");
		NSString *pattern = definition(water, @"static inline float shadeFallPattern(");
		if (!hash || !noise || !pattern) return 2;
		// Test both sides of the negative lattice, the last interpolated cell,
		// and integral phase offsets at the camera and clock wraps.
		NSString *src = [NSString stringWithFormat:
			@"#include <metal_stdlib>\nusing namespace metal;\n%@\n%@\n%@\n"
			@"kernel void check(device float4 *out [[buffer(0)]], uint i [[thread_position_in_grid]]) {"
			@"float2 p = (float2(i & 63u, i >> 6) - 32.0) * 0.0625;"
			@"out[i] = float4(shadeFallPattern(p), shadeFallPattern(p + float2(0, 51200)),"
			@"shadeFallPattern(p + float2(7 * 2048, 2 * 2048)), shadeFallPattern(p - float2(2048, 1024)));"
			@"}", hash, noise, pattern];
		NSError *error = nil;
		id<MTLDevice> dev = MTLCreateSystemDefaultDevice();
		id<MTLLibrary> lib = [dev newLibraryWithSource:src options:nil error:&error];
		if (!lib) { NSLog(@"%@", error); return 1; }
		id<MTLComputePipelineState> state = [dev newComputePipelineStateWithFunction:[lib newFunctionWithName:@"check"] error:&error];
		if (!state) { NSLog(@"%@", error); return 1; }
		id<MTLCommandQueue> queue = [dev newCommandQueue];
		id<MTLCommandBuffer> cb = [queue commandBuffer];
		id<MTLBuffer> result = [dev newBufferWithLength:4096 * 4 * sizeof(float) options:MTLResourceStorageModeShared];
		if (!cb || !result) return 1;
		id<MTLComputeCommandEncoder> enc = [cb computeCommandEncoder];
		[enc setComputePipelineState:state];
		[enc setBuffer:result offset:0 atIndex:0];
		[enc dispatchThreadgroups:MTLSizeMake(64, 1, 1) threadsPerThreadgroup:MTLSizeMake(64, 1, 1)];
		[enc endEncoding];
		[cb commit];
		[cb waitUntilCompleted];
		if (cb.status != MTLCommandBufferStatusCompleted) { NSLog(@"%@", cb.error); return 1; }
		float *v = result.contents;
		float lo = 1, hi = 0;
		for (int i = 0; i < 4096; i++, v += 4) {
			if (!isfinite(v[0]) || v[0] < 0 || v[0] > 1 || v[0] != v[1] || v[0] != v[2] || v[0] != v[3]) {
				fprintf(stderr, "phase mismatch at %d (%g %g %g %g)\n", i, v[0], v[1], v[2], v[3]);
				return 1;
			}
			lo = fminf(lo, v[0]);
			hi = fmaxf(hi, v[0]);
		}
		if (hi - lo < 0.25f) return 1;
		printf("4096 fall noise samples matched at all three wrap offsets, range %.4f to %.4f\n", lo, hi);
	}
	return 0;
}
