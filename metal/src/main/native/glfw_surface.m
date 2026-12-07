// SPDX-License-Identifier: Apache-2.0
#import <AppKit/AppKit.h>
#import <QuartzCore/CAMetalLayer.h>

// GLFW owns the NSWindow, its contentView and the input/tracking delegates. Host Metal in a child view.
@interface McoptMetalView : NSView
@end

@implementation McoptMetalView
- (CALayer *)makeBackingLayer {
	return [CAMetalLayer layer];
}

- (NSView *)hitTest:(NSPoint)point {
	return nil;
}

- (void)viewDidChangeBackingProperties {
	[super viewDidChangeBackingProperties];
	self.layer.contentsScale = self.window.backingScaleFactor;
}
@end

McoptMetalView *mc_glfw_view_new(NSWindow *window) {
	if (![NSThread isMainThread] || !window.contentView) return nil;
	@autoreleasepool {
		NSView *parent = window.contentView;
		McoptMetalView *view = [[McoptMetalView alloc] initWithFrame:parent.bounds];
		view.autoresizingMask = NSViewWidthSizable | NSViewHeightSizable;
		view.wantsLayer = YES;
		[parent addSubview:view];
		view.layer.contentsScale = window.backingScaleFactor;
		return view;
	}
}

CAMetalLayer *mc_glfw_view_layer(McoptMetalView *view) {
	return (CAMetalLayer *)view.layer;
}

void mc_glfw_view_free(McoptMetalView *view) {
	[view removeFromSuperview];
	[view release];
}
