// SPDX-License-Identifier: Apache-2.0
#import <Foundation/Foundation.h>
#import <Metal/Metal.h>
int main(void) {
	@autoreleasepool {
		id<MTLDevice> device = MTLCreateSystemDefaultDevice();
		if (!device) return 77;
		NSLog(@"Metal standalone test device: %@", device.name);
		[device release];
		return 0;
	}
}
