package org.restor.droneage.assembly;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.restor.droneage.component.ComponentCatalog;
import org.restor.droneage.component.ComponentItem;
import org.restor.droneage.component.ComponentStats;
import org.restor.droneage.component.ModComponents;
import org.restor.droneage.entity.CarrierPlaneEntity;
import org.restor.droneage.entity.CargoPlaneEntity;
import org.restor.droneage.entity.DeltaPlaneEntity;
import org.restor.droneage.entity.GliderPlaneEntity;
import org.restor.droneage.entity.InterceptorPlaneEntity;
import org.restor.droneage.entity.KamikazeWingEntity;
import org.restor.droneage.entity.LoiterPlaneEntity;
import org.restor.droneage.entity.LongRangePlaneEntity;
import org.restor.droneage.entity.PlaneEntity;
import org.restor.droneage.entity.ScoutPlaneEntity;

import java.util.function.Supplier;

/**
 * Per-aircraft visual profile for fixed-wing entities: which frame layout, motor, propeller,
 * battery and camera a plane carries. Modular planes take the fitted assembly parts; the
 * ready-made plane entities map to the same parts their presets are built from.
 */
public final class PlaneProfiles {
    public record Profile(FrameSpec frame, ComponentStats motor, ComponentStats prop,
                          ComponentStats battery, ComponentStats camera) {
        public ItemStack propStack() {
            return stackOf(prop);
        }
    }

    private PlaneProfiles() {}

    public static Profile of(PlaneEntity entity) {
        if (entity instanceof ModularPlaneEntity modular) {
            DroneAssembly a = modular.getAssembly();
            FrameSpec frame = a.frameSpec();
            if (frame != null) {
                ComponentStats motor = firstStats(a.motors, ComponentCatalog.MOTOR_2814_1100);
                ComponentStats prop = firstStats(a.props, ComponentCatalog.PROP_8X6);
                ComponentStats battery = statsOf(a.battery, ComponentCatalog.BATTERY_6S_1100);
                ComponentStats camera = statsOf(a.camera, ComponentCatalog.CAMERA_STANDARD);
                return new Profile(frame, motor, prop, battery, camera);
            }
        }
        if (entity instanceof InterceptorPlaneEntity) {
            return new Profile(FrameSpecs.PLANE_WING, ComponentCatalog.MOTOR_3548_900,
                ComponentCatalog.PROP_10X5, ComponentCatalog.BATTERY_6S_1100, ComponentCatalog.CAMERA_STANDARD);
        }
        if (entity instanceof LongRangePlaneEntity) {
            return new Profile(FrameSpecs.PLANE_STRIKE, ComponentCatalog.MOTOR_3548_900,
                ComponentCatalog.PROP_10X5, ComponentCatalog.BATTERY_6S_5000, ComponentCatalog.CAMERA_STANDARD);
        }
        if (entity instanceof CarrierPlaneEntity) {
            return new Profile(FrameSpecs.PLANE_CARRIER, ComponentCatalog.MOTOR_4250_650,
                ComponentCatalog.PROP_12X6, ComponentCatalog.BATTERY_6S_5000, ComponentCatalog.CAMERA_WIDE);
        }
        if (entity instanceof CargoPlaneEntity) {
            return new Profile(FrameSpecs.PLANE_CARGO, ComponentCatalog.MOTOR_4250_650,
                ComponentCatalog.PROP_12X6, ComponentCatalog.BATTERY_6S_5000, ComponentCatalog.CAMERA_WIDE);
        }
        if (entity instanceof ScoutPlaneEntity) {
            return new Profile(FrameSpecs.PLANE_SPOTTER, ComponentCatalog.MOTOR_2814_1100,
                ComponentCatalog.PROP_8X6, ComponentCatalog.BATTERY_6S_5000, ComponentCatalog.CAMERA_WIDE);
        }
        if (entity instanceof LoiterPlaneEntity) {
            return new Profile(FrameSpecs.PLANE_LOITER, ComponentCatalog.MOTOR_4250_650,
                ComponentCatalog.PROP_12X6, ComponentCatalog.BATTERY_6S_5000, ComponentCatalog.CAMERA_STANDARD);
        }
        if (entity instanceof KamikazeWingEntity) {
            return new Profile(FrameSpecs.PLANE_KAMIKAZE, ComponentCatalog.MOTOR_3548_900,
                ComponentCatalog.PROP_10X5, ComponentCatalog.BATTERY_6S_1100, ComponentCatalog.CAMERA_STANDARD);
        }
        if (entity instanceof GliderPlaneEntity) {
            return new Profile(FrameSpecs.PLANE_GLIDER, ComponentCatalog.MOTOR_2814_1100,
                ComponentCatalog.PROP_8X6, ComponentCatalog.BATTERY_6S_5000, ComponentCatalog.CAMERA_WIDE);
        }
        if (entity instanceof DeltaPlaneEntity) {
            return new Profile(FrameSpecs.PLANE_DELTA, ComponentCatalog.MOTOR_3548_900,
                ComponentCatalog.PROP_10X5, ComponentCatalog.BATTERY_6S_1100, ComponentCatalog.CAMERA_STANDARD);
        }
        return new Profile(FrameSpecs.PLANE_TRAINER, ComponentCatalog.MOTOR_2814_1100,
            ComponentCatalog.PROP_8X6, ComponentCatalog.BATTERY_6S_1100, ComponentCatalog.CAMERA_STANDARD);
    }

    private static ComponentStats firstStats(ItemStack[] stacks, ComponentStats fallback) {
        for (ItemStack stack : stacks) {
            ComponentStats s = statsOf(stack, null);
            if (s != null) return s;
        }
        return fallback;
    }

    private static ComponentStats statsOf(ItemStack stack, ComponentStats fallback) {
        if (stack != null && !stack.isEmpty() && stack.getItem() instanceof ComponentItem ci) {
            return ci.getStats();
        }
        return fallback;
    }

    private static ItemStack stackOf(ComponentStats stats) {
        if (stats == null) return ItemStack.EMPTY;
        Supplier<? extends Item> supplier = ModComponents.itemFor(stats);
        if (supplier == null) return ItemStack.EMPTY;
        Item item = supplier.get();
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }
}
