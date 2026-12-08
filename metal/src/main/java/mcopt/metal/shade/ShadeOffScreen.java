/*
 * Copyright 2026 mcopt-shade contributors
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package mcopt.metal.shade;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * (1.2.1) The pause menu's "Shaders..." with the shaders off (mcopt.shade=false): only the switch to turn them back on (at the
 * next start) and the support button. Loads none of the shading's classes, so mcopt runs exactly as upstream otherwise.
 */
public final class ShadeOffScreen extends OptionsSubScreen {
	public ShadeOffScreen(Screen lastScreen) {
		super(lastScreen, Minecraft.getInstance().options, Component.literal("Metal Shaders"));
	}

	@Override
	protected void init() {
		var list = this.addRenderableWidget(new ShadeOptionsList(this.minecraft, this.width, this.height));
		list.addHeader(Component.literal(ShadeLang.t("Los shaders están apagados: el juego usa mcopt 0.3 tal cual.",
			"The shaders are off: the game runs plain mcopt 0.3.")));
		list.addFullWidth(ShadeToggle.button(this.minecraft.gameDirectory.toPath()));
		this.addRenderableWidget(ShadeToggle.supportButton(this));
		this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, ignored -> this.onClose())
			.bounds(this.width / 2 - 75, this.height - 26, 150, 20).build());
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		super.render(graphics, mouseX, mouseY, partialTick);
		graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
	}
}
