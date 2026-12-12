package mcopt.metal.mixin.chunk;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.serialization.Codec;
import mcopt.metal.chunk.ChunkOpt;
import mcopt.metal.chunk.FastPalette;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.PalettedContainer;
import net.minecraft.world.level.chunk.PalettedContainerRO;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Scope the fast codecs to disk sections. Other palette users keep their own codecs. */
@Mixin(ChunkSerializer.class)
abstract class PalettedContainerFactoryMixin {
	@ModifyExpressionValue(method = "<clinit>", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/level/chunk/PalettedContainer;codecRW(Lnet/minecraft/core/IdMap;Lcom/mojang/serialization/Codec;Lnet/minecraft/world/level/chunk/PalettedContainer$Strategy;Ljava/lang/Object;)Lcom/mojang/serialization/Codec;"))
	private static Codec<PalettedContainer<BlockState>> mcopt$blocks(Codec<PalettedContainer<BlockState>> original) {
		var strategy = PalettedContainer.Strategy.SECTION_STATES;
		return FastPalette.wrap(original, ChunkOpt.PARSE_FAST ? tag -> FastPalette.blockStates(tag, strategy) : tag -> null,
			ChunkOpt.SERIALIZE ? c -> FastPalette.encodeBlockStates(c, strategy) : null, "blocks");
	}

	@ModifyReturnValue(method = "makeBiomeCodec", at = @At("RETURN"))
	private static Codec<PalettedContainerRO<Holder<Biome>>> mcopt$biomes(Codec<PalettedContainerRO<Holder<Biome>>> original, Registry<Biome> registry) {
		var strategy = PalettedContainer.Strategy.SECTION_BIOMES;
		return FastPalette.wrap(original, ChunkOpt.PARSE_FAST ? tag -> FastPalette.biomes(tag, strategy, registry) : tag -> null,
			ChunkOpt.SERIALIZE ? c -> FastPalette.encodeBiomes(c, strategy, registry) : null, "biomes");
	}
}
