package mcopt.metal.cpu;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;

/** Carry the renderer's culling bounds into the secondary terrain visibility test for this entity only. */
public final class EntityBox {
	public static final boolean AB = "ab".equals(System.getProperty("mcopt.cpu.entityBox"));
	public static final boolean ON = Boolean.getBoolean("mcopt.cpu.entityBox") || AB;
	public static boolean active = true;
	private static Entity entity;
	private static AABB box;

	private EntityBox() {}

	public static void clear() { entity = null; box = null; }
	public static void begin(Entity e) { entity = e; box = null; }
	public static void put(Entity e, AABB value) { if (entity == e) box = value; }
	public static AABB bounds(Entity e) {
		return e == entity && box != null ? box : e.getBoundingBoxForCulling();
	}
}
