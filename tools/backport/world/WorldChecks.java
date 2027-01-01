// SPDX-License-Identifier: Apache-2.0
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import java.net.JarURLConnection;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Objects;
import mcopt.metal.MetalShaderRegistry;
import mcopt.metal.Native;
import mcopt.metal.shade.Shade;
import mcopt.metal.shade.ShadeFrame;
import mcopt.metal.shade.ShadeLook;
import mcopt.metal.shade.ShadeEntity;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.MemoryStack;
import mcopt.metal.MetalBackend;
import mcopt.metal.blaze.BlazeProgram;
import mcopt.metal.blaze.BlazeShaderLayout;
import mcopt.metal.blaze.BlazeVertexLayout;
import mcopt.metal.blaze.MetalAttachments;
import mcopt.metal.blaze.MetalSubmission;
import mcopt.metal.blaze.MetalTargets;
import mcopt.metal.blaze.SpirvStage;
import mcopt.metal.bindings.MetalCalls;

public final class WorldChecks {
	private static final ShadeLook look = new ShadeLook();
	private static final java.nio.ByteBuffer data = java.nio.ByteBuffer.allocateDirect(ShadeLook.SIZE).order(java.nio.ByteOrder.nativeOrder());
	private static int lit, dynamic, hands;

	public static void main(String[] args) throws Exception {
		CreateVertexChecks.main(args);
		Shade.init();
		var frame = new ShadeFrame();
		look.update(frame, 0, 1f / 60);
		look.pack(data, frame);
		var adapter = Objects.requireNonNull(MetalShaderRegistry.formatAdapter());
		// Provide the real packed look without starting a client, loading a level or simulating the full frame graph.
		MetalShaderRegistry.setFormatAdapter(new MetalShaderRegistry.FormatAdapter() {
			public void bindWorld(long context, long encoder) { Native.bytes(encoder, 17, MemoryUtil.memAddress(data, 0), ShadeLook.SIZE); }
			public float[] worldClear(float r, float g, float b) { return look.ldrToHdr(r, g, b); }
			public String vertex(String name, String msl, boolean custom, int[] formats) {
				String vs = adapter.vertex(name, msl, custom, formats);
				if (vs.contains("out.mcoptPos =")) {
					boolean hand = formats[0] == ShadeEntity.HAND_FORMAT;
					CoreChecks.check(vs.contains("* mcoptView).xyz") != hand, "lighting position space " + name);
					if (!hand) {
						CoreChecks.check(vs.indexOf("mcoptView [[buffer(16)]]") == vs.lastIndexOf("mcoptView [[buffer(16)]]"),
							"shared camera binding " + name);
						if (vs.contains(" Normal [[attribute("))
							CoreChecks.check(vs.contains("float4(in.Normal, 0.0)) * mcoptView"), "lighting normal " + name);
					}
				}
				if (name.endsWith("/weather")) CoreChecks.check(custom && vs.contains("= shadeRainSlant("), "precipitation wind");
				if (vs.contains("mcoptDynLights")) dynamic++;
				return vs;
			}
			public String fragment(String name, String msl, boolean custom, int[] formats) {
				String fs = adapter.fragment(name, msl, custom, formats);
				if (formats[0] == ShadeEntity.HAND_FORMAT) {
					CoreChecks.check(fs.contains("#define MCOPT_HAND") && fs.contains("= shadeEntityShade("), "hand variant");
					hands++;
				} else if (name.endsWith("/weather")) CoreChecks.check(custom && fs.contains("= shadeWeather3("), "weather lighting");
				else if (name.endsWith("/lightning")) CoreChecks.check(custom && fs.contains("float3(30.0, 33.0, 40.0)"), "lightning");
				else if (fs.contains("= shadeEntityShade(")) lit++;
				else CoreChecks.check(fs.contains("= shadeLdrToHdr("), "HDR conversion " + name);
				return fs;
			}
		});
		long ctx = MetalBackend.context();
		long readback = MetalCalls.mcl_shared_tracked_buffer(ctx, 8192);
		CoreChecks.check(readback != 0, "readback allocation");
		try (var frames = new MetalSubmission(ctx, 2); var targets = new MetalTargets(frames);
		     var hdr = new MetalAttachments(frames, 115, false)) {
			hdr.resize(8, 8);
			BlazeGpuChecks.draw(frames, targets, readback, (vertices, program, target) -> {
				try (var stack = MemoryStack.stackPush()) {
					long dst = MemoryUtil.memAddress(stack.calloc(256));
					targets.activeTexture(0); targets.bindTexture(target.color);
					targets.readTexture(0, 0x1908, 0x1401, dst);
					CoreChecks.check(MemoryUtil.memGetInt(dst) == 0xff007fff, "framebuffer screenshot");
					targets.readPixels(target.attachments, 1, 1, 1, 1, 0x1902, 0x1401, dst, 4);
					CoreChecks.check(MemoryUtil.memGetByte(dst) == 64, "reversed depth download");
					targets.readPixels(target.attachments, 1, 1, 1, 1, 0x80E0, 0x1401, dst, 4);
					CoreChecks.check((MemoryUtil.memGetInt(dst) & 0xffffff) == 0xff7f00, "BGR screenshot");
					targets.raster.depthTest = false;
					targets.raster.colorLogic = true;
					targets.raster.logicOp = 0x150b;
					vertices.draw(program, targets, 4, 6, 5123, 0);
					targets.readTexture(0, 0x1908, 0x1401, dst);
					CoreChecks.check(MemoryUtil.memGetInt(dst) == -1, "OR_REVERSE framebuffer fetch");
					targets.raster.colorLogic = false;
					vertices.draw(program, targets, 4, 6, 5123, 0);
					target.attachments.beginWorld(hdr.color(), hdr.colorFormat(), hdr.width(), hdr.height());
					targets.clearColor(0.2f, 0.3f, 0.4f, 1);
					targets.clear(0x4000);
					targets.scissor(true); targets.scissorBox(0, 0, 4, 8);
					vertices.draw(program, targets, 4, 6, 5123, 0);
					targets.scissor(false);
					target.attachments.endWorld();
					MetalCalls.mc_blit_texture_to_buffer(frames.encoder(), hdr.color(), 0, 0, 0, 8, 1, readback, 0, 256);
					frames.drain();
					long address = MetalCalls.mc_buffer_contents(readback);
					checkHdr(address, look.ldrToHdr(1, 127f / 255, 0));
					checkHdr(address + 7 * 8, look.ldrToHdr(.2f, .3f, .4f));
				}
			});
			link(frames, targets, hdr);
			try (var packed = new MetalAttachments(frames, 92, false)) {
				packed.resize(8, 8);
				link(frames, targets, packed);
			}
			frames.drain();
		} finally { MetalCalls.mcl_release(readback); }
		System.out.println("Verified Metal world draws, HDR clear, LDR restoration, GUI logic and readbacks.");
	}

	private static void checkHdr(long pixel, float[] expected) {
		for (int c = 0; c < 3; c++) {
			int half = Short.toUnsignedInt(MemoryUtil.memGetShort(pixel + c * 2L));
			float value = Math.scalb((float)((half & 1023) + (half < 1024 ? 0 : 1024)), Math.max(1, half >> 10) - 25);
			CoreChecks.check(half < 0x7c00 && Math.abs(value - expected[c]) < .003f, "HDR channel " + c + " expected " + expected[c] + " got " + value);
		}
	}

	private static void link(MetalSubmission frames, MetalTargets targets, MetalAttachments hdr) throws Exception {
		lit = dynamic = hands = 0;
		String dir = "assets/minecraft/shaders/core/";
		var connection = (JarURLConnection)WorldChecks.class.getResource("/" + dir + "position.json").openConnection();
		connection.setUseCaches(false);
		var cache = new HashMap<String, SpirvStage>();
		try (var jar = connection.getJarFile(); var target = targets.create(true, 8, 8)) {
			targets.bind(0x8D40, target.framebuffer);
			target.attachments.beginWorld(hdr.color(), hdr.colorFormat(), hdr.width(), hdr.height());
			int image = targets.newImage();
			targets.activeTexture(0); targets.bindTexture(image);
			targets.currentImage().allocate(0x1908, 1, 1, 0);
			for (String name : List.of("rendertype_entity_cutout_no_cull", "particle", "rendertype_lightning", "rendertype_solid", "position_color",
					"rendertype_entity_solid", "rendertype_entity_cutout", "rendertype_entity_translucent",
					"rendertype_entity_translucent_cull", "rendertype_armor_cutout_no_cull", "rendertype_entity_cutout_no_cull_z_offset",
					"rendertype_item_entity_translucent_cull", "rendertype_translucent_moving_block")) {
				var info = JsonParser.parseString(BlazeShaderChecks.read(jar, dir + name + ".json")).getAsJsonObject();
				var vs = BlazeShaderChecks.stage(jar, dir, info.get("vertex").getAsString(), SpirvStage.Type.VERTEX, cache);
				var fs = BlazeShaderChecks.stage(jar, dir, info.get("fragment").getAsString(), SpirvStage.Type.FRAGMENT, cache);
				var attrs = new LinkedHashMap<String, Integer>();
				// ShaderInstance binds the vertex format, even when JSON omits attributes like Position.
				var format = switch (name) {
					case "position_color", "rendertype_lightning" -> DefaultVertexFormat.POSITION_COLOR;
					case "particle" -> DefaultVertexFormat.PARTICLE;
					case "rendertype_solid", "rendertype_translucent_moving_block" -> DefaultVertexFormat.BLOCK;
					default -> DefaultVertexFormat.NEW_ENTITY;
				};
				for (String item : format.getElementAttributeNames()) attrs.put(item, attrs.size());
				var layout = new BlazeShaderLayout(vs, fs, attrs);
				var attributes = new ArrayList<BlazeVertexLayout.Attribute>();
				int offset = 0;
				for (var element : format.getElements()) {
					if (!element.getUsage().name().equals("PADDING")) {
						String key = format.getElementAttributeNames().get(attributes.size());
						int type = BlazeVertexLayout.metalFormat(element.getType().getGlType(), element.getCount(),
							key.equals("Normal") || key.equals("Color"));
						attributes.add(new BlazeVertexLayout.Attribute(attrs.get(key), 0, offset, type));
					}
					offset += element.getByteSize();
				}
				try (var program = new BlazeProgram(frames, layout)) {
					program.name(name);
					var descriptor = new BlazeVertexLayout(List.of(format.getVertexSize()), attributes);
					program.bind(frames.encoder(), targets, descriptor, 3);
					if (name.equals("particle")) {
						targets.precipitation = true;
						program.bind(frames.encoder(), targets, descriptor, 3);
						targets.precipitation = false;
						program.bind(frames.encoder(), targets, descriptor, 3);
					}
					if (name.equals("rendertype_entity_cutout_no_cull")) {
						target.attachments.endWorld();
						target.attachments.beginHand(ShadeEntity.HAND_FORMAT);
						program.bind(frames.encoder(), targets, descriptor, 3);
						target.attachments.endHand();
						target.attachments.beginWorld(hdr.color(), hdr.colorFormat(), hdr.width(), hdr.height());
					}
				}
			}
			targets.deleteImage(image);
			target.attachments.endWorld();
			System.out.println("Metal format " + hdr.colorFormat() + " lit " + lit + ", dynamic " + dynamic + ", hand " + hands);
			CoreChecks.check(lit == 11 && dynamic == 11 && hands == 1, "Shaded/dynamic/hand pipelines " + lit + "/" + dynamic + "/" + hands);
		}
	}
}
