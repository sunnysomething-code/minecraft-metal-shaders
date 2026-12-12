// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.blaze;

import java.nio.IntBuffer;
import java.util.List;

/** Immutable Metal vertex descriptor. Buffer storage and bind offsets can change independently of the PSO. */
public record BlazeVertexLayout(List<Integer> strides, List<Attribute> attributes) {
	static final int BUFFER = 27;
	public record Attribute(int location, int stream, int offset, int format) {}
	public BlazeVertexLayout {
		strides = List.copyOf(strides);
		attributes = List.copyOf(attributes);
	}

	int descriptorWords() { return 2 + strides.size() * 3 + attributes.size() * 4; }
	void write(IntBuffer out) {
		out.put(strides.size());
		for (int i = 0; i < strides.size(); i++) out.put(BUFFER + i).put(strides.get(i)).put(0);
		out.put(attributes.size());
		for (var a : attributes) out.put(a.location).put(BUFFER + a.stream).put(a.offset).put(a.format);
	}

	static int scalarSize(int type) {
		return switch (type) {
			case 5120, 5121 -> 1; case 5122, 5123, 5131 -> 2; case 5124, 5125, 5126 -> 4;
			default -> throw new IllegalArgumentException("Unsupported vertex scalar type " + type);
		};
	}

	public static int metalFormat(int type, int n, boolean normalized) {
		if (n < 1 || n > 4) throw new IllegalArgumentException("Invalid vertex component count " + n);
		return switch (type) {
			case 5126 -> 27 + n;
			case 5131 -> n == 1 ? 53 : 23 + n;
			case 5124 -> 31 + n;
			case 5125 -> 35 + n;
			case 5121 -> n == 1 ? (normalized ? 47 : 45) : (normalized ? 5 : -1) + n;
			case 5120 -> n == 1 ? (normalized ? 48 : 46) : (normalized ? 8 : 2) + n;
			case 5123 -> n == 1 ? (normalized ? 51 : 49) : (normalized ? 17 : 11) + n;
			case 5122 -> n == 1 ? (normalized ? 52 : 50) : (normalized ? 20 : 14) + n;
			default -> throw new IllegalArgumentException("Unsupported vertex format " + type);
		};
	}
}
