// SPDX-License-Identifier: Apache-2.0
package probe;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;

/** Non-shipping. Test CPM's active editor without a native OS file picker.
 * Use a new untitled project in the isolated instance. Editing stays in CPM.
 * Call from the render thread. Never block that thread waiting for a save. */
public final class CpmProjectProbe {
	private final Path project;
	private CompletableFuture<?> pending;
	private boolean saved;

	CpmProjectProbe(Path root, String run) {
		if (!run.matches("[0-9]+")) throw new IllegalArgumentException("Invalid run number");
		project = root.resolve(run + "-editor.cpmproject");
	}

	/** Complete a left click before the next render tick. CPM spinners
	 * auto-repeat while held. Never release into a newly opened screen. */
	static void click(Minecraft client, double u, double v) {
		var screen = client.screen;
		if (screen == null || !(u >= 0 && u < 1 && v >= 0 && v < 1))
			throw new IllegalArgumentException("Expected a normalized point on the active screen");
		double x = u * screen.width, y = v * screen.height;
		screen.mouseClicked(x, y, 0);
		if (client.screen == screen) screen.mouseReleased(x, y, 0);
	}

	void request(Object screen, String operation) throws Exception {
		if (screen == null || !Class.forName("com.tom.cpm.client.GuiBase").isInstance(screen))
			throw new IllegalStateException("Open CPM editor first");
		Object frame = screen.getClass().getMethod("getFrame").invoke(screen);
		if (!frame.getClass().getName().equals("com.tom.cpm.shared.editor.gui.EditorGui"))
			throw new IllegalStateException("Wrong CPM frame");
		Object editor = frame.getClass().getMethod("getEditor").invoke(frame);
		Class<?> type = editor.getClass();
		if (pending != null) {
			if (!pending.isDone()) {
				System.out.println("PROBE CPM busy");
				return;
			}
			pending.join(); // Already completed. Propagate any asynchronous error.
			pending = null;
		}
		switch (operation) {
			case "state" -> {
				List<?> roots = (List<?>)type.getField("elements").get(editor);
				int children = 0;
				for (Object root : roots)
					children += ((List<?>)root.getClass().getField("children").get(root)).size();
				System.out.println("PROBE CPM roots=" + roots.size() + " children=" + children
					+ " dirty=" + type.getField("dirty").getBoolean(editor)
					+ " saved=" + (saved && Files.isRegularFile(project)));
			}
			case "save", "load" -> {
				if (operation.equals("save")) {
					if (saved || Files.exists(project) || Files.isSymbolicLink(project)
							|| type.getField("file").get(editor) != null)
						throw new IllegalStateException("Expected a fresh disposable project");
					saved = true;
				} else if (!saved || Files.isSymbolicLink(project) || !Files.isRegularFile(project)) {
					throw new IllegalStateException("Expected this run's project");
				}
				pending = (CompletableFuture<?>)type.getMethod(operation, File.class).invoke(editor, project.toFile());
			}
			case "undo", "redo" -> type.getMethod(operation).invoke(editor);
			default -> throw new IllegalArgumentException(operation);
		}
	}
}
