// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.shade;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Scrolling shader settings with section headers and two half-width controls per row. */
final class ShadeOptionsList extends ContainerObjectSelectionList<ShadeOptionsList.Row> {
	private static final int COLUMN_GAP = 10;

	ShadeOptionsList(Minecraft minecraft, int width, int height) {
		super(minecraft, width, height, 32, height - 32, 24);
		this.centerListVertically = false;
		setRenderBackground(false);
		setRenderTopAndBottom(false);
	}

	@Override
	public int getRowWidth() {
		return Math.min(310, Math.max(1, this.width - 32));
	}

	@Override
	protected int getScrollbarPosition() {
		return getRowRight() + 5;
	}

	void addHeader(Component caption) {
		addEntry(new Row(caption, List.of()));
	}

	void addOptions(List<? extends OptionInstance<?>> options) {
		int width = columnWidth();
		List<AbstractWidget> widgets = new ArrayList<>(options.size());
		for (OptionInstance<?> option : options) {
			widgets.add(option.createButton(this.minecraft.options, 0, 0, width));
		}
		addButtons(widgets);
	}

	void addButtons(List<? extends AbstractWidget> buttons) {
		int width = columnWidth();
		for (int i = 0; i < buttons.size(); i += 2) {
			var row = buttons.subList(i, Math.min(i + 2, buttons.size()));
			for (AbstractWidget widget : row) widget.setWidth(width);
			addEntry(new Row(null, List.copyOf(row)));
		}
	}

	void addFullWidth(AbstractWidget widget) {
		widget.setWidth(getRowWidth());
		addEntry(new Row(null, List.of(widget)));
	}

	private int columnWidth() {
		return Math.max(1, (getRowWidth() - COLUMN_GAP) / 2);
	}

	final class Row extends ContainerObjectSelectionList.Entry<Row> {
		private final @Nullable Component header;
		private final List<AbstractWidget> widgets;

		Row(@Nullable Component header, List<AbstractWidget> widgets) {
			this.header = header;
			this.widgets = widgets;
		}

		@Override
		public void render(GuiGraphics graphics, int index, int y, int x, int width, int height,
				int mouseX, int mouseY, boolean hovered, float partialTick) {
			if (header != null) {
				graphics.drawString(minecraft.font, header, x, y + 6, 0xFFFFFF);
			}
			for (int i = 0; i < widgets.size(); i++) {
				var widget = widgets.get(i);
				widget.setX(x + i * (columnWidth() + COLUMN_GAP));
				widget.setY(y);
				widget.render(graphics, mouseX, mouseY, partialTick);
			}
		}

		@Override
		public List<AbstractWidget> children() { return widgets; }

		@Override
		public List<AbstractWidget> narratables() { return widgets; }
	}
}
