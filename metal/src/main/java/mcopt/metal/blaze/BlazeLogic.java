// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.util.regex.Pattern;

/** The selection highlight uses OR_REVERSE. Fetch color zero in the fragment on Apple GPUs. */
final class BlazeLogic {
	private static final Pattern COLOR = Pattern.compile("(?:float4|half4)\\s+(\\w+)\\s*\\[\\[color\\(0\\)\\]\\]");
	private static final String[] OPS = {
		"uint4(0u)", "s & d", "s & ~d", "s", "~s & d", "d", "s ^ d", "s | d",
		"~(s | d)", "~(s ^ d)", "~d", "s | ~d", "~s", "~s | d", "~(s & d)", "uint4(255u)"
	};

	static SpirvStage.Source apply(SpirvStage.Source original, int operation) {
		var source = original.msl();
		var member = COLOR.matcher(source);
		String signature = "fragment " + original.entry() + "_out " + original.entry() + "(";
		int at = source.indexOf(signature);
		if (at < 0 || !member.find() || member.start() > at || !source.contains("return out;"))
			throw new IllegalArgumentException("A color logic operation requires a color output");
		int start = at + signature.length();
		String out = "out." + member.group(1);
		String result = "{ uint4 s = uint4(rint(saturate(" + out + ") * 255.0f)); "
			+ "uint4 d = uint4(rint(mcoptDestination * 255.0f)); "
			+ out + " = float4((" + OPS[operation - 0x1500] + ") & 255u) / 255.0f; return out; }";
		return new SpirvStage.Source(source.substring(0, start) + "float4 mcoptDestination [[color(0)]]"
			+ (source.charAt(start) == ')' ? "" : ", ") + source.substring(start).replace("return out;", result), original.entry());
	}

	private BlazeLogic() {}
}
