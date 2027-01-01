package org.restor.droneage.component;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import org.restor.droneage.assembly.ComponentCondition;

import java.util.List;

public class ComponentItem extends Item {
    private final ComponentStats stats;

    public ComponentItem(ComponentStats stats) {
        super(new Item.Properties().stacksTo(stackSizeFor(stats)));
        this.stats = stats;
    }

    /**
     * Parts stack by how much of a crate they take up, in powers of two so a full stack always
     * divides a 64-item block: a 2 g whoop prop goes to 64, a 320 g plane motor to 8.
     */
    private static int stackSizeFor(ComponentStats stats) {
        float grams = stats.weight();
        if (grams <= 15f) return 64;
        if (grams <= 60f) return 32;
        if (grams <= 200f) return 16;
        if (grams <= 800f) return 8;
        return 4;
    }

    public ComponentStats getStats() {
        return stats;
    }

    public ComponentType getComponentType() {
        return stats.type();
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        return org.restor.droneage.block.PartsPiles.placeOn(ctx);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.droneage.part.type", Component.translatable(typeKey())));
        tooltip.add(Component.translatable("tooltip.droneage.component_condition", ComponentCondition.percent(stack)));
        switch (stats.type()) {
            case FRAME -> {
                tooltip.add(Component.translatable("tooltip.droneage.part.size", fmt(stats.frameSize())));
                tooltip.add(Component.translatable("tooltip.droneage.part.weight", fmt(stats.weight())));
                appendFrameTuning(stack, tooltip);
            }
            case MOTOR -> {
                tooltip.add(Component.translatable("tooltip.droneage.part.kv", (int) stats.motorKv()));
                tooltip.add(Component.translatable("tooltip.droneage.part.power", fmt(stats.motorPower())));
                tooltip.add(Component.translatable("tooltip.droneage.part.weight", fmt(stats.weight())));
            }
            case BATTERY -> {
                tooltip.add(Component.translatable("tooltip.droneage.part.cells", stats.batteryCells(), stats.batteryCapacity()));
                tooltip.add(Component.translatable("tooltip.droneage.part.discharge", fmt(stats.batteryMaxDischarge())));
                tooltip.add(Component.translatable("tooltip.droneage.part.weight", fmt(stats.weight())));
            }
            case PROPELLER -> {
                tooltip.add(Component.translatable("tooltip.droneage.part.prop_size",
                    fmt(stats.propDiameter()), fmt(stats.propPitch()), stats.propBlades()));
                tooltip.add(Component.translatable("tooltip.droneage.part.weight", fmt(stats.weight())));
            }
            case VTX -> {
                tooltip.add(Component.translatable("tooltip.droneage.part.vtx_power", stats.vtxPowerMw()));
                tooltip.add(Component.translatable("tooltip.droneage.part.vtx_range", fmt(stats.vtxRangeMultiplier())));
            }
            case CAMERA -> {
                tooltip.add(Component.translatable("tooltip.droneage.part.fov", (int) stats.cameraFov()));
                tooltip.add(Component.translatable("tooltip.droneage.part.tilt", (int) stats.cameraTiltAngle()));
            }
            case FLIGHT_CONTROLLER -> {
                if (stats.fcHasOsd()) tooltip.add(Component.translatable("tooltip.droneage.part.osd"));
                if (stats.fcHasBlackbox()) tooltip.add(Component.translatable("tooltip.droneage.part.blackbox"));
                tooltip.add(Component.translatable("tooltip.droneage.part.weight", fmt(stats.weight())));
            }
            case MODULE, FIRMWARE -> tooltip.add(Component.translatable("tooltip.droneage.part.weight", fmt(stats.weight())));
        }
        tooltip.add(Component.translatable("tooltip.droneage.component_place"));
    }

    private static void appendFrameTuning(ItemStack stack, List<Component> tooltip) {
        var spec = org.restor.droneage.assembly.FrameSpecs.byItem(stack.getItem());
        if (spec == null) return;
        var t = spec.tuning();
        if (spec.isFixedWing()) {
            tooltip.add(Component.translatable("tooltip.droneage.part.wing", fmt(t.wingArea()), fmt(t.liftCoeff())));
            tooltip.add(Component.translatable("tooltip.droneage.part.stall", fmt(t.stallSpeed()), Math.round(t.maxSpeed())));
        }
        tooltip.add(Component.translatable("tooltip.droneage.part.agility", fmt(t.agility()), fmt(t.dragFactor())));
        tooltip.add(Component.translatable("tooltip.droneage.part.toughness", fmt(t.toughness()), fmt(t.liftCapacityKg())));
    }

    private static String fmt(float v) {
        String out = String.format(java.util.Locale.ROOT, "%.2f", v);
        while (out.endsWith("0")) out = out.substring(0, out.length() - 1);
        return out.endsWith(".") ? out.substring(0, out.length() - 1) : out;
    }

    private String typeKey() {
        return switch (stats.type()) {
            case FRAME -> "screen.droneage.assembly.part.frame";
            case MOTOR -> "tooltip.droneage.part.type_motor";
            case BATTERY -> "screen.droneage.assembly.part.battery";
            case PROPELLER -> "tooltip.droneage.part.type_propeller";
            case VTX -> "tooltip.droneage.part.type_vtx";
            case CAMERA -> "screen.droneage.assembly.part.camera";
            case FLIGHT_CONTROLLER -> "tooltip.droneage.part.type_fc";
            case MODULE -> "screen.droneage.assembly.part.module";
            case FIRMWARE -> "tooltip.droneage.part.type_firmware";
        };
    }
}
