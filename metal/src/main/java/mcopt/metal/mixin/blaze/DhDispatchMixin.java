// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.mixin.blaze;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;

/** The optional 3.4.0 OpenGL service includes three VAO implementations, one using raw JNI dispatch. */
@Pseudo
@Mixin(remap = false, targets = {
	"com.seibel.distanthorizons.lwjgl.lwjgl3.LWJGL3Service",
	"com.seibel.distanthorizons.lwjgl.lwjgl3.LWJGL3DebugSupport",
	"com.seibel.distanthorizons.lwjgl.lwjgl3.LWJGL3Service$VAOMode$1",
	"com.seibel.distanthorizons.lwjgl.lwjgl3.LWJGL3Service$VAOMode$2",
	"com.seibel.distanthorizons.lwjgl.lwjgl3.LWJGL3Service$VAOMode$3"
})
abstract class DhDispatchMixin {}
