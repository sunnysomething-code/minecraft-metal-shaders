package mcopt.metal;

/** Detect the optional DH mod without loading its classes during Fabric pre-launch. */
public final class DhCompat {
	public static final String MOD_ID = "distanthorizons";
	private DhCompat() {}

	public static boolean loaded() {
		try {
			return net.fabricmc.loader.api.FabricLoader.getInstance().isModLoaded(MOD_ID);
		} catch (Throwable t) {
			return false;
		}
	}

	public static String version() {
		try {
			return net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(MOD_ID)
				.map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("");
		} catch (Throwable t) {
			return "";
		}
	}

}
