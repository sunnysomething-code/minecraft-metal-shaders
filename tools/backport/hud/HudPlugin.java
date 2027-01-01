// SPDX-License-Identifier: Apache-2.0
package mcopt.compat.hud.mixin;

import java.util.List;
import java.util.Set;
import java.util.HashSet;
import mcopt.compat.hud.HudState;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class HudPlugin implements IMixinConfigPlugin {
	private final Set<String> supported = new HashSet<>();

	public void onLoad(String name) {
		for (var method : HudState.class.getDeclaredMethods())
			if (method.getName().startsWith("gl")) supported.add(method.getName() + Type.getMethodDescriptor(method));
	}

	public void postApply(String name, ClassNode target, String mixin, IMixinInfo info) {
		if (mixin.endsWith(".DhQueueMixin")) return;
		if (name.equals("net.minecraft.class_442")) {
			// TitleScreen.init runs on the render thread with fonts available.
			// Jade owns and memoizes the wrapper. Let its normal accessor do
			// the initial construction before the first in-world tooltip.
			for (var method : target.methods) {
				if (!method.name.equals("method_25426") || !method.desc.equals("()V")) continue;
				var warm = new InsnList();
				warm.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "snownee/jade/overlay/DisplayHelper",
					"font", "()Lnet/minecraft/class_327;", false));
				warm.add(new InsnNode(Opcodes.POP));
				method.instructions.insert(warm);
				return;
			}
			throw new IllegalStateException("Missing 1.20.1 title screen init");
		}
		if (name.equals(mcopt.compat.hud.LeafTint.TARGET)) {
			if (mcopt.compat.hud.LeafTint.directFallback(target))
				System.out.println("[mcopt] VanillaBackport dry foliage uses the original tint function directly");
			return;
		}
		if (name.equals("net.minecraft.class_1948")) {
			mcopt.compat.hud.WorldScratch.consumeSpawnArguments(target);
			return;
		}
		if (name.equals("net.minecraft.class_702")) {
			mcopt.compat.hud.WorldScratch.releaseParticles(target);
			return;
		}
		if (name.equals("net.minecraft.class_757")) {
			mcopt.compat.hud.ReloadOwnership.registerOnce(target);
			return;
		}
		if (name.equals("io.wispforest.owo.shader.BlurProgram"))
			mcopt.compat.hud.ReloadOwnership.replaceBlurInput(target);
		if (mixin.endsWith(".CatnipStencilMixin")) {
			mcopt.compat.hud.CatnipStencil.apply(target);
			return;
		}
		if (mixin.endsWith(".ModelOpenMixin") || mixin.endsWith(".ReaderBufferMixin")) return;
		if (mixin.endsWith(".ResourceStackMixin") || mixin.endsWith(".CreateLightingMixin") || mixin.endsWith(".ModelReaderMixin")
				|| mixin.endsWith(".SlotReaderMixin") || mixin.endsWith(".ObjReaderMixin")) return;
		if (mixin.endsWith(".CreateBufferMixin")) {
			mcopt.compat.hud.CreateBufferPath.selectMetalPath(target);
			return;
		}
		for (var method : target.methods) {
			// The composite wrapper has already merged into Minecraft at this priority.
			if (target.name.equals("net/minecraft/class_310") && !method.name.contains("runTick_blitToScreen")) continue;
			// Moonlight wraps DynamicTexture.upload. Only replace its final GL mip generation.
			// Keep the original map flag, texture allocation, level count and pixel transfer.
			boolean map = target.name.equals("net/minecraft/class_1043");
			if (map && !method.name.contains("forceMipMap")) continue;
			for (var insn : method.instructions) {
				if (!(insn instanceof MethodInsnNode call) || call.getOpcode() != Opcodes.INVOKESTATIC
						|| !call.owner.startsWith("org/lwjgl/opengl/GL")) continue;
				if (map && !(call.owner.equals("org/lwjgl/opengl/GL30")
						&& call.name.equals("glGenerateMipmap") && call.desc.equals("(I)V"))) continue;
				if (!supported.contains(call.name + call.desc))
					throw new IllegalStateException("Unexpected HUD operation in " + name + ": " + call.name + call.desc);
				call.owner = Type.getInternalName(HudState.class);
			}
		}
	}
	public void preApply(String name, ClassNode target, String mixin, IMixinInfo info) {}
	public String getRefMapperConfig() { return null; }
	public boolean shouldApplyMixin(String name, String mixin) {
		if (mixin.endsWith(".DhQueueMixin"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("distanthorizons")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("3.4.0")).orElse(false);
		if (name.equals("net.minecraft.class_442"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("jade")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("11.13.3+fabric")).orElse(false);
		if (name.equals(mcopt.compat.hud.LeafTint.TARGET))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("vanillabackport")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("1.2.2")).orElse(false);
		if (name.equals("net.minecraft.class_1948"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("porting_lib_entity")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("2.3.15+1.20.1")).orElse(false);
		if (name.equals("net.minecraft.class_702"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("smart_particles")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("0.91.10")).orElse(false);
		if (name.equals("net.minecraft.class_757"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("fabric-rendering-v1")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("3.0.10+54550fb677")).orElse(false);
		if (mixin.endsWith(".ResourceStackMixin"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("fabric-resource-loader-v0")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("0.11.13+1252e76c77")).orElse(false);
		if (mixin.endsWith(".ObjReaderMixin"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("porting_lib_obj_loader")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("2.3.13+1.20.1")).orElse(false);
		if (mixin.endsWith(".SlotReaderMixin"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("trinkets")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("3.7.2")).orElse(false);
		if (mixin.endsWith(".ModelReaderMixin") || (mixin.endsWith(".ModelOpenMixin")
				&& !name.equals("net.minecraft.class_1092")))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("porting_lib_models")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("2.3.13+1.20.1")).orElse(false);
		if (name.equals("io.wispforest.owo.shader.BlurProgram"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("owo")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("0.11.2+1.20")).orElse(false);
		if (name.equals("com.tom.cpm.client.Panel3dImpl"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("cpm")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("0.6.27a")).orElse(false);
		if (name.equals("net.minecraft.class_1043") || name.endsWith(".FrameBufferBackedDynamicTexture"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("moonlight")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("1.20-2.16.39")).orElse(false);
		if (mixin.endsWith(".ArmorLayerMixin"))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("armor_model_api")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("1.0.0+1.20.1")).orElse(false);
		if (mixin.endsWith(".CatnipStencilMixin") || (mixin.endsWith(".CreateLightingMixin") && name.endsWith(".ShadeSeparatingSuperByteBuffer")))
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("ponder")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("1.0.91")).orElse(false);
		if (mixin.endsWith(".CreateLightingMixin")) return supportedCreateBetterFps();
		if (!mixin.endsWith(".CreateBufferMixin")) return true;
		return supportedCreateBetterFps();
	}

	private static boolean supportedCreateBetterFps() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("createbetterfps")
			.map(mod -> mod.getMetadata().getVersion().getFriendlyString().equals("1.1.2")).orElse(false);
	}
	public void acceptTargets(Set<String> own, Set<String> other) {}
	public List<String> getMixins() { return null; }
}
