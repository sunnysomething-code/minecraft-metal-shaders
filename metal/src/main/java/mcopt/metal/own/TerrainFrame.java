package mcopt.metal.own;

import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.MetalBuffer;
import mcopt.metal.MetalBufferSlice;
import mcopt.metal.MetalEncoder;
import mcopt.metal.blaze.BlazeTexture;
import mcopt.metal.blaze.ClipDepth;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/** The four constant buffers in own/terrain.metal, packed into one submission-owned allocation. */
final class TerrainFrame {
	final Vec3 pos;
	final BlockPos blockPos;
	final Matrix4fc projectionMatrix, viewRotationMatrix;
	final MetalBufferSlice projection, globals, terrain, fog;
	final long light, lightSampler;

	TerrainFrame(MetalEncoder encoder, Vec3 pos, Matrix4fc view, Matrix4fc projectionGL,
		BlazeTexture atlas, BlazeTexture lightmap, int width, int height) {
		this.pos = pos;
		blockPos = BlockPos.containing(pos);
		viewRotationMatrix = view;
		projectionMatrix = ClipDepth.reversedProjection(projectionGL, new Matrix4f());
		light = lightmap.handle();
		lightSampler = lightmap.sampler();
		try (var mapped = encoder.transientMemory().allocateGpuMapped(4 * 256, 256, MetalBuffer.USAGE_UNIFORM)) {
			projection = mapped.slice().slice(0, 64);
			globals = mapped.slice().slice(256, 48);
			terrain = mapped.slice().slice(512, 80);
			fog = mapped.slice().slice(768, 40);
			var bytes = mapped.data();
			projectionMatrix.get(0, bytes);
			bytes.position(256);
			bytes.putInt(blockPos.getX()).putInt(blockPos.getY()).putInt(blockPos.getZ()).putFloat(RenderSystem.getShaderGlintAlpha());
			bytes.putFloat((float)(blockPos.getX() - pos.x)).putFloat((float)(blockPos.getY() - pos.y))
				.putFloat((float)(blockPos.getZ() - pos.z)).putFloat(RenderSystem.getShaderGameTime());
			bytes.putFloat(width).putFloat(height).putInt(0).putInt(0);
			view.get(512, bytes);
			bytes.putInt(576, atlas.width()).putInt(580, atlas.height());
			bytes.position(768);
			for (float c : RenderSystem.getShaderFogColor()) bytes.putFloat(c);
			float start = RenderSystem.getShaderFogStart(), end = RenderSystem.getShaderFogEnd();
			// The target supplies one fog interval. Only the active distance metric contributes.
			boolean spherical = RenderSystem.getShaderFogShape().getIndex() == 0;
			bytes.putFloat(spherical ? start : 1e20f).putFloat(spherical ? end : 2e20f);
			bytes.putFloat(spherical ? 1e20f : start).putFloat(spherical ? 2e20f : end);
			bytes.putFloat(end).putFloat(end);
		}
	}
}
