// SPDX-License-Identifier: Apache-2.0
package probe;

import java.lang.reflect.Proxy;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Disposable production fixture. Exercise the mods' actual callbacks without compiling against redistributed JARs. */
public final class MaskScreen extends Screen {
	private final Object[] icons;
	private final Class<?> parent, surface, context;
	private final Object blur, panel;
	private boolean printed;

	public MaskScreen(boolean withBlur) throws ReflectiveOperationException {
		super(Component.literal("Mask checks"));
		Class<?> rail = Class.forName("com.railwayteam.railways.registry.CRIcons");
		Class<?> ponder = Class.forName("net.createmod.ponder.enums.PonderGuiTextures");
		icons = new Object[] { icon(rail, "I_FAVORITE"), icon(rail, "I_FAVORITED"), icon(rail, "I_SWAP_TRACKS"),
			icon(ponder, "ICON_PONDER_LEFT"), icon(ponder, "ICON_PONDER_REPLAY"), icon(ponder, "ICON_PONDER_RIGHT") };
		parent = Class.forName("io.wispforest.owo.ui.core.ParentComponent");
		surface = Class.forName("io.wispforest.owo.ui.core.Surface");
		context = Class.forName("io.wispforest.owo.ui.core.OwoUIDrawContext");
		blur = withBlur ? surface.getMethod("blur", float.class, float.class).invoke(null, 3f, 12f) : null;
		panel = Proxy.newProxyInstance(parent.getClassLoader(), new Class[]{parent}, (obj, method, args) -> switch(method.getName()) {
			case "x", "y" -> 0;
			case "width" -> width / 2;
			case "height" -> height;
			default -> throw new IllegalStateException(method.toString());
		});
	}

	private static Object icon(Class<?> type, String name) throws ReflectiveOperationException {
		return type.getMethod("asStencil").invoke(type.getField(name).get(null));
	}

	@Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partial) {
		try {
			// A high-frequency patch straddles the blur boundary.
			for (int x = -24; x < 24; x += 2)
				graphics.fill(width/2+x, 12, width/2+x+1, 40, 0xffffffff);
			graphics.flush();
			if (blur != null) surface.getMethod("draw", context, parent).invoke(blur,
				context.getMethod("of", GuiGraphics.class).invoke(null, graphics), panel);
			graphics.fill(width/2-86, height/2-20, width/2+86, height/2+20, 0xffc5d9e9);
			for (int i = 0; i < icons.length; ++i) {
				Object icon = icons[i];
				icon.getClass().getMethod("at", float.class, float.class).invoke(icon, width/2f-78+i*28, height/2f-8);
				icon.getClass().getMethod("render", GuiGraphics.class).invoke(icon, graphics);
			}
			graphics.fill(width/2-86, height/2+20, width/2+86, height/2+23, 0xff20db80);
			graphics.flush();
			if (!printed) System.out.println("PROBE Railways and Ponder icons drawn, owo blur=" + (blur != null));
			printed = true;
		} catch (ReflectiveOperationException ex) {
			throw new IllegalStateException(ex);
		}
	}
}
