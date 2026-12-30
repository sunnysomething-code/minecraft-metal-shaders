// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.compat.dh;

import com.seibel.distanthorizons.api.enums.rendering.EDhApiTerrainRenderPass;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.IDhApiTerrainRenderer;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.IDhApiTerrainBufferContainer;
import com.seibel.distanthorizons.api.methods.events.abstractEvents.DhApiBeforeRenderPassEvent;
import com.seibel.distanthorizons.api.methods.events.sharedParameterObjects.DhApiRenderParam;
import com.seibel.distanthorizons.api.objects.util.IDhApiReadOnlyList;
import com.seibel.distanthorizons.core.config.Config;
import com.seibel.distanthorizons.core.render.RenderParam;
import com.seibel.distanthorizons.core.util.RenderUtil;
import com.seibel.distanthorizons.coreapi.DependencyInjection.ApiEventInjector;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.MetalAttachments;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

/** DH 3.4 terrain passes with upstream ShadeDh stages, DH-issued geometry, texture tiles and live per-pass settings. */
public final class DhTerrainRenderer implements IDhApiTerrainRenderer, AutoCloseable {
	private final long context, encoder;
	private final DhGeometry geometry;
	private final DhAtlas atlas;
	private final Supplier<MetalAttachments> target;
	private final LongSupplier lightmap;
	private final Runnable bindShadeFrame;
	private final DhTerrainPipelines pipelines;
	private long depthState, lightSampler;
	private int frameMod8;
	private boolean closed;

	public DhTerrainRenderer(long context, long encoder, DhGeometry geometry, DhAtlas atlas,
			Supplier<MetalAttachments> target, LongSupplier lightmap, Runnable bindShadeFrame) {
		this.context = context;
		pipelines = new DhTerrainPipelines(context);
		this.encoder = encoder;
		this.geometry = geometry;
		this.atlas = atlas;
		this.target = target;
		this.lightmap = lightmap;
		this.bindShadeFrame = bindShadeFrame;
	}

	@Override
	public void render(DhApiRenderParam event, EDhApiTerrainRenderPass pass, IDhApiReadOnlyList<? extends IDhApiTerrainBufferContainer> containers) {
		if (closed) throw new IllegalStateException("DH terrain renderer closed");
		if (!(event instanceof RenderParam frame)) throw new IllegalArgumentException("DH 3.4 terrain pass needs its exact camera position");
		var a = target.get();
		if (a == null || a.depth() == 0) throw new IllegalStateException("DH terrain requires a color and depth target");
		long light = lightmap.getAsLong();
		if (light == 0) throw new IllegalStateException("DH terrain requires the world's lightmap");
		boolean water = pass == EDhApiTerrainRenderPass.TRANSPARENT;
		long pso = pipelines.pipeline(a.colorFormat(), water, false);
		float curve = Config.Client.Advanced.Graphics.Experimental.earthCurveRatio.get();
		float clip = RenderUtil.getNearClipPlaneInBlocks() + (Config.Client.Advanced.Debugging.lodOnlyMode.get() ? 0 : 16);
		boolean wireframe = Config.Client.Advanced.Debugging.renderWireframe.get();
		long far = !water && !wireframe && Math.abs(curve) <= 1 && clip > 0
			? pipelines.pipeline(a.colorFormat(), false, true) : 0;
		if (depthState == 0) depthState = MetalCalls.mc_depth_state_new(context, 4, 1); // greater, with writes for both DH passes
		if (lightSampler == 0) lightSampler = MetalCalls.mc_sampler_new(context, 0, 0, 1, 1, 0, 1, 0);
		if (depthState == 0 || lightSampler == 0) throw new IllegalStateException("Cannot allocate DH depth state or light sampler");
		a.begin(false, 0, 0, 0, 0, false, 1);
		MetalCalls.mc_r_pipeline(encoder, pso, depthState, wireframe ? 0 : 1, wireframe ? 1 : 0, 0, 0, 3);
		MetalCalls.mc_r_texture(encoder, 2, light, lightSampler);
		MetalCalls.mc_r_texture(encoder, 4, atlas.texture(), atlas.sampler());
		bindShadeFrame.run(); // original ShadeFrame/Look/Gpu/Resources, lookup textures, water and dynamic light bindings
		try (var stack = MemoryStack.stackPush()) {
			frameMod8 = Config.Client.Advanced.Graphics.enableAntiAliasing.get() ? (frameMod8 + 1) & 7 : -1;
			var shared = stack.calloc(DhUniforms.SHARED_BYTES);
			DhUniforms.shared(shared, event.dhMvmProjMatrix, event.worldYOffset, Config.Client.Advanced.Debugging.enableWhiteWorld.get(),
				curve, frameMod8, a.width(), a.height(),
				event.renderDefinition.getDepthRange(), event.renderDefinition.getDepthDirection());
			MetalCalls.mc_r_bytes(encoder, 0, MemoryUtil.memAddress(shared.flip()), DhUniforms.SHARED_BYTES);
			var fragment = stack.calloc(DhUniforms.FRAGMENT_BYTES);
			DhUniforms.fragment(fragment, clip, Config.Client.Advanced.Graphics.NoiseTexture.noiseIntensity.get().floatValue(),
				Config.Client.Advanced.Graphics.NoiseTexture.noiseSteps.get(), Config.Client.Advanced.Graphics.NoiseTexture.noiseDropoff.get(),
				Config.Client.Advanced.Graphics.Quality.ditherDhFade.get(), Config.Client.Advanced.Graphics.NoiseTexture.enableNoiseTexture.get());
			MetalCalls.mc_r_bytes(encoder, 3, MemoryUtil.memAddress(fragment.flip()), DhUniforms.FRAGMENT_BYTES);
		}
		ApiEventInjector.INSTANCE.fireAllEvents(DhApiBeforeRenderPassEvent.class, frame.apiCopy);
		if (containers != null) geometry.draw(encoder, 1, frame, pass, containers, pso, far, depthState, clip);
	}

	@Override
	public void close() {
		if (closed) return;
		closed = true;
		pipelines.close();
		MetalCalls.mc_release(depthState);
		MetalCalls.mc_release(lightSampler);
	}
}
