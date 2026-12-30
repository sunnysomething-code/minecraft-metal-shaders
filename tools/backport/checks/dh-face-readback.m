// SPDX-License-Identifier: Apache-2.0
// Run from the project root. clang -fobjc-arc -framework Foundation -framework Metal ...
// Compare the shipped face projection and wrap against RC1 after perspective interpolation.
#import <Foundation/Foundation.h>
#import <Metal/Metal.h>

static NSString *section(NSString *file, NSString *start, NSString *end) {
	NSString *path = [@"metal/src/main/resources/mcopt/shade/" stringByAppendingString:file];
	NSString *s = [NSString stringWithContentsOfFile:path encoding:NSUTF8StringEncoding error:NULL];
	if (!s || [s rangeOfString:start].location == NSNotFound) return nil;
	s = [s substringFromIndex:[s rangeOfString:start].location];
	if ([s rangeOfString:end].location == NSNotFound) return nil;
	return [s substringToIndex:NSMaxRange([s rangeOfString:end])];
}

int main(void) {
	@autoreleasepool {
		NSString *project = section(@"dh_terrain.vs.metal", @"o.faceCoord =", @";");
		NSString *wrap = section(@"dh_terrain.fs.metal", @"static inline float2 dhTileUv(", @"\n}");
		if (!project || !wrap) return 2;
		NSString *src = [NSString stringWithFormat:
			@"#include <metal_stdlib>\nusing namespace metal;\n%@\n"
			@"struct V {float4 p [[position]];float3 cell;float2 faceCoord;uint face [[flat]];};"
			@"vertex V vs(uint i [[vertex_id]], constant uint2& param [[buffer(0)]]) {"
			@" V o;uint face=param.x;o.face=face;"
			@" float2 t=float2(i==1,i==2);float w=param.y==0 ? 1.f : 1.f+dot(t,float2(1.5f,.75f));"
			@" o.p=float4((t*4-1)*w,0,w);"
			@" float3 cell=float3(12,256,7)+t.x*float3(32,18,10)+t.y*float3(6,16,28);"
			@" if(face<2)cell.y=256;else if(face<4)cell.z=7;else cell.x=12;"
			@" o.cell=cell;%@ return o;}"
			@"fragment float4 fs(V v [[stage_in]], constant float& scale [[buffer(0)]],"
			@" texture2d<float> atlas [[texture(0)]]) {"
			@" uint f=v.face;float3 q=fract(v.cell);"
			@" float2 old=f<2?q.xz:f<4?float2(q.x,1-q.y):float2(q.z,1-q.y);"
			@" if(f==0)old.y=1-old.y;if(f==2||f==5)old.x=1-old.x;"
			@" float2 coord=f<2?v.cell.xz:f<4?v.cell.xy:v.cell.zy;"
			@" float2 uv=dhTileUv(v.faceCoord,f);"
			@" float2 x=dfdx(coord)*scale,y=dfdy(coord)*scale;"
			@" float2 a=dfdx(v.faceCoord)*scale,b=dfdy(v.faceCoord)*scale;"
			@" constexpr sampler sm(filter::linear,mip_filter::linear,address::repeat);"
			@" float4 ref=atlas.sample(sm,old,gradient2d(x,y));"
			@" float4 result=atlas.sample(sm,uv,gradient2d(a,b));"
			@" return float4(any(old!=uv),any(x!=a)||any(y!=b),any(result!=ref),1);}", wrap, project];
		NSError *err=nil;
		id<MTLDevice> device=MTLCreateSystemDefaultDevice();
		id<MTLLibrary> lib=[device newLibraryWithSource:src options:nil error:&err];
		if (!lib) { NSLog(@"%@",err); return 1; }
		MTLRenderPipelineDescriptor *d=[MTLRenderPipelineDescriptor new];
		d.vertexFunction=[lib newFunctionWithName:@"vs"];
		d.fragmentFunction=[lib newFunctionWithName:@"fs"];
		d.colorAttachments[0].pixelFormat=MTLPixelFormatRGBA8Unorm;
		id<MTLRenderPipelineState> pso=[device newRenderPipelineStateWithDescriptor:d error:&err];
		if (!pso) { NSLog(@"%@",err); return 1; }
		id<MTLCommandQueue> queue=[device newCommandQueue];
		MTLTextureDescriptor *td=[MTLTextureDescriptor texture2DDescriptorWithPixelFormat:MTLPixelFormatRGBA8Unorm width:16 height:16 mipmapped:YES];
		td.storageMode=MTLStorageModeShared;
		id<MTLTexture> atlas=[device newTextureWithDescriptor:td];
		if (!atlas) return 1;
		for(unsigned level=0;level<5;level++){
			unsigned n=16>>level;
			uint32_t pixels[256];
			for(unsigned i=0;i<n*n;i++)pixels[i]=0xff000000 | (level*50<<16) | ((i/n)*16<<8) | (i%n)*16;
			[atlas replaceRegion:MTLRegionMake2D(0,0,n,n) mipmapLevel:level withBytes:pixels bytesPerRow:n*4];
		}
		enum { W=256, H=128 };
		td=[MTLTextureDescriptor texture2DDescriptorWithPixelFormat:MTLPixelFormatRGBA8Unorm width:W height:H mipmapped:NO];
		td.storageMode=MTLStorageModeShared;
		td.usage=MTLTextureUsageRenderTarget;
		id<MTLTexture> output=[device newTextureWithDescriptor:td];
		if (!output) return 1;
		MTLRenderPassDescriptor *pass=[MTLRenderPassDescriptor renderPassDescriptor];
		pass.colorAttachments[0].texture=output;
		pass.colorAttachments[0].loadAction=MTLLoadActionClear;
		pass.colorAttachments[0].storeAction=MTLStoreActionStore;
		unsigned checks=0;
		for(uint32_t face=0;face<6;face++)for(uint32_t view=0;view<2;view++)for(int level=0;level<5;level++){
			uint32_t params[]={face,view};
			float scale=(float)(1<<level);
			id<MTLCommandBuffer> cmd=[queue commandBuffer];
			id<MTLRenderCommandEncoder> enc=[cmd renderCommandEncoderWithDescriptor:pass];
			[enc setRenderPipelineState:pso];
			[enc setVertexBytes:params length:sizeof(params) atIndex:0];
			[enc setFragmentBytes:&scale length:sizeof(scale) atIndex:0];
			[enc setFragmentTexture:atlas atIndex:0];
			[enc drawPrimitives:MTLPrimitiveTypeTriangle vertexStart:0 vertexCount:3];
			[enc endEncoding];
			[cmd commit];
			[cmd waitUntilCompleted];
			if(cmd.status!=MTLCommandBufferStatusCompleted){NSLog(@"%@",cmd.error);return 1;}
			uint32_t pixels[W*H];
			[output getBytes:pixels bytesPerRow:W*4 fromRegion:MTLRegionMake2D(0,0,W,H) mipmapLevel:0];
			for(unsigned i=0;i<W*H;i++)if(pixels[i]!=0xff000000){
				fprintf(stderr,"face %u view %u scale %g pixel %u mask %08x\n",face,view,scale,i,pixels[i]);
				return 1;
			}
			checks+=W*H;
		}
		printf("%u pixels matched RC1 tile UVs, gradients and mip samples\n",checks);
		return 0;
	}
}
