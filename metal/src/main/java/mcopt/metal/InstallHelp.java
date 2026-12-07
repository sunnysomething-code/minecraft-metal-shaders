package mcopt.metal;

import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import javax.swing.JOptionPane;

/** The jar's Main-Class: someone ran (double-clicked) the mod jar, so explain that it's a mod and how to install it. */
public final class InstallHelp {
	private InstallHelp() {
	}

	public static void main(String[] args) {
		String version = InstallHelp.class.getPackage().getImplementationVersion();
		String json = modJson();
		String name = modName(json);
		String text = name + (version == null ? "" : " " + version) + " runs with Fabric for Minecraft Java Edition 1.20.1.\n\n"
			+ "Use an Apple Silicon Mac with macOS 15 or newer and ARM64 Java 17.\n"
			+ "Install Fabric Loader 0.19.5 or newer. Add this JAR and Fabric API 0.92.13+1.20.1 to your instance's mods folder.\n"
			+ "Remove Sodium and Iris from that instance. See BACKPORT_STATUS.md for compatibility and validation.";
		System.out.println(text);
		if (!GraphicsEnvironment.isHeadless()) {
			JOptionPane.showMessageDialog(null, text, name, JOptionPane.INFORMATION_MESSAGE);
		}
	}

	/** This jar's fabric.mod.json ("" if it can't be read). */
	private static String modJson() {
		try (InputStream in = InstallHelp.class.getResourceAsStream("/fabric.mod.json")) {
			return in == null ? "" : new String(in.readAllBytes(), StandardCharsets.UTF_8);
		} catch (Exception e) {
			return "";
		}
	}

	/** The mod's "name" as Fabric shows it (its refusal dialogs use it too), so the dialog calls the jar what Fabric does. */
	private static String modName(String json) {
		int at = json.indexOf("\"name\"");
		int colon = at < 0 ? -1 : json.indexOf(':', at), open = colon < 0 ? -1 : json.indexOf('"', colon), close = open < 0 ? -1 : json.indexOf('"', open + 1);
		return close > open + 1 ? json.substring(open + 1, close) : "mcopt";
	}
}
