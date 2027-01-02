// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultedVertexConsumer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import mcopt.metal.compat.RigidBatch;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

@Mixin(BufferBuilder.class)
abstract class CreateBlockBuilderMixin extends DefaultedVertexConsumer implements RigidBatch.Destination {
	@Shadow private VertexFormat format;
	@Shadow private VertexFormat.Mode mode;
	@Shadow private int elementIndex;
	@Shadow private boolean indexOnly;
	@Shadow private boolean building;
	@Shadow private void ensureCapacity(int bytes) { throw new AssertionError(); }

	@Override public boolean mcopt$reserveRigid(int count) {
		if (!building || defaultColorSet || indexOnly || elementIndex != 0
				|| format != DefaultVertexFormat.BLOCK || mode != VertexFormat.Mode.QUADS) return false;
		// As after the last vanilla endVertex, leave space for the next vertex.
		ensureCapacity((count + 1) * 32);
		return true;
	}
}
