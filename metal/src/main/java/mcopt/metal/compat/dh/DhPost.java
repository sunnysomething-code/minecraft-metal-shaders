// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.dh;

import com.seibel.distanthorizons.api.enums.rendering.EDhApiHeightFogMixMode;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiFogRenderParam;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.objects.math.DhApiMat4f;
import com.seibel.distanthorizons.core.config.Config;
import com.seibel.distanthorizons.core.render.RenderParam;
import com.seibel.distanthorizons.core.util.RenderUtil;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import mcopt.metal.Native;
import mcopt.metal.blaze.MetalAttachments;
import mcopt.metal.blaze.MetalSubmission;
import mcopt.metal.blaze.SpirvStage;
import org.joml.Matrix4f;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import static mcopt.metal.compat.dh.DhCompositor.Pass;

/** Optional DH stages use the installed mod's std140 shaders. Allocate scratch/history only on demand. */
final class DhPost implements AutoCloseable {
	private final DhCompositor compositor;
	private final MetalSubmission frames;
	private final MetalAttachments ao;
	private final MetalAttachments[] history;
	private int current;
	private final Matrix4f previous = new Matrix4f();
	private long last;
	private double x, y, z;

	DhPost(DhCompositor compositor, MetalSubmission frames) {
		this.compositor = compositor;
		this.frames = frames;
		ao = new MetalAttachments(frames, false);
		history = new MetalAttachments[]{new MetalAttachments(frames, false), new MetalAttachments(frames, false)};
	}

	static SpirvStage.Source fragment(String name, String... samplers) {
		String path = "/assets/distanthorizons/shaders/" + name + ".fsh";
		String src;
		try (var stream = DhPost.class.getResourceAsStream(path)) {
			if (stream == null) throw new IllegalStateException("Missing DH post stage " + path);
			src = new String(stream.readAllBytes(), StandardCharsets.UTF_8);
		} catch (java.io.IOException e) { throw new java.io.UncheckedIOException(e); }
		src = src.replace("layout (std140)", "layout(std140, binding=0)");
		for (int i = 0; i < samplers.length; i++) {
			String declaration = "uniform sampler2D " + samplers[i] + ";";
			if (!src.contains(declaration)) throw new IllegalArgumentException("Unknown DH sampler " + samplers[i]);
			src = src.replace(declaration, "layout(binding=" + (i + 1) + ") " + declaration);
		}
		return SpirvStage.compile(SpirvStage.Type.FRAGMENT, path, src).translate(false, true, (compiler, stack) -> {});
	}

	private static Matrix4f matrix(DhApiMat4f m) {
		return new Matrix4f(m.m00, m.m10, m.m20, m.m30, m.m01, m.m11, m.m21, m.m31,
			m.m02, m.m12, m.m22, m.m32, m.m03, m.m13, m.m23, m.m33);
	}

	private void draw(Pass pass, MetalAttachments destination, ByteBuffer data, long... textures) {
		compositor.begin(DhCompositor.Output.of(destination), pass);
		long enc = frames.encoder();
		Native.bytes(enc, 0, MemoryUtil.memAddress(data), data.capacity());
		for (int i = 0; i < textures.length; i++) Native.texture(enc, i + 1, textures[i], compositor.sampler());
		Native.draw(enc, 3, 1, 0, 0);
	}

	void ssao(DhApiRenderParam event) {
		var scene = compositor.terrain();
		ao.resize(scene.width(), scene.height());
		try (var stack = MemoryStack.stackPush()) {
			// DH 3.4.0's six-tap kernel and bilateral blur.
			var data = stack.calloc(176);
			data.putInt(6).putFloat(4).putFloat(.2f).putFloat(.25f).putFloat(.02f).putFloat(1600);
			var proj = matrix(event.dhProjectionMatrix);
			proj.get(96, data);
			proj.invert().get(32, data);
			data.putInt(160, 1).putInt(164, 1);
			draw(Pass.SSAO, ao, data.rewind(), scene.depth());
			var apply = stack.calloc(32);
			apply.putFloat(scene.width()).putFloat(scene.height()).putInt(2)
				.putFloat(RenderUtil.getNearClipPlaneInBlocks()).putFloat(RenderUtil.getFarClipPlaneDistanceInBlocks()).putInt(1);
			draw(Pass.BLUR, scene, apply.rewind(), ao.color(), scene.depth());
		}
	}

	void fog(DhApiRenderParam event, DhApiFogRenderParam fog) {
		var scene = compositor.terrain();
		try (var stack = MemoryStack.stackPush()) {
			var data = stack.calloc(192);
			var color = fog.getFogColor();
			var mix = fog.getHeightFogMixingMode();
			var dir = fog.getHeightFogDirection();
			boolean sphere = mix == EDhApiHeightFogMixMode.SPHERICAL;
			data.putFloat(color.getRed()/255f).putFloat(color.getGreen()/255f).putFloat(color.getBlue()/255f).putFloat(color.getAlpha()/255f);
			data.putFloat(1f / (16 * Config.Client.Advanced.Graphics.Quality.lodChunkRenderDistanceRadius.get()))
				.putFloat(1f / event.clientLevelWrapper.getMaxHeight()).putInt(0).putInt(fog.getFarFogFalloff().value);
			data.putFloat(fog.getFarFogStartPercent()).putFloat(fog.getFarFogEndPercent() - fog.getFarFogStartPercent())
				.putFloat(fog.getFarFogMinThickness()).putFloat(fog.getFarFogMaxThickness() - fog.getFarFogMinThickness())
				.putFloat(fog.getFarFogDensity());
			data.putFloat(fog.getHeightFogStartPercent()).putFloat(fog.getHeightFogEndPercent() - fog.getHeightFogStartPercent())
				.putFloat(fog.getHeightFogMinThickness()).putFloat(fog.getHeightFogMaxThickness() - fog.getHeightFogMinThickness())
				.putFloat(fog.getHeightFogDensity());
			data.putInt(sphere || mix == EDhApiHeightFogMixMode.CYLINDRICAL ? 0 : 1).putInt(fog.getHeightFogFalloff().value)
				.putInt(dir.basedOnCamera ? 1 : 0).putFloat(fog.getHeightFogBaseHeight())
				.putInt(dir.fogAppliesUp ? 1 : 0).putInt(dir.fogAppliesDown ? 1 : 0)
				.putInt(sphere ? 1 : 0).putInt(mix.value).putFloat((float)((RenderParam)event).exactCameraPosition.y);
			matrix(event.dhInverseMvmProjectionMatrix).get(112, data);
			data.putInt(176, 1).putInt(180, 1);
			draw(Pass.FOG, scene, data.rewind(), scene.depth());
		}
	}

	long taa(DhApiRenderParam event, long color) {
		var scene = compositor.terrain();
		var pos = ((RenderParam)event).exactCameraPosition;
		var old = history[current];
		var next = history[current ^ 1];
		boolean valid = last != 0 && last + 1 == frames.recordingIndex()
			&& old.width() == scene.width() && old.height() == scene.height();
		next.resize(scene.width(), scene.height());
		var vp = matrix(event.dhMvmProjMatrix);
		try (var stack = MemoryStack.stackPush()) {
			var data = stack.calloc(288);
			matrix(event.dhProjectionMatrix).invert().get(0, data);
			matrix(event.dhModelViewMatrix).invert().get(64, data);
			matrix(event.dhInverseMvmProjectionMatrix).get(128, data);
			(valid ? previous : vp).get(192, data);
			data.position(256).putFloat(valid ? (float)(pos.x-x) : 0).putFloat(valid ? (float)(pos.y-y) : 0)
				.putFloat(valid ? (float)(pos.z-z) : 0).putFloat(scene.width()).putFloat(scene.height()).putInt(1);
			draw(Pass.TAA, next, data.rewind(), color, scene.depth(), valid ? old.color() : color);
		}
		x = pos.x; y = pos.y; z = pos.z;
		previous.set(vp);
		current ^= 1;
		last = frames.recordingIndex();
		return next.color();
	}

	@Override public void close() {
		ao.close();
		for (var image : history) image.close();
		last = 0;
	}
}
