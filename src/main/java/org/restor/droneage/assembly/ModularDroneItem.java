package org.restor.droneage.assembly;

import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import org.restor.droneage.entity.ModEntities;
import org.restor.droneage.item.DroneItem;

import java.util.List;

// Item form of a built modular drone; the whole assembly lives in its NBT.
public class ModularDroneItem extends DroneItem {
    public ModularDroneItem() {
        super(ModEntities.MODULAR, true);
    }

    @Override
    public void appendHoverText(ItemStack stack, net.minecraft.world.item.Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data != null && data.contains("Assembly")) {
            DroneAssembly a = DroneAssembly.load(data.copyTag().getCompound("Assembly"));
            FrameSpec spec = a.frameSpec();
            if (!a.frame.isEmpty())   tooltip.add(Component.literal("§7" + a.frame.getHoverName().getString()));
            if (!a.battery.isEmpty()) tooltip.add(Component.literal("§8+ " + a.battery.getHoverName().getString()));
            if (!a.camera.isEmpty())  tooltip.add(Component.literal("§8+ " + a.camera.getHoverName().getString()));
            tooltip.add(Component.translatable("tooltip.droneage.assembly_condition",
                Math.round(a.minimumCondition() / 10f)));
            if (spec != null) {
                tooltip.add(Component.literal(String.format("§8%d motors, %.0f g, %.0f N",
                    spec.motorCount(), a.totalMassKg() * 1000, a.totalThrustN())));
                float[] trim = a.computeTrim();
                if (Math.abs(trim[0]) > 1 || Math.abs(trim[1]) > 1 || Math.abs(trim[2]) > 1) {
                    tooltip.add(Component.translatable("tooltip.droneage.assembly.unbalanced"));
                }
            }
            if (a.moduleType() == org.restor.droneage.component.ModuleType.ROCKET_POD) {
                tooltip.add(Component.translatable("tooltip.droneage.drone_rockets",
                    data.copyTag().getInt("RocketAmmo"), org.restor.droneage.entity.DroneEntity.MAX_ROCKETS));
            }
            if (!a.isComplete()) tooltip.add(Component.translatable("tooltip.droneage.assembly_incomplete"));
        }
    }
}
