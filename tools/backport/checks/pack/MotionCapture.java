// SPDX-License-Identifier: Apache-2.0
package probe;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.player.LocalPlayer;

/** Render-thread probe only. Arm after the existing camera, DH and exposure checks.
 * Keep readback out of timing results. Defer PNG encoding until the last frame. */
public final class MotionCapture {
	private final NativeImage[] frames = new NativeImage[6];
	private LocalPlayer player;
	private Path prefix;
	private int count;
	private float yaw, previousYaw, step;

	public boolean active() { return player != null; }

	public void arm(Minecraft mc, Path prefix, float step) {
		if (active() || mc.player == null || !Float.isFinite(step) || Math.abs(step) > 1)
			throw new IllegalStateException("Invalid motion sequence");
		var target = mc.getMainRenderTarget();
		if ((long) target.width * target.height > 1920 * 1080)
			throw new IllegalStateException("Capture exceeds 1080p budget");
		this.prefix = prefix;
		this.step = step;
		player = mc.player;
		yaw = player.getYRot();
		previousYaw = player.yRotO;
		count = 0;
	}

	public void frame(Minecraft mc) {
		if (!active()) return;
		boolean more = false;
		try {
			var target = mc.getMainRenderTarget();
			if (mc.player != player || mc.getOverlay() != null || mc.screen != null
					|| (long) target.width * target.height > 1920 * 1080
					|| (count > 0 && (target.width != frames[0].getWidth() || target.height != frames[0].getHeight()))) {
				System.out.println("PROBE motion invalidated " + prefix.getFileName());
				return;
			}
			long now = System.nanoTime();
			float angle = mc.gameRenderer.getMainCamera().getYRot();
			frames[count] = Screenshot.takeScreenshot(target);
			System.out.println("PROBE motion " + prefix.getFileName() + " frame=" + count + " ns=" + now + " yaw=" + angle);
			if (++count < frames.length) {
				if (step != 0) {
					player.setYRot(yaw + count * step);
					player.yRotO = player.getYRot();
				}
				more = true;
				return;
			}
			for (int i = 0; i < count; i++)
				frames[i].writeToFile(prefix.resolveSibling(prefix.getFileName() + "-" + i + ".png"));
			System.out.println("PROBE motion complete " + prefix.getFileName());
		} catch (IOException e) {
			throw new IllegalStateException("Motion capture failed", e);
		} finally {
			if (!more) close();
		}
	}

	public void close() {
		if (player != null && step != 0) {
			player.setYRot(yaw);
			player.yRotO = previousYaw;
		}
		player = null;
		for (int i = 0; i < frames.length; i++) {
			if (frames[i] != null) frames[i].close();
			frames[i] = null;
		}
	}
}
