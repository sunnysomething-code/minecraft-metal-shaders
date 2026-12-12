package mcopt.metal.own;

import com.mojang.blaze3d.systems.RenderSystem;
import mcopt.metal.MetalBackend;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ShaderInstance;
import java.util.Map;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HexFormat;
import net.minecraft.client.Minecraft;

/** Exact opt-in removal of a HUD vignette whose packed RGB is zero. No texture-dependent or rounded-positive-source skip. */
public final class OwnVignette {
	private static final boolean ON = Boolean.getBoolean("mcopt.own.vignetteNoop");
	private static final boolean CHECK = ON || OwnProbe.ON;
	public static boolean drawing;
	private static ShaderInstance lastShader;
	private static boolean verified;
	private static final boolean AUDIT = Boolean.getBoolean("mcopt.own.vignetteAudit");
	private static int lastColor;
	private static long calls, skips;
	private static boolean lastSkipped;
	private static boolean announced;

	private OwnVignette() { }

	/** Shader reload creates a new instance. Check its program and both stages once. */
	private static boolean vanilla(ShaderInstance shader) {
		if (shader == null || shader != GameRenderer.getPositionTexShader()) return false;
		if (lastShader != shader) {
			lastShader = shader;
			verified = matches("position_tex.json", "293661940f1cff63d50f4ccd635eef023b79b0d26cac649c48d4aae3b0349ac5")
				&& matches("position_tex.vsh", "9a029736938d0e93ae8178acd911ac04dba796f0c27ae29d0bb110ece0af745d")
				&& matches("position_tex.fsh", "07a6a1508ff305cdaf34f03b1e186ac4dfc12fff8fe9f97677e2eeffb36cef22");
		}
		return verified;
	}

	private static boolean matches(String file, String expected) {
		try (InputStream in = Minecraft.getInstance().getResourceManager().open(new net.minecraft.resources.ResourceLocation("shaders/core/" + file))) {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(in.readAllBytes())).equals(expected);
		} catch (Exception e) {
			return false;
		}
	}

	public static Map<String, Object> audit() {
		return Map.of("calls", calls, "skips", skips, "lastColor", String.format("%08x", lastColor),
			"lastSkipped", lastSkipped, "shaderGuard", verified, "enabled", AUDIT);
	}

	public static boolean skip(ShaderInstance shader) {
		if (!CHECK || !MetalBackend.active()) return false;
		float[] rgb = RenderSystem.getShaderColor();
		if (AUDIT) {
			calls++;
			lastColor = 0xff000000 | Math.round(rgb[0] * 255) << 16 | Math.round(rgb[1] * 255) << 8 | Math.round(rgb[2] * 255);
			lastSkipped = false;
		}
		if (!OwnProbe.bool("vignetteNoop", ON) || rgb[0] != 0 || rgb[1] != 0 || rgb[2] != 0
				|| OwnTerrain.get() == null || !vanilla(shader)) return false;
		var targets = MetalBackend.targets();
		var state = targets.raster;
		var blend = state.color(0, targets.colorMask());
		// 1.20.1 can replace destination alpha here. Black RGB alone is insufficient.
		if (state.depthTest || !blend.blend() || blend.equation() != 0 || blend.srcRgb() != 0 || blend.dstRgb() != 3
				|| ((blend.mask() & 1) != 0 && (blend.srcAlpha() != 0 || blend.dstAlpha() != 1))) return false;
		if (AUDIT) { skips++; lastSkipped = true; }
		if (!announced) {
			announced = true;
			System.out.println("mcopt-own vignetteNoop: skipped exact black-source HUD draw");
		}
		return true;
	}
}
