// SPDX-License-Identifier: Apache-2.0
package mcopt.metal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import mcopt.metal.blaze.SpirvStage;
import org.jspecify.annotations.Nullable;

/** Inputs for the scene renderer's native pipelines and their attachment format variants. */
public record MetalPipelineDescriptor(
	String name, SpirvStage vertex, SpirvStage fragment,
	List<VertexStream> vertexBuffers, List<Attribute> attribBindings, List<@Nullable ColorTarget> colorTargetStates,
	List<Uniform> uniforms, MetalConst.Topology primitiveTopology, boolean cull, boolean wireframe,
	@Nullable DepthState depthStencilState
) {
	public MetalPipelineDescriptor {
		vertexBuffers = List.copyOf(vertexBuffers);
		attribBindings = List.copyOf(attribBindings);
		// An unused color slot still occupies its attachment index.
		colorTargetStates = Collections.unmodifiableList(new ArrayList<>(colorTargetStates));
		uniforms = List.copyOf(uniforms);
	}

	public record VertexStream(int bufferSlot, int stride, int stepRate) {}
	public record Attribute(int location, int bufferSlot, int offset, MetalFormat format) {}
	public record DepthState(MetalConst.Compare depthTest, boolean writeDepth, float depthBiasConstant, float depthBiasScaleFactor) {}
	public record ColorTarget(MetalFormat format, int writeMask, @Nullable BlendState blend) {}
	public record BlendState(BlendChannel color, BlendChannel alpha) {}
	public record BlendChannel(MetalConst.Factor sourceFactor, MetalConst.Factor destFactor, MetalConst.Blend op) {}

	public enum UniformType { UNIFORM_BUFFER, COMBINED_IMAGE_SAMPLER, TEXEL_BUFFER }
	public record Uniform(String name, UniformType type, @Nullable MetalFormat gpuFormat) {}
}
