// SPDX-License-Identifier: Apache-2.0
package mcopt.metal;

/** Component storage and the corresponding Apple texture/vertex formats of the original backend. */
public enum MetalFormat {
	R8_UNORM(1, 10, 47),
	R8_SNORM(1, 12, 48),
	R8_UINT(1, 13, 45),
	R8_SINT(1, 14, 46),
	R16_UNORM(2, 20, 51),
	R16_SNORM(2, 22, 52),
	R16_UINT(2, 23, 49),
	R16_SINT(2, 24, 50),
	R16_FLOAT(2, 25, 53),
	RG8_UNORM(2, 30, 7),
	RG8_SNORM(2, 32, 10),
	RG8_UINT(2, 33, 1),
	RG8_SINT(2, 34, 4),
	R32_UINT(4, 53, 36),
	R32_SINT(4, 54, 32),
	R32_FLOAT(4, 55, 28),
	RG16_UNORM(4, 60, 19),
	RG16_SNORM(4, 62, 22),
	RG16_UINT(4, 63, 13),
	RG16_SINT(4, 64, 16),
	RG16_FLOAT(4, 65, 25),
	RGBA8_UNORM(4, 70, 9),
	RGBA8_SNORM(4, 72, 12),
	RGBA8_UINT(4, 73, 3),
	RGBA8_SINT(4, 74, 6),
	RGB10A2_UNORM(4, 90, 41),
	RGB10A2_UINT(4, 91, 0),
	RG11B10_FLOAT(4, 92, 54),
	RG32_UINT(8, 103, 37),
	RG32_SINT(8, 104, 33),
	RG32_FLOAT(8, 105, 29),
	RGBA16_UNORM(8, 110, 21),
	RGBA16_SNORM(8, 112, 24),
	RGBA16_UINT(8, 113, 15),
	RGBA16_SINT(8, 114, 18),
	RGBA16_FLOAT(8, 115, 27),
	RGBA32_UINT(16, 123, 39),
	RGBA32_SINT(16, 124, 35),
	RGBA32_FLOAT(16, 125, 31),
	D16_UNORM(2, 250, 0),
	D32_FLOAT(4, 252, 0),
	S8_UINT(1, 253, 0),
	D32_FLOAT_S8_UINT(8, 260, 0),
	D24_UNORM_S8_UINT(8, 260, 0),
	RGB8_UNORM(3, 0, 8),
	RGB8_SNORM(3, 0, 11),
	RGB8_UINT(3, 0, 2),
	RGB8_SINT(3, 0, 5),
	RGB16_UNORM(6, 0, 20),
	RGB16_SNORM(6, 0, 23),
	RGB16_UINT(6, 0, 14),
	RGB16_SINT(6, 0, 17),
	RGB16_FLOAT(6, 0, 26),
	RGB32_FLOAT(12, 0, 30),
	RGB32_SINT(12, 0, 34),
	RGB32_UINT(12, 0, 38);

	private final int bytes, pixel, vertex;
	MetalFormat(int bytes, int pixel, int vertex) { this.bytes = bytes; this.pixel = pixel; this.vertex = vertex; }
	public int blockSize() { return bytes; }
	public boolean hasDepthAspect() { return this == D16_UNORM || this == D32_FLOAT || this == D32_FLOAT_S8_UINT || this == D24_UNORM_S8_UINT; }
	public int pixelFormat() {
		if (pixel == 0) throw new IllegalArgumentException("Unsupported Metal texture format " + this);
		return pixel;
	}
	public int vertexFormat() {
		if (vertex == 0) throw new IllegalArgumentException("Unsupported Metal vertex format " + this);
		return vertex;
	}
}
