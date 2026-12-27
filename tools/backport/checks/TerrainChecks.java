// SPDX-License-Identifier: Apache-2.0
package mcopt.metal.own;

import com.mojang.blaze3d.vertex.*;
import java.util.Random;
import mcopt.metal.blaze.MatrixIO;
import org.joml.Matrix4f;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import net.minecraft.client.renderer.chunk.VisGraph;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.lwjgl.BufferUtils;
import org.lwjgl.system.MemoryUtil;

public final class TerrainChecks {
	private static void check(boolean ok, String label) {
		if (!ok) throw new AssertionError(label);
	}

	private static void emit(BufferBuilder sink, int n) {
		for (int q = 0; q < n; q++) for (int v = 0; v < 4; v++) {
			int x = v == 1 || v == 2 ? 1 : 0, y = v >= 2 ? 1 : 0;
			if ((q & 1) == 0)
				sink.vertex(x, y, q, 1, 0.5f, 0.25f, 1, x, y, 0, 0xa000f0, 0, 0, 1);
			else sink.vertex(x, y, q).color(255, 127, 63, 255).uv(x, y).uv2(0xa000f0).normal(0, 0, 1).endVertex();
		}
	}

	private static void capture(boolean retain) {
		int[] seen = {0};
		var builder = new TerrainQuadBuilder((bytes, offset) -> {
			check(offset == (retain ? seen[0] * 128 : 0), "quad offset");
			for (int v = 0; v < 4; v++, offset += 32) {
				check(bytes.getFloat(offset + 8) == seen[0], "position");
				check(bytes.getInt(offset + 12) == 0xff3f7fff, "colour");
				check(bytes.getInt(offset + 24) == 0xa000f0, "light");
			}
			seen[0]++;
		}, retain);
		for (int run = 0; run < 2; run++) {
			seen[0] = 0;
			builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
			emit(builder, 513);
			var batch = builder.endOrDiscardIfEmpty();
			check(seen[0] == 513 && (batch != null) == retain, "capture count");
			if (batch == null) continue;
			var packed = TerrainVertexLayout.metalVertices(batch);
			var raw = batch.vertexBuffer();
			check(packed.remaining() == 513 * 112, "Metal stride");
			for (int i = 0; i < packed.remaining(); i++)
				check(packed.get(i) == raw.get(i / 28 * 32 + i % 28), "Metal vertex data");
			batch.release();
		}
	}

	private static void sort(int n) {
		var builder = new BufferBuilder(n * 32);
		builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
		emit(builder, n);
		builder.setQuadSorting(VertexSorting.byDistance(0, 0, -1));
		var state = builder.getSortState();
		var order = BufferUtils.createIntBuffer(n);
		for (int pass = 0; pass < 2; pass++) {
			if (pass == 1) {
				builder.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
				builder.restoreSortState(state);
				builder.setQuadSorting(VertexSorting.byDistance(0, 0, n));
			}
			var batch = builder.end();
			check(batch.drawState().indexOnly() == (pass == 1), "resort batch");
			TerrainVertexLayout.writeOrder(batch.indexBuffer(), n, MemoryUtil.memAddress(order));
			for (int i = 0; i < n; i++) check(order.get(i) == (pass == 0 ? n - i - 1 : i), "translucent order");
			batch.release();
		}
	}

	private static void visibility() {
		var random = new Random(1);
		for (int run = 0; run < 100; run++) {
			var vanilla = new VisGraph();
			var fast = OwnVisGraph.get();
			for (int i = 0; i < 4096; i++) {
				int x = i & 15, y = i >> 8, z = i >> 4 & 15;
				if (run == 0 ? x != 7 : random.nextInt(99) >= run) continue;
				fast.setOpaque(x, y, z);
				vanilla.setOpaque(new BlockPos(x - 32, y + 64, z));
			}
			var a = fast.resolve();
			var b = vanilla.resolve();
			for (var from : Direction.values()) for (var to : Direction.values())
				check(a.visibilityBetween(from, to) == b.visibilityBetween(from, to), "visibility " + run);
		}
	}

	private static void shutdown() throws Exception {
		var life = new TerrainDispatcher.Lifetime();
		check(life.enter(), "active");
		var closing = new CountDownLatch(1);
		var closed = new CountDownLatch(1);
		var thread = new Thread(() -> {
			closing.countDown();
			life.close(closed::countDown);
		});
		thread.start();
		try {
			check(closing.await(2, TimeUnit.SECONDS) && !closed.await(30, TimeUnit.MILLISECONDS), "active writer");
		} finally { life.leave(); }
		check(closed.await(2, TimeUnit.SECONDS) && !life.enter(), "late worker");
		life.close(() -> { throw new AssertionError("double disposal"); });
	}

	private static void matrixLayout() {
		var matrix = new Matrix4f().perspective(1.2f, 1.7f, .05f, 1000f).rotateXYZ(.1f, .7f, -.3f).translate(2, 3, 4);
		var bytes = BufferUtils.createByteBuffer(80);
		bytes.putLong(0, -1L).putLong(72, -1L);
		long base = MemoryUtil.memAddress(bytes) + 8;
		MatrixIO.write(matrix, base);
		float[] expected = matrix.get(new float[16]);
		for (int i = 0; i < expected.length; i++)
			check(bytes.getFloat(8 + 4 * i) == expected[i], "Metal float4x4 column order");
		check(MatrixIO.read(new Matrix4f(), base).equals(matrix), "projection round trip");
		check(bytes.getLong(0) == -1L && bytes.getLong(72) == -1L, "matrix write bounds");
	}

	// Optional native-order fixtures for position-readback.m. Use the real arena,
	// including slot replacements, plus independent expectations indexed by code.
	private static void snapshot(java.nio.ByteBuffer arena, int[] codes, int round) throws Exception {
		String out = System.getProperty("mcopt.test.positionSnapshots");
		if (out == null) return;
		var expected = java.nio.ByteBuffer.allocate(65536 * 4).order(java.nio.ByteOrder.nativeOrder());
		for (int i = 0; i < OwnPosTable.BASE; i++) expected.putFloat(i / 2048f - 1f);
		for (int i = 0; i < 7 * 256; i++) expected.putFloat(-8f + i / 256f);
		for (int i = 0; i < 7 * 256; i++) expected.putFloat(17f + i / 256f);
		for (int i = 0; i < codes.length; i++)
			expected.putFloat(4 * codes[i], (i % 2 == 0 ? 0 : round) + (i * 2 + 1) / 65536f);
		var mode = round == 0 ? java.nio.file.StandardOpenOption.CREATE_NEW : java.nio.file.StandardOpenOption.APPEND;
		try (var channel = java.nio.channels.FileChannel.open(java.nio.file.Path.of(out), mode,
				java.nio.file.StandardOpenOption.WRITE)) {
			var input = arena.duplicate().clear();
			while (input.hasRemaining()) channel.write(input);
			expected.clear();
			while (expected.hasRemaining()) channel.write(expected);
		}
	}

	private static void positions() throws Exception {
		System.setProperty("mcopt.own.compact", "true");
		System.setProperty("mcopt.own.mesh.exactPos", "true");
		check(OwnPosTable.ON && OwnPosTable.BASE == 36864, "shader code boundary");
		for (int i = 0; i < OwnPosTable.BASE; i++) {
			float p = i / 2048f - 1f;
			check(OwnPosTable.encode(p) == i && OwnPosTable.decode(i) == p, "direct grid");
		}
		var arena = MemoryUtil.memCalloc(OwnPosTable.UNITS * 64);
		try {
			long ptr = MemoryUtil.memAddress(arena);
			int prefix = OwnPosTable.sync(ptr, 0);
			int[] codes = new int[OwnPosTable.CAPACITY];
			var meshes = new OwnPosTable.Build[codes.length];
			java.util.stream.IntStream.range(0, codes.length).parallel().forEach(i -> {
				try (var build = OwnPosTable.beginBuild()) {
					float p = (i * 2 + 1) / 65536f;
					int code = OwnPosTable.encode(p);
					check(code < 65536 && code >= OwnPosTable.BASE && OwnPosTable.decode(code) == p, "exact float");
					check(code - OwnPosTable.BASE < OwnPosTable.size(), "published prefix");
					codes[i] = code;
					meshes[i] = OwnPosTable.retainMesh();
				}
			});
			check(OwnPosTable.sync(ptr, prefix) == OwnPosTable.SIZE, "full arena");
			try (var build = OwnPosTable.beginBuild()) {
				for (int i = 0; i < 65536; i++) {
					float p = i < 36864 ? i / 2048f - 1f : arena.getFloat((i - 36864) * 4);
					check(OwnPosTable.encode(p) == i && OwnPosTable.decode(i) == p, "arena decode " + i);
				}
			}
			for (float p : new float[]{-7.91f, -1.2f, -0.00016f, 8.0037f, 16.99999f, 21.91f}) {
				float fallback = OwnPosTable.decode(OwnPosTable.encode(p));
				check(Math.abs(fallback - p) <= (p < -1 || p >= 17 ? 1f / 256 : 1f / 4096), "bounded rounding");
			}
			MemoryUtil.memSet(ptr, 0, arena.capacity());
			OwnPosTable.sync(ptr, 0);
			snapshot(arena, codes, 0);
			for (int i = 0; i < codes.length; i++)
				check(arena.getFloat(4 * (codes[i] - OwnPosTable.BASE)) == (i * 2 + 1) / 65536f, "renewed arena");
			// Keep half resident. Four complete sweeps of the other half must
			// never overwrite an in-flight value or leave an old GPU prefix.
			for (int round = 1; round <= 4; round++) {
				int pass = round;
				for (int i = 1; i < meshes.length; i += 2) meshes[i].release();
				java.util.stream.IntStream.range(0, codes.length / 2).parallel().forEach(k -> {
					int i = 2 * k + 1;
					try (var build = OwnPosTable.beginBuild()) {
						meshes[i] = OwnPosTable.retainMesh();
						float p = pass + (i * 2 + 1) / 65536f;
						codes[i] = OwnPosTable.encode(p);
						check(OwnPosTable.decode(codes[i]) == p, "lost precision after retirement");
						check(OwnPosTable.encode(p) == codes[i], "duplicate coordinate");
					}
				});
				OwnPosTable.sync(ptr, OwnPosTable.SIZE);
				snapshot(arena, codes, round);
				for (int i = 0; i < codes.length; i++) {
					float expected = (i % 2 == 0 ? 0 : pass) + (i * 2 + 1) / 65536f;
					check(OwnPosTable.decode(codes[i]) == expected, "live CPU code changed");
					check(arena.getFloat(4 * (codes[i] - OwnPosTable.BASE)) == expected, "stale arena patch");
				}
			}
			// Only slot zero can eventually become free. Both the worker and
			// a second mesh still need it after the original mesh goes away.
			float shared = 1f / 65536f;
			var next = 9f + shared;
			try (var worker = OwnPosTable.beginBuild()) {
				check(OwnPosTable.encode(shared) == codes[0], "worker reused coordinate");
				OwnPosTable.Build second;
				try (var nested = OwnPosTable.beginBuild()) {
					check(OwnPosTable.encode(shared) == codes[0], "nested coordinate");
					second = OwnPosTable.retainMesh();
				}
				meshes[0].release();
				second.release();
				check(OwnPosTable.decode(OwnPosTable.encode(next)) != next, "worker still owns slot");
				check(OwnPosTable.decode(codes[0]) == shared, "retired while compiling");
			}
			try (var cancelled = OwnPosTable.beginBuild()) {
				check(OwnPosTable.encode(next) == codes[0], "reclaimed last slot");
				OwnPosTable.retainMesh().release();
				check(OwnPosTable.encode(next) == codes[0], "early cancellation");
			}
			try (var subsequent = OwnPosTable.beginBuild()) {
				check(OwnPosTable.encode(shared) == codes[0], "cancelled slot reusable");
			}
			for (int i = 1; i < meshes.length; i++) meshes[i].release();
			System.out.println("Verified all 65536 codes, concurrent insertion, saturation, retirement and 50176 exact replacements");
		} finally { MemoryUtil.memFree(arena); }
	}

	public static void main(String[] args) throws Exception {
		positions();
		for (int sky = 0; sky <= 15; sky++) for (int block = 0; block <= 15; block++) {
			int packed = LightTexture.pack(block, sky);
			check(TerrainVertexLayout.blockUv(packed) == block * 16, "UV2 block light");
			check(TerrainVertexLayout.skyUv(packed) == sky * 16, "UV2 sky light");
			for (int emission = 0; emission <= 15; emission++)
				check(TerrainVertexLayout.withEmission(packed, emission) == LightTexture.pack(Math.max(emission, block), sky),
					"emission preserves brighter light and sky");
		}
		matrixLayout();
		capture(false);
		capture(true);
		sort(27);
		sort(16385);
		visibility();
		shutdown();
		System.out.println("Verified matrix layout, terrain capture, Metal stride, 16/32-bit sorts and resorts, visibility and dispatcher shutdown");
	}
}
