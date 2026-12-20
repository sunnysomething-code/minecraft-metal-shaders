// SPDX-License-Identifier: Apache-2.0
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import java.util.List;
import mcopt.metal.bindings.MetalCalls;
import mcopt.metal.blaze.BlazePrograms;
import mcopt.metal.blaze.BlazeVertices;
import mcopt.metal.blaze.MetalSubmission;
import mcopt.metal.blaze.MetalTargets;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

final class BlazeGpuChecks {
	private static int stage(BlazePrograms programs, int type, String source) {
		// Simulate a reload where the old shader names are deleted before the
		// replacement program links and draws using the same shader bodies.
		int old = programs.createShader(type);
		programs.source(old, List.of("#version 150\n" + source));
		programs.compile(old);
		CoreChecks.check(programs.shaderParameter(old, 0x8B81) == 1, programs.shaderLog(old, 4096));
		programs.deleteShader(old);
		int id = programs.createShader(type);
		programs.source(id, List.of("#version 150\n", source));
		programs.compile(id);
		CoreChecks.check(programs.shaderParameter(id, 0x8B81) == 1, programs.shaderLog(id, 4096));
		return id;
	}

	interface AdditionalDraw {
		void check(BlazeVertices vertices, mcopt.metal.blaze.BlazeProgram program, MetalTargets.Target target);
	}

	static void draw(MetalSubmission frames, MetalTargets targets, long readback) {
		draw(frames, targets, readback, null);
	}

	static void draw(MetalSubmission frames, MetalTargets targets, long readback, AdditionalDraw additional) {
		try (var programs = new BlazePrograms(frames); var vertices = new BlazeVertices(frames);
		     var target = targets.create(true, 8, 8); var stack = MemoryStack.stackPush()) {
			int vs = stage(programs, 0x8B31, """
				uniform mat3 Basis;
				in vec2 Position;
				in vec4 Color;
				out vec4 tint;
				out vec2 uv;
				void main() { gl_Position = vec4(Basis * vec3(Position, -0.5), 1.0); uv = vec2(0.5); tint = Color; }
				""");
			int fs = stage(programs, 0x8B30, """
				uniform sampler2D Image;
				uniform vec4 Multiplier;
				in vec2 uv;
				in vec4 tint;
				out vec4 color;
				void main() { color = texture(Image, uv) * tint * Multiplier; }
				""");
			int id = programs.createProgram();
			programs.attach(id, vs); programs.attach(id, fs);
			programs.deleteShader(vs); programs.deleteShader(fs);
			programs.bindAttribute(id, 3, "Position"); programs.bindAttribute(id, 1, "Color");
			programs.link(id);
			CoreChecks.check(programs.programParameter(id, 0x8B82) == 1, programs.programLog(id, 4096));
			programs.use(id);
			var program = programs.active();
			program.floats(programs.uniform(id, "Basis"), 3, 3, false, FloatBuffer.wrap(new float[]{1,0,0, 0,1,0, 0,0,1}));
			program.floats(programs.uniform(id, "Multiplier"), 4, 1, false, FloatBuffer.wrap(new float[]{1,1,0,1}));
			program.integers(programs.uniform(id, "Image"), 1, IntBuffer.wrap(new int[]{2}));

			int image = targets.newImage();
			targets.activeTexture(2); targets.bindTexture(image);
			targets.currentImage().allocate(0x1908, 1, 1, 0);
			var texel = stack.bytes((byte)255, (byte)127, (byte)255, (byte)255);
			targets.currentImage().upload(0, 0, 0, 1, 1, 0x1908, 0x1401, MemoryUtil.memAddress(texel), targets.unpack);
			targets.currentImage().parameter(10241, 9728);
			targets.bind(0x8D40, target.framebuffer); targets.viewport(0, 0, 8, 8);
			targets.clearColor(0,0,0,0); targets.clearDepth(1); targets.clear(0x4100);
			targets.raster.depthTest = true;

			int vao = vertices.newArray(), vbo = vertices.newBuffer(), ibo = vertices.newBuffer();
			vertices.bindArray(vao); vertices.bindBuffer(34962, vbo);
			ByteBuffer data = ByteBuffer.allocate(4 * 12).order(ByteOrder.nativeOrder());
			for (int i = 0; i < 4; i++) data.putFloat((i == 0 || i == 3) ? -1f : 1f).putFloat(i < 2 ? -1f : 1f).putInt(-1);
			vertices.data(34962, data.capacity(), data.flip());
			vertices.pointer(3, 2, 5126, false, 12, 0); vertices.enable(3, true);
			vertices.pointer(1, 4, 5121, true, 12, 8); vertices.enable(1, true);
			vertices.bindBuffer(34963, ibo); vertices.data(34963, 12, null);
			vertices.map(34963, 35001).asShortBuffer().put(new short[]{0,1,2,2,3,0});
			vertices.unmap(34963);
			if (additional == null) {
				var row = stack.mallocInt(8);
				for (int x : new int[]{0, 5, -1}) {
					targets.clear(0x4100);
					target.attachments.beginMask();
					if (x >= 0) {
						targets.scissor(true);
						targets.scissorBox(x, 0, 3, 8);
						vertices.draw(program, targets, 4, 6, 5123, 0);
						targets.scissor(false);
						// Force a pass break between stamping and testing.
						targets.readPixels(target.attachments, 0, 4, 8, 1, 0x80E1, 0x8367, MemoryUtil.memAddress(row), 32);
						for (int k = 0; k < 8; k++) CoreChecks.check(row.get(k) == 0, "stencil stamp changed colour");
					}
					target.attachments.testMask();
					vertices.draw(program, targets, 4, 6, 5123, 0);
					target.attachments.endMask();
					targets.readPixels(target.attachments, 0, 4, 8, 1, 0x80E1, 0x8367, MemoryUtil.memAddress(row), 32);
					for (int k = 0; k < 8; k++)
						CoreChecks.check(row.get(k) == (x >= 0 && k >= x && k < x + 3 ? 0xffff7f00 : 0), "UI stencil mismatch " + x + "/" + k);
				}
				System.out.println("Passed Metal UI stencil write, reload, test, clear and empty mask.");
			}
			vertices.draw(program, targets, 4, 6, 5123, 0);
			if (additional != null) additional.check(vertices, program, target);
			vertices.deleteArray(vao); vertices.deleteBuffer(vbo); vertices.deleteBuffer(ibo);
			targets.deleteImage(image); programs.deleteProgram(id); programs.use(0);
			MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), target.attachments.color(), 0, 4, 4, 1, 1, readback, 0, 256);
			MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), target.attachments.depth(), 0, 4, 4, 1, 1, readback, 256, 256);
			frames.drain();
			long address = MetalCalls.mc_buffer_contents(readback);
			CoreChecks.check(MemoryUtil.memGetInt(address) == 0xff007fff, "textured Metal indexed draw RGBA");
			CoreChecks.close(MemoryUtil.memGetFloat(address + 256), 0.75f);
			try (var copy = targets.create(true, 8, 8)) {
				targets.bind(0x8CA8, target.framebuffer);
				targets.bind(0x8CA9, copy.framebuffer);
				targets.clear(0x4100);
				targets.scissorBox(2, 1, 3, 2);
				targets.scissor(true);
				targets.blitFramebuffer(0,0,8,8,0,0,8,8,0x4000,0x2601);
				targets.scissor(false);
				var pixels = stack.mallocInt(64);
				targets.readPixels(copy.attachments, 0,0,8,8,0x80E1,0x8367,MemoryUtil.memAddress(pixels),256,true);
				for (int y = 0; y < 8; ++y) for (int x = 0; x < 8; ++x)
					CoreChecks.check(pixels.get(y*8+x) == (x >= 2 && x < 5 && y >= 1 && y < 3 ? 0xffff7f00 : 0),
						"scissored framebuffer blit at " + x + "," + y);
				targets.blitFramebuffer(0,0,8,8,0,0,8,8,0x4000,0x2601);
				CoreChecks.check(targets.readTarget() == target.attachments && targets.drawTarget() == copy.attachments,
					"blit changed framebuffer binding");
				targets.readPixels(copy.attachments, 0,0,8,8,0x80E1,0x8367,MemoryUtil.memAddress(pixels),256,true);
				for (int i = 0; i < 64; ++i) CoreChecks.check(pixels.get(i) == 0xffff7f00, "Catnip colour copy");
				try {
					targets.blitFramebuffer(0,0,8,8,0,0,4,4,0x4000,0x2601);
					throw new AssertionError("Unsupported blit reached GPU");
				} catch (UnsupportedOperationException expected) {
					CoreChecks.check(expected.getMessage().contains("8x8 -> 4x4"), "blit diagnostic");
				}
				targets.bind(0x8D40, target.framebuffer);
			}
			var depth = stack.mallocFloat(1);
			targets.readPixels(target.attachments, 4, 4, 1, 1, 0x1902, 0x1406, MemoryUtil.memAddress(depth), 4);
			CoreChecks.close(depth.get(0), 0.25f);
			var rgb = stack.mallocFloat(7);
			rgb.put(6, 42f);
			targets.readPixels(target.attachments, 4, 3, 1, 2, 0x1907, 0x1406, MemoryUtil.memAddress(rgb), 24, true);
			for (int i = 0; i < 6; i += 3) {
				CoreChecks.close(rgb.get(i), 1f);
				CoreChecks.close(rgb.get(i + 1), 127f / 255f);
				CoreChecks.close(rgb.get(i + 2), 0f);
			}
			CoreChecks.close(rgb.get(6), 42f);
			try {
				targets.readPixels(target.attachments, 4, 3, 1, 2, 0x1907, 0x1406, MemoryUtil.memAddress(rgb), 23, true);
				throw new AssertionError("Accepted undersized RGB output");
			} catch (IllegalArgumentException expected) {
				CoreChecks.check(expected.getMessage().contains("pack storage"), "RGB bounds check");
			}
			targets.bindTexture(target.color);
			var argb = stack.mallocInt(1);
			targets.readPixels(targets.boundColorAttachment(), 4, 4, 1, 1, 0x80E1, 0x8367, MemoryUtil.memAddress(argb), 4);
			CoreChecks.check(argb.get(0) == 0xffff7f00, "packed framebuffer export ARGB");
			target.parameter(10241, 9984);
			target.parameter(33083, 3);
			targets.generateBoundMipmaps();
			long mapped = targets.texture(target.color);
			CoreChecks.check(mapped == target.attachments.color() && target.attachments.colorTexture().getMipLevels() == 4,
				"map framebuffer mip allocation and name publication");
			targets.generateBoundMipmaps();
			CoreChecks.check(mapped == targets.texture(target.color), "map mip chain reused");
			MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), mapped, 0, 4, 4, 1, 1, readback, 0, 256);
			frames.drain();
			CoreChecks.check(MemoryUtil.memGetInt(address) == 0xff007fff, "base level preserved after mip generation");
			int atlas = targets.newImage();
			targets.image(atlas).allocate(0x1908, 8, 8, 0, true);
			target.attachments.attachImage(targets.image(atlas));
			targets.clearColor(1, 0, 0, 1);
			targets.clear(0x4000);
			target.attachments.attachImage(null);
			MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), targets.texture(atlas), 0, 4, 4, 1, 1, readback, 0, 256);
			frames.drain();
			CoreChecks.check(MemoryUtil.memGetInt(address) == 0xff0000ff, "external icon atlas draw");
			targets.deleteImage(atlas);
			targets.raster.depthTest = false;
			targets.activeTexture(0);
			System.out.println("Passed Blaze3D shaderc-to-Metal indexed draw with matrix, varying, sampler, RGBA and reversed-depth readback.");
		}
	}
}
