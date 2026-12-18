// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.shade;

/** Lighting inputs for the 1.20.1 world pipelines. Never change the projected geometry. */
public final class WorldVertex {
	private static final String ENTRY = "vertex main0_out main0(";
	private static final String VIEW = "constant float4x4& mcoptView [[buffer(16)]]";

	private WorldVertex() {}

	// The first matrix of the already bound ShadeFrame is the orthonormal camera rotation.
	// LevelRenderer bakes it into the entity pose stack. Particles can instead carry it in
	// ModelViewMat. Go through view space once, then multiply on the right by the view
	// matrix (its transpose for column vectors). Translation applies only to positions.
	public static boolean legacy(String msl) {
		return msl.contains("constant float4x4& ProjMat [[buffer(")
			&& msl.contains("constant float4x4& ModelViewMat [[buffer(") && msl.contains("in.Position");
	}

	public static String bind(String msl) {
		return msl.contains(VIEW) ? msl : msl.replace(ENTRY, ENTRY + VIEW + ", ");
	}

	public static String position(String msl) {
		String local = msl.contains("constant float3& ChunkOffset [[buffer(") ? "in.Position + ChunkOffset" : "in.Position";
		return "((ModelViewMat * float4(" + local + ", 1.0)) * mcoptView).xyz";
	}

	public static String normal(String local) {
		return local.equals("in.Normal") ? "((ModelViewMat * float4(in.Normal, 0.0)) * mcoptView).xyz" : local;
	}
}
