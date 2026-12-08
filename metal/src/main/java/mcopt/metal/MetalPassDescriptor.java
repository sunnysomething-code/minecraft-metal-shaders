// SPDX-License-Identifier: Apache-2.0
package mcopt.metal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.OptionalDouble;
import java.util.function.Supplier;
import org.joml.Vector4fc;
import org.jspecify.annotations.Nullable;

/** Render target views and Metal load actions presented to shading passes and framebuffer redirects. */
public record MetalPassDescriptor(Supplier<String> label, List<Attachment<Optional<Vector4fc>>> colorAttachments,
	@Nullable Attachment<OptionalDouble> depthAttachment, Area renderArea) {
	public record Attachment<T>(MetalTexture.View textureView, T clearValue) {}
	public record Area(int x, int y, int width, int height) {}
	public MetalPassDescriptor {
		// Explicit empty color slots retain their attachment indices in an MRT pass.
		colorAttachments = Collections.unmodifiableList(new ArrayList<>(colorAttachments));
	}
}
