// SPDX-License-Identifier: Apache-2.0
// Standalone probe. Use the actual compact decoder from the renderer's MSL.
#import <Foundation/Foundation.h>
#import <Metal/Metal.h>

int main(int argc, const char *argv[]) {
	@autoreleasepool {
		if (argc != 2 && argc != 3) return 2;
		NSError *error = nil;
		NSString *source = [NSString stringWithContentsOfFile:@(argv[1]) encoding:NSUTF8StringEncoding error:&error];
		if (!source) { NSLog(@"%@", error); return 1; }
		NSRange start = [source rangeOfString:@"static float ownPosCode("];
		if (start.location == NSNotFound) return 1;
		NSString *tail = [source substringFromIndex:start.location];
		NSRange end = [tail rangeOfString:@"\n}"];
		if (end.location == NSNotFound) return 1;
		NSString *msl = [NSString stringWithFormat:@"#include <metal_stdlib>\nusing namespace metal;\n%@\n"
			@"kernel void verify(device const float *in [[buffer(0)]], device float *out [[buffer(1)]],"
			@" uint i [[thread_position_in_grid]]) { out[i] = ownPosCode(in, i); }",
			[tail substringToIndex:NSMaxRange(end)]];
		id<MTLDevice> device = MTLCreateSystemDefaultDevice();
		id<MTLLibrary> lib = [device newLibraryWithSource:msl options:nil error:&error];
		if (!lib) { NSLog(@"%@", error); return 1; }
		id<MTLComputePipelineState> pipeline = [device newComputePipelineStateWithFunction:
			[lib newFunctionWithName:@"verify"] error:&error];
		if (!pipeline) { NSLog(@"%@", error); return 1; }
		const unsigned base = 18 * 2048, count = 65536;
		id<MTLBuffer> in = [device newBufferWithLength:(count - base) * 4 options:MTLResourceStorageModeShared];
		id<MTLBuffer> out = [device newBufferWithLength:count * 4 options:MTLResourceStorageModeShared];
		if (!in || !out) return 1;
		float *table = in.contents;
		NSData *snapshots = argc == 3 ? [NSData dataWithContentsOfFile:@(argv[2])] : nil;
		const unsigned stride = 2 * count - base;
		if (argc == 3 && snapshots.length != 5 * stride * sizeof(float)) return 2;
		const unsigned passes = snapshots ? 5 : 1;
		id<MTLCommandQueue> queue = [device newCommandQueue];
		for (unsigned pass = 0; pass < passes; ++pass) {
			const float *reference = NULL;
			if (snapshots) {
				const float *input = (const float *)snapshots.bytes + pass * stride;
				memcpy(table, input, in.length);
				reference = input + count - base;
			} else {
				for (unsigned i = 0; i < count - base; ++i) table[i] = (i * 2 + 1) / 65536.f;
			}
			memset(out.contents, 0xff, out.length);
			id<MTLCommandBuffer> cmd = [queue commandBuffer];
			id<MTLComputeCommandEncoder> encoder = [cmd computeCommandEncoder];
			[encoder setComputePipelineState:pipeline];
			[encoder setBuffer:in offset:0 atIndex:0];
			[encoder setBuffer:out offset:0 atIndex:1];
			[encoder dispatchThreads:MTLSizeMake(count, 1, 1) threadsPerThreadgroup:MTLSizeMake(64, 1, 1)];
			[encoder endEncoding];
			[cmd commit];
			[cmd waitUntilCompleted];
			if (cmd.status != MTLCommandBufferStatusCompleted) { NSLog(@"%@", cmd.error); return 1; }
			for (unsigned i = 0; i < count; ++i) {
				float expected = reference ? reference[i] : (i < base ? i / 2048.f - 1.f : table[i - base]);
				if (((float *)out.contents)[i] != expected) { NSLog(@"Position mismatch at %u", i); return 1; }
			}
		}
		NSLog(@"%@ decoded all %u compact position codes in %u passes", device.name, count, passes);
	}
	return 0;
}
