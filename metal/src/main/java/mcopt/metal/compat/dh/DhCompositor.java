// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.dh;

import com.seibel.distanthorizons.api.enums.rendering.EDhApiRenderPass;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.IDhApiFarFadeRenderer;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.IDhApiMetaRenderer;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiFogRenderParam;
import com.seibel.distanthorizons.core.util.RenderUtil;
import com.seibel.distanthorizons.core.config.Config;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import com.seibel.distanthorizons.api.enums.config.EDhApiDepthRange;
import com.seibel.distanthorizons.api.enums.config.EDhApiDepthDirection;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import mcopt.metal.MetalBuffer;
import mcopt.metal.MetalShaderRegistry;
import mcopt.metal.Native;
import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.MetalAttachments;
import mcopt.metal.blaze.MetalSubmission;
import mcopt.metal.blaze.SpirvStage;
import mcopt.metal.shade.ShaderSources;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** Native DH 3.4 frame targets, original far-fade pass and LDR/HDR copy. All methods run on the render thread. */
public final class DhCompositor implements IDhApiMetaRenderer, IDhApiFarFadeRenderer, AutoCloseable {
	public record Output(long color, int format, int width, int height) {
		public Output {
			if (color == 0 || width <= 0 || height <= 0) throw new IllegalArgumentException("Invalid DH output");
		}
		public static Output of(MetalAttachments a) { return new Output(a.drawColor(), a.colorFormat(), a.drawWidth(), a.drawHeight()); }
	}
	enum Pass { FAR, COPY, VANILLA, SSAO, BLUR, FOG, TAA, TEST }
	private final DhPost post;
	private long resolved;
	long sampler() { return sampler; }
	private long copiedAt;
	private int loggedFades;
	private record Pipeline(Pass pass, int format) {}
	private final MetalSubmission frames;
	private final Supplier<MetalAttachments> main;
	private final Supplier<Output> output;
	private final Runnable shadeGlobals;
	/** The final shader needs to distinguish near surfaces from fogged LODs drawn over their depth. */
	@FunctionalInterface public interface Composite {
		void record(long lodColor, long lodDepth, ByteBuffer nearParams);
	}
	private final Composite composite;
	private final String prelude;
	private final Map<Pipeline, Long> pipelines = new HashMap<>();
	private final MetalAttachments terrain, fade;
	private MetalBuffer triangle;
	private long vertexLibrary, sampler, noDepth;
	private boolean began, faded, closed;
	private Object level;

	/** Main is the display-referred scene, while output is the active world target selected for the final DH copy. */
	public DhCompositor(MetalSubmission frames, Supplier<MetalAttachments> main, Supplier<Output> output, String prelude, Runnable shadeGlobals, Composite composite) {
		this.composite = composite;
		this.frames = frames; this.main = main; this.output = output; this.prelude = prelude; this.shadeGlobals = shadeGlobals;
		post = new DhPost(this, frames);
		terrain = new MetalAttachments(frames, true);
		fade = new MetalAttachments(frames, false);
		try (var stack = MemoryStack.stackPush()) {
			String path = "/assets/distanthorizons/shaders/copy/blaze/vert.vsh";
			String source;
			try (var stream = DhCompositor.class.getResourceAsStream(path)) {
				if (stream == null) throw new IllegalArgumentException("Missing installed DH shader " + path);
				source = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
			} catch (IOException e) { throw new java.io.UncheckedIOException(e); }
			var vs = SpirvStage.compile(SpirvStage.Type.VERTEX, path, source).translate(false, false, (compiler, scratch) -> {});
			vertexEntry = vs.entry();
			vertexLibrary = library(vs.msl());
			var points = stack.malloc(24);
			points.asFloatBuffer().put(new float[]{-1,-1, 3,-1, -1,3});
			triangle = MetalBuffer.upload(frames, MetalBuffer.USAGE_VERTEX, points);
			sampler = MetalCalls.mc_sampler_new(frames.context(), 0, 0, 0, 0, 0, 1, 0);
			noDepth = Native.depthStateNew(frames.context(), 7, 0);
			if (sampler == 0 || noDepth == 0) throw new OutOfMemoryError("DH composite state");
		} catch (RuntimeException | Error failure) { close(); throw failure; }
	}
	private final String vertexEntry;

	private long library(String source) {
		var bytes = MemoryUtil.memUTF8(source);
		try (var stack = MemoryStack.stackPush()) {
			long error = stack.ncalloc(1, 4096, 1);
			long lib = Native.libraryNew(frames.context(), MemoryUtil.memAddress(bytes), error, 4096);
			if (lib == 0) throw new IllegalStateException("DH composite library: " + MemoryUtil.memUTF8(error));
			return lib;
		} finally { MemoryUtil.memFree(bytes); }
	}
	private SpirvStage.Source fragment(Pipeline key) {
		switch (key.pass) {
			case SSAO: return DhPost.fragment("ssao/blaze/frag", "uDhDepthTexture");
			case BLUR: return DhPost.fragment("ssao/blaze/apply", "uSourceColorTexture", "uSourceDepthTexture");
			case FOG: return DhPost.fragment("fog/blaze/frag", "uDhDepthTexture");
			case TAA: return DhPost.fragment("antialias/blaze/taa", "uCurrentColorSampler", "uCurrentDepthSampler", "uHistoryColorSampler");
			default: break;
		}
		String prefix = key.pass == Pass.FAR ? MetalShaderRegistry.slotDefines(List.of("fragUniformBlock", "uMcColorTexture", "uDhColorTexture", "uDhDepthTexture"))
			: MetalShaderRegistry.slotDefines(List.of("uCopyTexture"));
		String source = (key.format != 70 && key.pass != Pass.FAR ? "#define MCOPT_HDR\n" : "") + prefix + prelude
			+ ShaderSources.resource(switch (key.pass) {
				case FAR -> "dh_far_fade.fs.metal";
				case COPY -> "dh_copy.fs.metal";
				case VANILLA -> "dh_vanilla_fade.fs.metal";
				case TEST -> "dh_test.fs.metal";
				default -> throw new IllegalArgumentException(key.pass.name());
			});
		return new SpirvStage.Source(source, "main0");
	}

	private long create(Pipeline key) {
		var stage = fragment(key);
		long fs = library(stage.msl());
		try (var stack = MemoryStack.stackPush()) {
			var desc = stack.ints(1, 27, 8, 0, 1, 0, 27, 0, 29, 1, key.format, 15, 0, 1, 0, 0, 1, 0, 0, 0, 3);
			// Preserve coverage. SSAO multiplies destination colour by the blurred visibility.
			if (key.pass == Pass.BLUR || key.pass == Pass.FOG) {
				desc.put(12, 1).put(13, key.pass == Pass.BLUR ? 0 : 4).put(14, key.pass == Pass.BLUR ? 4 : 5);
				desc.put(16, 0).put(17, 1);
			}
			long error = stack.ncalloc(1, 4096, 1);
			long pso = Native.pipelineNew(frames.context(), vertexLibrary, MemoryUtil.memAddress(stack.UTF8(vertexEntry)), fs,
				MemoryUtil.memAddress(stack.UTF8(stage.entry())), MemoryUtil.memAddress(desc), error, 4096);
			if (pso == 0) throw new IllegalStateException("DH composite PSO " + key + ": " + MemoryUtil.memUTF8(error));
			if (Boolean.getBoolean("mcopt.shade.dh.log")) System.out.println("[mcopt] DH Metal pipeline " + key.pass);
			return pso;
		} finally { MetalCalls.mc_release(fs); }
	}
	public MetalAttachments terrain() { return terrain; }
	public void size(int width, int height) { terrain.resize(width, height); fade.resize(width, height); }

	@Override public void runRenderPassSetup(DhApiRenderParam event) {
		if (closed) throw new IllegalStateException("DH compositor is closed");
		if (level != event.clientLevelWrapper) { unload(); level = event.clientLevelWrapper; }
		var scene = main.get();
		size(scene.drawWidth(), scene.drawHeight());
		copiedAt = resolved = 0;
		began = true; faded = false;
	}
	@Override public void clearDhDepthAndColorTextures(DhApiRenderParam event) {
		if (!began) throw new IllegalStateException("DH setup must precede clear");
		if (event.renderPass != EDhApiRenderPass.TRANSPARENT) terrain.begin(true, 0, 0, 0, 0, true, 1.0);
	}
	@Override public void runRenderPassCleanup(DhApiRenderParam event) { began = false; }

	void begin(Output dest, Pass pass) {
		var p = new Pipeline(pass, dest.format);
		long pso = pipelines.computeIfAbsent(p, this::create);
		long enc = frames.encoder();
		try (var stack = MemoryStack.stackPush()) {
			// FAR covers its private target with a fullscreen triangle, including empty pixels.
			// No blending or discard there. COPY and VANILLA still need the underlying scene.
			var load = stack.callocFloat(5);
			if (pass == Pass.FAR) load.put(0, 2f); // mc_render_begin: MTLLoadActionDontCare
			Native.renderBegin(enc, 1, MemoryUtil.memAddress(stack.longs(dest.color)), MemoryUtil.memAddress(load),
				0, 0, 0, dest.width, dest.height);
			MetalCalls.mc_blaze_viewport(enc, 0, 0, dest.width, dest.height);
			Native.scissor(enc, 0, 0, dest.width, dest.height);
			Native.pipeline(enc, pso, noDepth, 0, 0, 0, 0, 3);
			Native.vertexBuffer(enc, 27, triangle.handle(), 0);
			shadeGlobals.run();
		}
	}
	/** Pack the inverse of the exact reversed [0,1] matrix used when producing the sampled DH depth. */
	public static void fadeUniforms(ByteBuffer block, DhApiRenderParam event, float far) {
		var m = event.dhInverseMvmProjectionMatrix;
		var inverse = new Matrix4f(m.m00, m.m10, m.m20, m.m30, m.m01, m.m11, m.m21, m.m31,
			m.m02, m.m12, m.m22, m.m32, m.m03, m.m13, m.m23, m.m33);
		// Undo the final z conversion before applying DH's already computed inverse.
		boolean negative = event.renderDefinition.getDepthRange() == EDhApiDepthRange.NEG_ONE_TO_POS_ONE;
		boolean reverse = event.renderDefinition.getDepthDirection() == EDhApiDepthDirection.REVERSE_Z;
		float scale = (reverse ? 1 : -1) * (negative ? 2 : 1);
		float bias = negative ? (reverse ? -1 : 1) : (reverse ? 0 : 1);
		inverse.translate(0, 0, bias).scale(1, 1, scale);
		int start = block.position();
		block.order(ByteOrder.nativeOrder()).putFloat(far * 0.5f).putFloat(far * 0.9f).putLong(0);
		inverse.get(start + 16, block);
		block.position(start + 80).putInt(1).putInt(0).putLong(0);
	}
	@Override public void render(DhApiRenderParam event) {
		begin(Output.of(fade), Pass.FAR);
		long enc = frames.encoder();
		try (var stack = MemoryStack.stackPush()) {
			var block = stack.calloc(96);
			fadeUniforms(block, event, RenderUtil.getFarClipPlaneDistanceInBlocks());
			// The far clip includes projection headroom beyond the square of rendered
			// sections. Use the active radius (including DH's temporary API override).
			float radius = 16f * Config.Client.Advanced.Graphics.Quality.lodChunkRenderDistanceRadius.get();
			block.putFloat(8, radius * 0.85f).putFloat(12, radius);
			Native.bytes(enc, 0, MemoryUtil.memAddress(block.flip()), 96);
			Native.texture(enc, 1, main.get().color(), sampler);
			Native.texture(enc, 2, terrain.color(), sampler);
			Native.texture(enc, 3, terrain.depth(), sampler);
			Native.draw(enc, 3, 1, 0, 0);
		}
		faded = true;
	}
	private long result() { return resolved != 0 ? resolved : faded ? fade.color() : terrain.color(); }

	public void taa(DhApiRenderParam event) { resolved = post.taa(event, result()); }
	public void ssao(DhApiRenderParam event) { post.ssao(event); }
	public void fog(DhApiRenderParam event, DhApiFogRenderParam fog) {
		post.fog(event, fog);
	}
	public void testTriangle(DhApiRenderParam event) {
		begin(output.get(), Pass.TEST);
		Native.draw(frames.encoder(), 3, 1, 0, 0);
	}

	@Override public void copyToMcTexture(DhApiRenderParam event) {
		begin(output.get(), Pass.COPY);
		Native.texture(frames.encoder(), 0, result(), sampler);
		Native.draw(frames.encoder(), 3, 1, 0, 0);
		copiedAt = frames.recordingIndex();
		composite.record(0, 0, null);
	}

	/** Fabric invokes this after entities and/or translucent terrain, according to the DH fade mode.
	 * Read the active scene colour via framebuffer fetch. Depth is sampled, never rebound for writing. */
	public void fadeVanilla(DhApiRenderParam event) {
		if (copiedAt == 0 || copiedAt != frames.recordingIndex() || level != event.clientLevelWrapper) return;
		var scene = main.get();
		if (scene.depth() == 0 || scene.drawWidth() != terrain.width() || scene.drawHeight() != terrain.height()) return;
		begin(Output.of(scene), Pass.VANILLA);
		long enc = frames.encoder();
		try (var stack = MemoryStack.stackPush()) {
			float near = RenderUtil.getNearClipPlaneInBlocks() + 16f;
			var block = stack.calloc(96);
			fadeUniforms(block, event, 0f);
			float start = near * 1.5f, end = near * 1.9f;
			block.putFloat(0, start).putFloat(4, end);
			block.putFloat(8, event.clientLevelWrapper.getMaxHeight());
			boolean lodOnly = Config.Client.Advanced.Debugging.lodOnlyMode.get();
			block.putInt(12, lodOnly ? 1 : 0);
			Native.bytes(enc, 0, MemoryUtil.memAddress(block.flip()), 96);
			Native.texture(enc, 0, result(), sampler);
			Native.texture(enc, 1, terrain.depth(), sampler);
			Native.texture(enc, 2, scene.depth(), sampler);
			Native.draw(enc, 3, 1, 0, 0);
			composite.record(result(), terrain.depth(), block);
			if (loggedFades < 2) {
				loggedFades++;
				System.out.println("[mcopt] DH Metal terrain fade " + terrain.width() + "x" + terrain.height()
					+ " frame " + copiedAt + " at " + start + ".." + end + " blocks");
			}
		}
	}
	public void unload() {
		copiedAt = resolved = 0;
		began = faded = false; level = null;
		terrain.close(); fade.close(); post.close();
	}
	@Override public void close() {
		if (closed) return;
		closed = true; unload();
		for (long pso : pipelines.values()) frames.releaseLater(pso);
		pipelines.clear();
		if (triangle != null) triangle.close();
		frames.releaseLater(vertexLibrary); frames.releaseLater(sampler); frames.releaseLater(noDepth);
	}
}
