package mcopt.metal;


/** Render state and Metal argument table for original native pipelines. */
public final class MetalConst {
	/** Buffer argument table layout shared by every translated shader. */
	static final int PUSH_CONSTANTS_INDEX = 26;
	static final int VERTEX_BUFFER_BASE = 27;

	public enum Compare { NEVER_PASS, LESS_THAN, EQUAL, LESS_THAN_OR_EQUAL, GREATER_THAN, NOT_EQUAL, GREATER_THAN_OR_EQUAL, ALWAYS_PASS }

	public enum Factor { ZERO, ONE, SRC_COLOR, ONE_MINUS_SRC_COLOR, SRC_ALPHA, ONE_MINUS_SRC_ALPHA, DST_COLOR, ONE_MINUS_DST_COLOR, DST_ALPHA, ONE_MINUS_DST_ALPHA, SRC_ALPHA_SATURATE, CONSTANT_COLOR, ONE_MINUS_CONSTANT_COLOR, CONSTANT_ALPHA, ONE_MINUS_CONSTANT_ALPHA }

	public enum Blend { ADD, SUBTRACT, REVERSE_SUBTRACT, MIN, MAX }

	public enum Topology { POINTS, DEBUG_LINES, DEBUG_LINE_STRIP, LINES, TRIANGLES, QUADS, TRIANGLE_STRIP, TRIANGLE_FAN }

	public enum Address { CLAMP_TO_EDGE, REPEAT }

	public enum Filter { NEAREST, LINEAR }

	private MetalConst() {
	}

	static int pixelFormat(MetalFormat format) { return format.pixelFormat(); }

	static int vertexFormat(MetalFormat format) { return format.vertexFormat(); }

	static int compare(MetalConst.Compare op) {
		return switch (op) {
			case NEVER_PASS -> 0;
			case LESS_THAN -> 1;
			case EQUAL -> 2;
			case LESS_THAN_OR_EQUAL -> 3;
			case GREATER_THAN -> 4;
			case NOT_EQUAL -> 5;
			case GREATER_THAN_OR_EQUAL -> 6;
			case ALWAYS_PASS -> 7;
		};
	}

	static int blendFactor(MetalConst.Factor factor) {
		return switch (factor) {
			case ZERO -> 0;
			case ONE -> 1;
			case SRC_COLOR -> 2;
			case ONE_MINUS_SRC_COLOR -> 3;
			case SRC_ALPHA -> 4;
			case ONE_MINUS_SRC_ALPHA -> 5;
			case DST_COLOR -> 6;
			case ONE_MINUS_DST_COLOR -> 7;
			case DST_ALPHA -> 8;
			case ONE_MINUS_DST_ALPHA -> 9;
			case SRC_ALPHA_SATURATE -> 10;
			case CONSTANT_COLOR -> 11;
			case ONE_MINUS_CONSTANT_COLOR -> 12;
			case CONSTANT_ALPHA -> 13;
			case ONE_MINUS_CONSTANT_ALPHA -> 14;
		};
	}

	static int blendOp(MetalConst.Blend op) {
		return switch (op) {
			case ADD -> 0;
			case SUBTRACT -> 1;
			case REVERSE_SUBTRACT -> 2;
			case MIN -> 3;
			case MAX -> 4;
		};
	}

	/** MTLPrimitiveType. Quads and thick lines arrive pre-expanded into indexed triangles; 5 marks a fan, which mcmetal.m re-indexes into triangles. */
	static int primitive(MetalConst.Topology topology) {
		return switch (topology) {
			case POINTS -> 0;
			case DEBUG_LINES -> 1;
			case DEBUG_LINE_STRIP -> 2;
			case LINES, TRIANGLES, QUADS -> 3;
			case TRIANGLE_STRIP -> 4;
			case TRIANGLE_FAN -> 5;
		};
	}

	/** MTLPrimitiveTopologyClass: point 1, line 2, triangle 3. */
	static int topologyClass(MetalConst.Topology topology) {
		return switch (primitive(topology)) {
			case 0 -> 1;
			case 1, 2 -> 2;
			default -> 3;
		};
	}

	static int addressMode(MetalConst.Address mode) {
		return switch (mode) {
			case CLAMP_TO_EDGE -> 0;
			case REPEAT -> 2;
		};
	}

	static int filter(MetalConst.Filter mode) {
		return mode == MetalConst.Filter.LINEAR ? 1 : 0;
	}
}
