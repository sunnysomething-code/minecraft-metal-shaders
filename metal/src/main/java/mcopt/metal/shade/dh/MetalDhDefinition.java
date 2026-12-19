// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.shade.dh;

import com.seibel.distanthorizons.api.enums.config.*;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.*;
import com.seibel.distanthorizons.api.interfaces.render.renderDef.objects.*;
import mcopt.metal.MetalBackend;
import mcopt.metal.blaze.MetalAttachments;
import mcopt.metal.compat.dh.*;
import mcopt.metal.mixin.blaze.LightTextureAccess;
import mcopt.metal.shade.ShadeBindings;
import mcopt.metal.shade.ShadeMsl;
import mcopt.metal.shade.ShadePost;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;

/** DH 3.4.0's API backend. DH owns the quadtree, mesh builds, database and per-section VBOs. */
public final class MetalDhDefinition extends AbstractDhApiRenderDefinition implements AutoCloseable {
	public static final MetalDhDefinition INSTANCE = new MetalDhDefinition();
	private volatile DhGeometry geometry;
	private DhAtlas atlas;
	private DhCompositor compositor;
	private DhTerrainRenderer terrain;
	private DhBoxes boxes;

	private MetalDhDefinition() {
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
			if (compositor != null) compositor.unload();
		}));
		ClientLifecycleEvents.CLIENT_STOPPING.register(client -> close());
	}

	public String getName() { return "Apple Metal"; }
	public int getPriority() { return 0; }
	public EDhApiRenderingApi getRenderApi() { return EDhApiRenderingApi.UNKNOWN; }
	public boolean isNativeRenderer() { return true; }
	// RenderUtil.setDhProjectionMatrix uses setClipPlanes(far, near, true) for REVERSE_Z.
	public EDhApiDepthDirection getDepthDirection() { return EDhApiDepthDirection.REVERSE_Z; }
	public EDhApiDepthRange getDepthRange() { return EDhApiDepthRange.ZERO_TO_POS_ONE; }

	private static MetalAttachments main() {
		return MetalBackend.targets().attachments(Minecraft.getInstance().getMainRenderTarget().frameBufferId);
	}
	private static long lightmap() {
		var light = (LightTextureAccess)Minecraft.getInstance().gameRenderer.lightTexture();
		return MetalBackend.targets().texture(light.mcopt$image().getId());
	}
	private static void bind() { ShadeBindings.bind(MetalBackend.context(), MetalBackend.encoder()); }

	private synchronized DhGeometry geometry() {
		if (geometry == null) geometry = new DhGeometry(MetalBackend.context());
		return geometry;
	}

	private DhCompositor compositor() {
		if (compositor == null) {
			compositor = new DhCompositor(MetalBackend.submission(), MetalDhDefinition::main,
				() -> DhCompositor.Output.of(main()), ShadeMsl.prelude(), MetalDhDefinition::bind, ShadePost::dhComposite);
		}
		return compositor;
	}
	public DhAtlas getTextureAtlasWrapper() {
		if (atlas == null) atlas = new DhAtlas(MetalBackend.context(), MetalBackend.encoder());
		return atlas;
	}
	public IDhApiMetaRenderer getMetaRenderer() { return compositor(); }
	public IDhApiFarFadeRenderer getFarFadeRenderer() { return compositor(); }
	public IDhApiTerrainRenderer getTerrainRenderer() {
		if (terrain == null) terrain = new DhTerrainRenderer(MetalBackend.context(), MetalBackend.encoder(),
			geometry(), getTextureAtlasWrapper(), compositor()::terrain, MetalDhDefinition::lightmap, MetalDhDefinition::bind);
		return terrain;
	}
	public IDhApiVertexBufferWrapper createVboWrapper(String name) { return geometry().createBuffer(); }
	public IDhApiTerrainContainerUniformBufferWrapper createLodContainerUniformWrapper() { return new DhGeometry.Origin(); }

	// DH queries all of these before deciding which stages to run.
	private final IDhApiSsaoRenderer ssao = event -> compositor().ssao(event);
	private final IDhApiFogRenderer fog = (event, params) -> compositor().fog(event, params);
	private final IDhApiAntiAliasRenderer taa = event -> compositor().taa(event);
	private final IDhApiTestTriangleRenderer test = event -> compositor().testTriangle(event);
	public IDhApiSsaoRenderer getSsaoRenderer() { return ssao; }
	public IDhApiFogRenderer getFogRenderer() { return fog; }
	public IDhApiAntiAliasRenderer getAntiAliasRenderer() { return taa; }
	private final IDhApiVanillaFadeRenderer vanillaFade = event -> {
		if (compositor != null) compositor.fadeVanilla(event);
	};
	public IDhApiVanillaFadeRenderer getVanillaFadeRenderer() { return vanillaFade; }
	public IDhApiTestTriangleRenderer getTestTriangleRenderer() { return test; }
	private DhBoxes boxes() {
		if (boxes == null) boxes = new DhBoxes(MetalBackend.submission(), compositor(), MetalDhDefinition::lightmap);
		return boxes;
	}
	public IDhApiDebugWireframeRenderer getDebugWireframeRenderer() { return boxes(); }
	public IDhApiGenericRenderer getGenericRenderer() { return boxes(); }
	public IDhApiGenericObjectVertexBufferContainer createGenericObjectVboContainer() {
		return boxes().new Batch();
	}

	public synchronized void close() {
		if (boxes != null) boxes.close();
		boxes = null;
		if (terrain != null) terrain.close();
		if (compositor != null) compositor.close();
		if (atlas != null) atlas.close();
		if (geometry != null) geometry.close();
		terrain = null;
		compositor = null;
		atlas = null;
		geometry = null;
	}
}
