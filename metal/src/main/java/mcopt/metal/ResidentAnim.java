package mcopt.metal;

/** -Dmcopt.metal.residentAnim: keep animated atlas storage and scratch pages resident. */
public final class ResidentAnim {
	public static final boolean ON = Boolean.getBoolean("mcopt.metal.residentAnim");

	private ResidentAnim() {
	}
}
