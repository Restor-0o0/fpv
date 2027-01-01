package org.restor.droneage.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.restor.droneage.entity.RoverEntity;

import java.util.List;

/**
 * Laser target designator (Phase 7): right-click a target block to mark it and call in a
 * mortar mission from every player-owned mortar rover/UGV within 48 blocks.
 */
public class LaserDesignatorItem extends Item {
    private static final String TARGET = "Target";
    private static final String TARGET_DIM = "TargetDim";

    public LaserDesignatorItem() {
        super(new Item.Properties().stacksTo(1));
    }

    private static CompoundTag data(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide || !(ctx.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            CustomData.update(DataComponents.CUSTOM_DATA, ctx.getItemInHand(), t -> {
                t.remove(TARGET);
                t.remove(TARGET_DIM);
            });
            player.displayClientMessage(Component.translatable("msg.droneage.laser.cleared"), true);
            return InteractionResult.CONSUME;
        }
        BlockPos pos = ctx.getClickedPos();
        Vec3 target = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        String dim = ctx.getLevel().dimension().location().toString();
        CustomData.update(DataComponents.CUSTOM_DATA, ctx.getItemInHand(), t -> {
            t.putLong(TARGET, pos.asLong());
            t.putString(TARGET_DIM, dim);
        });
        if (!(ctx.getLevel() instanceof ServerLevel sl)) return InteractionResult.CONSUME;
        int fired = 0;
        for (RoverEntity rover : sl.getEntitiesOfClass(RoverEntity.class,
            new net.minecraft.world.phys.AABB(pos).inflate(48.0, 24.0, 48.0), RoverEntity::isAlive)) {
            if (!rover.hasMortarModule()) continue;
            if (rover.fireMortarAtTarget(target, player)) fired++;
        }
        if (fired > 0) {
            player.displayClientMessage(Component.translatable("msg.droneage.laser.fired", fired), false);
        } else {
            player.displayClientMessage(Component.translatable("msg.droneage.laser.no_mortar"), true);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = data(stack);
        Component target = tag.contains(TARGET)
            ? Component.literal(BlockPos.of(tag.getLong(TARGET)).getX() + " "
                + BlockPos.of(tag.getLong(TARGET)).getY() + " " + BlockPos.of(tag.getLong(TARGET)).getZ())
            : Component.translatable("tooltip.droneage.laser.not_set");
        tooltip.add(Component.translatable("tooltip.droneage.laser.target", target).withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.droneage.laser.hint").withStyle(ChatFormatting.DARK_GRAY));
    }
}
