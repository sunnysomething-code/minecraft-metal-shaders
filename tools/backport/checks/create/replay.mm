// SPDX-License-Identifier: Apache-2.0
// Offline, isolated Metal vertex parity test. Never load this from the game.
#import <Foundation/Foundation.h>
#import <Metal/Metal.h>
#include <algorithm>
#include <array>
#include <cmath>
#include <cstdio>
#include <cstring>
#include <map>
#include <vector>

using Word = uint32_t;
using Words = std::vector<Word>;

static void require(bool ok, const char *why) {
	if (!ok) { fprintf(stderr, "%s\n", why); exit(2); }
}

struct Batch {
	Word count = 0;
	Words mesh, instances, reference;
};

static bool replay(const char *path, id<MTLDevice> device, id<MTLRenderPipelineState> pipeline) {
	NSData *input = [NSData dataWithContentsOfFile:@(path) options:NSDataReadingMappedIfSafe error:nil];
	require(input.length && input.length <= 12 * 1024 * 1024 && !(input.length % 4), "Empty or invalid snapshot");
	auto cursor = static_cast<const Word *>(input.bytes);
	auto end = cursor + input.length / 4;
	auto take = [&](size_t count) {
		require(count <= size_t(end - cursor), "Truncated snapshot");
		auto start = cursor;
		cursor += count;
		return start;
	};
	std::map<Word, Batch> batches;
	size_t vertices = 0, draws = 0, meshBytes = 0, written = 0;
	while (cursor != end) {
		auto head = take(4);
		auto &b = batches[head[0]];
		Word n = head[1], stride = head[2] / 4;
		require(n && !(n % 4) && n <= 4096 && (head[2] == 32 || head[2] == 36), "Unsupported vertex layout");
		require(head[3] == Word(b.mesh.empty()) && (!b.count || b.count == n), "Inconsistent template reference");
		b.count = n;
		auto instance = take(32);
		b.instances.insert(b.instances.end(), instance, instance + 32);
		if (head[3]) {
			auto mesh = take(n * 9);
			b.mesh.assign(mesh, mesh + n * 9);
			meshBytes += n * 36;
		}
		auto ref = take(n * stride);
		for (Word i = 0; i < n; i++, ref += stride) {
			b.reference.insert(b.reference.end(), ref, ref + 6);
			b.reference.push_back(stride == 9 ? ref[6] : UINT32_MAX);
			b.reference.insert(b.reference.end(), ref + stride - 2, ref + stride);
		}
		written += n * head[2];
		vertices += n;
		draws++;
	}
	id<MTLCommandQueue> queue = [device newCommandQueue];
	id<MTLCommandBuffer> cmd = [queue commandBuffer];
	auto desc = [MTLRenderPassDescriptor renderPassDescriptor];
	desc.renderTargetWidth = desc.renderTargetHeight = 1;
	desc.defaultRasterSampleCount = 1;
	id<MTLRenderCommandEncoder> enc = [cmd renderCommandEncoderWithDescriptor:desc];
	[enc setRenderPipelineState:pipeline];
	id<MTLBuffer> output = [device newBufferWithLength:vertices * 36 options:MTLResourceStorageModeShared];
	require(output && enc, "Cannot create readback pass");
	memset(output.contents, 0xff, output.length);
	size_t offset = 0;
	for (const auto &[key, b] : batches) {
		auto bind = [&](const Words &data, int slot) {
			id<MTLBuffer> buf = [device newBufferWithBytes:data.data() length:data.size() * 4 options:MTLResourceStorageModeShared];
			require(buf != nil, "Allocation failed");
			[enc setVertexBuffer:buf offset:0 atIndex:slot];
		};
		bind(b.mesh, 0);
		bind(b.instances, 1);
		[enc setVertexBuffer:output offset:offset atIndex:2];
		[enc setVertexBytes:&b.count length:4 atIndex:3];
		[enc drawPrimitives:MTLPrimitiveTypePoint vertexStart:0 vertexCount:b.count instanceCount:b.instances.size() / 32];
		offset += b.reference.size() * 4;
	}
	[enc endEncoding];
	[cmd commit];
	[cmd waitUntilCompleted];
	if (cmd.status != MTLCommandBufferStatusCompleted) { NSLog(@"%@ status %lu %@",cmd,(unsigned long)cmd.status,cmd.error); exit(2); }
	auto gpu = static_cast<const Word *>(output.contents);
	std::array<size_t, 9> errors = {};
	int normalDelta = 0;
	float maxError = 0;
	size_t differences = 0;
	for (const auto &[id, b] : batches) {
		for (size_t i = 0; i < b.reference.size(); ++i) {
			Word expected = b.reference[i], actual = *gpu++;
			auto slot = i % 9;
			if (expected == actual || (slot == 6 && expected == UINT32_MAX)) continue;
			if (slot < 3) {
				float a, e;
				memcpy(&a, &actual, 4);
				memcpy(&e, &expected, 4);
				float err = std::abs(a - e);
				maxError = std::max(err, maxError);
				if (err <= 0.00002f) continue;
			}
			if (slot == 8) {
				int delta = 0;
				for (int k : {0, 8, 16})
					delta = std::max(delta, std::abs(int8_t(expected >> k) - int8_t(actual >> k)));
				normalDelta = std::max(delta, normalDelta);
				if (delta) ++differences;
				if (delta <= 1) continue;
			}
			if (++errors[slot] <= 1) fprintf(stderr, "mesh %u vertex %zu slot %zu expected %08x actual %08x\n",
			                              id, i / 9, slot, expected, actual);
		}
	}
	printf("%zu instances %zu templates %zu vertices, original %zu B, reusable %zu B, instances %zu B\n",
	       draws, batches.size(), vertices, written, meshBytes, draws * 128);
	printf("max position error %.9g, max packed normal delta %d (%zu changed), failures by word", maxError, normalDelta, differences);
	for (auto count : errors) printf(" %zu", count);
	printf("\n");
	return std::all_of(errors.begin(), errors.end(), [](size_t n) { return !n; });
}

int main(int argc, char **argv) {
	@autoreleasepool {
		require(argc > 2, "Pass rigid.metal and one or more private captures");
		id<MTLDevice> device = MTLCreateSystemDefaultDevice();
		NSError *error = nil;
		NSString *src = [NSString stringWithContentsOfFile:@(argv[1]) encoding:NSUTF8StringEncoding error:&error];
		require(src != nil && device != nil, "Missing source or Metal device");
		id<MTLLibrary> lib = [device newLibraryWithSource:src options:nil error:&error];
		if (!lib) { NSLog(@"%@", error); return 2; }
		auto descriptor = [MTLRenderPipelineDescriptor new];
		descriptor.vertexFunction = [lib newFunctionWithName:@"replay"];
		descriptor.rasterizationEnabled = NO;
		id<MTLRenderPipelineState> pipeline = [device newRenderPipelineStateWithDescriptor:descriptor error:&error];
		if (!pipeline) { NSLog(@"%@", error); return 2; }
		bool ok = true;
		for (int i = 2; i < argc; i++) @autoreleasepool { ok &= replay(argv[i], device, pipeline); }
		return ok ? 0 : 1;
	}
}
