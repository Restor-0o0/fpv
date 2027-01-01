package org.restor.droneage.assembly;

import net.minecraft.world.item.ItemStack;
import org.restor.droneage.component.ComponentCatalog;
import org.restor.droneage.component.ComponentItem;
import org.restor.droneage.component.ComponentStats;
import org.restor.droneage.component.FirmwareType;
import org.restor.droneage.component.ModuleType;

import java.util.ArrayList;
import java.util.List;

/**
 * Compatibility rules for the creative-mode slot dropdowns and for the server-side
 * validation of those choices. Everything here derives from the same frame/mount rules
 * the normal bench uses, so a dropdown can never offer a part that would not fit.
 */
public final class AssemblySlotRules {
    private AssemblySlotRules() {}

    public static boolean isComponentSlot(int slotIndex) {
        return slotIndex >= AssemblyStationMenu.SLOT_FRAME && slotIndex <= AssemblyStationMenu.SLOT_FC;
    }

    /** All component stats that may be placed in a slot for the given build. */
    public static List<ComponentStats> options(DroneAssembly assembly, int slotIndex) {
        if (slotIndex == AssemblyStationMenu.SLOT_FRAME) {
            return ComponentCatalog.FRAMES;
        }
        if (!isComponentSlot(slotIndex) || assembly.frame.isEmpty()) return List.of();
        FrameSpec spec = assembly.frameSpec();
        if (spec == null) return List.of();

        ComponentStats frameStats = statsOf(assembly.frame);
        if (frameStats == null) return List.of();
        float frameSize = frameStats.frameSize();
        boolean wing = spec.isFixedWing();

        if (slotIndex >= AssemblyStationMenu.SLOT_MOTOR_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_PROP_FIRST) {
            int motor = slotIndex - AssemblyStationMenu.SLOT_MOTOR_FIRST;
            if (motor >= spec.motorCount()) return List.of();
            return filter(ComponentCatalog.MOTORS, stats -> {
                if (!ComponentFit.motor(frameSize, wing, stats)) return false;
                ComponentStats prop = statsOf(assembly.props[motor]);
                if (prop != null && !motorPropCompatible(stats, prop, wing)) return false;
                ComponentStats battery = statsOf(assembly.battery);
                if (battery != null && !motorBatteryCompatible(stats, battery)) return false;
                return true;
            });
        }
        if (slotIndex >= AssemblyStationMenu.SLOT_PROP_FIRST
            && slotIndex < AssemblyStationMenu.SLOT_MODULE) {
            int motor = slotIndex - AssemblyStationMenu.SLOT_PROP_FIRST;
            if (motor >= spec.motorCount()) return List.of();
            ComponentStats motorStats = statsOf(assembly.motors[motor]);
            return filter(ComponentCatalog.PROPELLERS, stats -> {
                if (!ComponentFit.propeller(frameSize, wing, stats)) return false;
                return motorStats == null || motorPropCompatible(motorStats, stats, wing);
            });
        }
        return switch (slotIndex) {
            case AssemblyStationMenu.SLOT_BATTERY -> filter(ComponentCatalog.BATTERIES, stats -> {
                if (!ComponentFit.battery(frameSize, wing, stats)) return false;
                for (int i = 0; i < spec.motorCount(); i++) {
                    ComponentStats motor = statsOf(assembly.motors[i]);
                    if (motor != null && !motorBatteryCompatible(motor, stats)) return false;
                }
                return true;
            });
            case AssemblyStationMenu.SLOT_CAMERA ->
                filter(ComponentCatalog.CAMERAS, stats -> ComponentFit.camera(frameSize, stats));
            case AssemblyStationMenu.SLOT_MODULE -> moduleOptions(frameStats, wing);
            case AssemblyStationMenu.SLOT_FIRMWARE -> firmwareOptions(frameStats);
            case AssemblyStationMenu.SLOT_VTX -> ComponentCatalog.VTS;
            case AssemblyStationMenu.SLOT_FC -> ComponentCatalog.FLIGHT_CONTROLLERS;
            default -> List.of();
        };
    }

    /** Modules that physically fit this airframe (used by the UI and the validator). */
    public static List<ComponentStats> moduleOptions(ComponentStats frameStats, boolean wing) {
        if (frameStats == null) return List.of();
        float frameSize = frameStats.frameSize();
        return filter(ComponentCatalog.MODULES, stats -> {
            ModuleType type = ComponentCatalog.MODULE_TYPES.get(stats);
            return type != null && ComponentFit.module(frameSize, wing, type);
        });
    }

    /** Firmware chips that fit inside this airframe's flight-controller bay. */
    public static List<ComponentStats> firmwareOptions(ComponentStats frameStats) {
        if (frameStats == null) return List.of();
        float frameSize = frameStats.frameSize();
        return filter(ComponentCatalog.FIRMWARES, stats -> {
            FirmwareType type = ComponentCatalog.FIRMWARE_TYPES.get(stats);
            return type != null && ComponentFit.firmware(frameSize, type);
        });
    }

    /** True when the stack's component may be installed in the given slot of the build. */
    public static boolean isAllowed(DroneAssembly assembly, int slotIndex, ItemStack stack) {
        if (stack.isEmpty()) return isComponentSlot(slotIndex);
        if (!isComponentSlot(slotIndex)) return false;
        ComponentStats stats = statsOf(stack);
        return stats != null && options(assembly, slotIndex).contains(stats);
    }

    private static List<ComponentStats> filter(List<ComponentStats> source,
                                               java.util.function.Predicate<ComponentStats> test) {
        List<ComponentStats> out = new ArrayList<>();
        for (ComponentStats stats : source) {
            if (test.test(stats)) out.add(stats);
        }
        return out;
    }

    private static ComponentStats statsOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return stack.getItem() instanceof ComponentItem ci ? ci.getStats() : null;
    }

    private static boolean motorPropCompatible(ComponentStats motor, ComponentStats prop, boolean wing) {
        return DroneAssemblyValidator.isMotorPropCompatible(
            new DroneAssemblyValidator.MotorSpec(motor.motorKv(), motor.motorPower(), motor.motorDiameter()),
            new DroneAssemblyValidator.PropSpec(prop.propDiameter()), wing);
    }

    private static boolean motorBatteryCompatible(ComponentStats motor, ComponentStats battery) {
        return DroneAssemblyValidator.isMotorBatteryCompatible(
            new DroneAssemblyValidator.MotorSpec(motor.motorKv(), motor.motorPower(), motor.motorDiameter()),
            new DroneAssemblyValidator.BatterySpec(battery.batteryCells()));
    }
}
