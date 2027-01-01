package org.restor.droneage.delivery;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;

/**
 * Delivery route stored on a courier craft in NeoForge's persistent entity data. Leg 0 goes to
 * the pickup container, leg 1 goes to the drop-off container.
 */
public final class CourierOrder {
    public static final String ROOT = "DroneAgeCourier";
    public static final int LEG_PICKUP = 0;
    public static final int LEG_DROPOFF = 1;

    private CourierOrder() {}

    private static CompoundTag read(Entity entity) {
        CompoundTag data = entity.getPersistentData();
        return data.contains(ROOT) ? data.getCompound(ROOT) : new CompoundTag();
    }

    private static void write(Entity entity, CompoundTag order) {
        entity.getPersistentData().put(ROOT, order);
    }

    public static void assign(Entity entity, BlockPos pickup, BlockPos dropoff, String dimension) {
        CompoundTag order = new CompoundTag();
        order.putLong("Pickup", pickup.asLong());
        order.putLong("Dropoff", dropoff.asLong());
        order.putString("Dim", dimension == null ? "" : dimension);
        order.putInt("Leg", LEG_PICKUP);
        write(entity, order);
    }

    public static void clear(Entity entity) {
        entity.getPersistentData().remove(ROOT);
    }

    public static boolean hasOrder(Entity entity) {
        CompoundTag order = read(entity);
        return order.contains("Pickup") && order.contains("Dropoff");
    }

    public static BlockPos pickup(Entity entity) {
        return BlockPos.of(read(entity).getLong("Pickup"));
    }

    public static BlockPos dropoff(Entity entity) {
        return BlockPos.of(read(entity).getLong("Dropoff"));
    }

    public static String dimension(Entity entity) {
        return read(entity).getString("Dim");
    }

    public static int leg(Entity entity) {
        return read(entity).getInt("Leg") == LEG_DROPOFF ? LEG_DROPOFF : LEG_PICKUP;
    }

    public static void setLeg(Entity entity, int leg) {
        CompoundTag order = read(entity);
        if (!order.contains("Pickup") || !order.contains("Dropoff")) return;
        order.putInt("Leg", leg == LEG_DROPOFF ? LEG_DROPOFF : LEG_PICKUP);
        write(entity, order);
    }

    public static BlockPos currentTarget(Entity entity) {
        return leg(entity) == LEG_DROPOFF ? dropoff(entity) : pickup(entity);
    }

    public static boolean sameDimension(Entity entity) {
        return dimension(entity).isEmpty()
            || dimension(entity).equals(entity.level().dimension().location().toString());
    }
}
