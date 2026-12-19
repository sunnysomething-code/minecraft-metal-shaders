// SPDX-License-Identifier: Apache-2.0
package probe;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.FloatBuffer;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import org.lwjgl.BufferUtils;
import mcopt.metal.MetalBackend;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * Optional render-thread checks for the disposable 1.20.1 production probe.
 * Compile in named mappings and remap with the probe. Never package this in the client.
 * Invoke between frames with the HUD adapter active, outside a render batch.
 */
public final class PackRenderChecks {
	private PackRenderChecks() {}

	public static void armor() throws ReflectiveOperationException {
		var layers = Class.forName("net.rpg_foundation.armor_api.client.layer.ArmorRenderLayers");
		var id = new ResourceLocation("minecraft", "textures/block/iron_block.png");
		var burn = (RenderType)layers.getMethod("radiantBurn", ResourceLocation.class).invoke(null, id);
		var state = MetalBackend.targets().raster;
		for (int i = 0; i < 32; i++) {
			burn.setupRenderState();
			try {
				if (!state.blend || state.blendSourceRgb() != 1 || state.blendDestinationRgb() != 1)
					throw new AssertionError("radiantBurn did not establish additive blending");
			} finally {
				burn.clearRenderState();
			}
			if (state.blend || state.blendSourceRgb() != 770 || state.blendDestinationRgb() != 771)
				throw new AssertionError("radiantBurn did not restore default blending");
		}
	}

	// Every tile boundary is a multiple of 8, so three levels of filtering must
	// preserve each solid tile exactly. Change one colour to catch stale uploads.
	private static int color(int x, int y, int value) {
		return (((x >> 5) ^ (y >> 5)) & 1) == 0 ? value : 0xff093887;
	}

	public static void mapMipmaps() throws ReflectiveOperationException {
		var moonlight = Class.forName("net.mehvahdjukaar.moonlight.core.MoonlightClient");
		var toggle = moonlight.getMethod("setMipMap", boolean.class);
		var original = moonlight.getMethod("isMapMipMap").invoke(null);
		toggle.invoke(null, true);
		try (var map = new DynamicTexture(128, 128, false)) {
			for (int value : new int[] {0xff284996, 0xff438f11}) {
				var pixels = map.getPixels();
				for (int y = 0; y < 128; y++)
					for (int x = 0; x < 128; x++) pixels.setPixelRGBA(x, y, color(x, y, value));
				map.upload();
				map.bind();
				if (MetalBackend.targets().currentImage().levels() != 4)
					throw new AssertionError("Expected Moonlight maps_mipmap=3");
				for (int level = 1; level <= 3; level++) {
					try (var mip = new NativeImage(128 >> level, 128 >> level, false)) {
						mip.downloadTexture(level, false);
						for (int y = 0; y < mip.getHeight(); y++)
							for (int x = 0; x < mip.getWidth(); x++)
								if (mip.getPixelRGBA(x, y) != color(x << level, y << level, value))
									throw new AssertionError("Wrong map texel at level " + level + ", " + x + ", " + y);
					}
				}
			}
		} finally {
			toggle.invoke(null, original);
		}
	}

	/** Exercise the actual Moonlight PNG writer and the CPM framebuffer read contract. */
	public static void export(Path directory) throws Exception {
		Class.forName("com.tom.cpm.client.Panel3dImpl");
		var hud = Class.forName("mcopt.compat.hud.HudState");
		var reader = hud.getMethod("glReadPixels", int.class, int.class, int.class,
			int.class, int.class, int.class, FloatBuffer.class);
		var type = Class.forName("net.mehvahdjukaar.moonlight.api.client.texture_renderer.FrameBufferBackedDynamicTexture");
		var newImage = type.getConstructor(ResourceLocation.class, int.class, int.class, Consumer.class);
		var targets = MetalBackend.targets();
		int oldRead = targets.readFramebuffer(), oldDraw = targets.drawFramebuffer();
		try (var image = (AutoCloseable)newImage.newInstance(new ResourceLocation("probe", "export"), 16, 8, null)) {
			var target = (RenderTarget)type.getMethod("getFrameBuffer").invoke(image);
			target.setClearColor(1, 0.5f, 0, 1);
			target.clear(false);
			var save = type.getMethod("saveTextureToFile", Path.class, String.class);
			var paths = (List<?>)save.invoke(image, directory, "test");
			var png = ImageIO.read(((Path)paths.get(0)).toFile());
			if (png.getWidth() != 16 || png.getHeight() != 8) throw new AssertionError("Export size");
			for (int y = 0; y < 8; y++)
				for (int x = 0; x < 16; x++) {
					int c = png.getRGB(x, y);
					if (c != 0xffff8000 && c != 0xffff7f00) throw new AssertionError("ARGB " + Integer.toHexString(c));
				}
			targets.bind(0x8CA8, target.frameBufferId);
			var rgb = BufferUtils.createFloatBuffer(20);
			rgb.position(1).limit(19);
			reader.invoke(null, 1, 2, 3, 2, 6407, 5126, rgb);
			if (rgb.position() != 1 || rgb.get(0) != 0) throw new AssertionError("Buffer position");
			for (int i = 1; i < 19; i += 3)
				if (rgb.get(i) != 1 || Math.abs(rgb.get(i + 1) - 0.5f) > .003f || rgb.get(i + 2) != 0)
					throw new AssertionError("RGB subregion");
		} finally {
			targets.bind(0x8CA8, oldRead);
			targets.bind(0x8CA9, oldDraw);
		}
	}
}
