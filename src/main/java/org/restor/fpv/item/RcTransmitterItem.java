package org.restor.fpv.item;

import java.util.function.Consumer;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.restor.fpv.entity.DroneEntity;
import org.restor.fpv.entity.PlaneEntity;


public class RcTransmitterItem extends Item {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("fpv-remote");
    private final boolean longRange;

    public RcTransmitterItem(Item.Properties props, boolean longRange) {
        super(props.stacksTo(16));
        this.longRange = longRange;
    }

    public boolean longRange() { return longRange; }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer sp)) {
            return InteractionResult.SUCCESS;
        }

        if (sp.isShiftKeyDown()) {
            Entity aimed = RcLink.aircraftInSight(sp, RcLink.range(stack));
            if (aimed == null) say(sp, "msg.fpv.tx_bind_no_target");
            else if (!RcLink.isBindable(aimed)) RcLink.sayNotReady(sp, aimed);
            else RcLink.toggleBinding(sp, stack, aimed);
            return InteractionResult.SUCCESS;
        }

        Entity target = RcLink.resolve(sp.level(), stack);
        if (target == null || target.isRemoved()) {
            say(sp, "msg.fpv.tx_unbound");
            return InteractionResult.SUCCESS;
        }
        if (target.distanceTo(sp) > RcLink.range(stack)) {
            say(sp, "msg.fpv.tx_out_of_range");
            return InteractionResult.SUCCESS;
        }

        boolean fpv = RcLink.hasGoggles(sp);
        LOG.info("[FPV-REMOTE] transmitter use target={} fpv={} bound={}", target.getType(), fpv, RcLink.boundName(stack));
        if (target instanceof DroneEntity drone) {
            if (drone.hasAnyPilot()) {
                say(sp, "msg.fpv.tx_busy");
                LOG.info("[FPV-REMOTE] drone busy: {}", drone.getAutoMode());
            } else {
                drone.beginRemoteControl(sp, fpv);
                say(sp, fpv ? "msg.fpv.tx_link_fpv" : "msg.fpv.tx_link_los");
                LOG.info("[FPV-REMOTE] drone begin remote fpv={} following={}", fpv, drone.isFollowing());
            }
        } else if (target instanceof PlaneEntity plane) {
            if (plane.hasAnyPilot()) {
                say(sp, "msg.fpv.tx_busy");
            } else if (plane.mountPilot(sp)) {
                say(sp, "msg.fpv.tx_link_fpv");
            } else {
                say(sp, "msg.fpv.need_goggles");
            }
        } else if (target instanceof org.restor.fpv.entity.RoverEntity rover) {
            if (rover.isRemotePilot(sp)) {
                rover.endRemoteControl();
                say(sp, "msg.fpv.tx_link_closed");
                LOG.info("[FPV-REMOTE] rover end remote by pilot");
            } else if (rover.hasRemotePilot()) {
                say(sp, "msg.fpv.tx_busy");
                LOG.info("[FPV-REMOTE] rover busy");
            } else {
                rover.beginRemoteControl(sp);
                say(sp, "msg.fpv.tx_link_los");
                LOG.info("[FPV-REMOTE] rover begin remote");
            }
        } else if (target instanceof org.restor.fpv.entity.DroneBoatEntity boat) {
            if (boat.isRemotePilot(sp)) {
                boat.endRemoteControl();
                say(sp, "msg.fpv.tx_link_closed");
                LOG.info("[FPV-REMOTE] boat end remote by pilot");
            } else if (boat.hasRemotePilot()) {
                say(sp, "msg.fpv.tx_busy");
                LOG.info("[FPV-REMOTE] boat busy");
            } else {
                boat.beginRemoteControl(sp);
                say(sp, "msg.fpv.tx_link_los");
                LOG.info("[FPV-REMOTE] boat begin remote");
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public net.minecraft.world.InteractionResult useOn(net.minecraft.world.item.context.UseOnContext ctx) {
        return org.restor.fpv.block.PartsPiles.placeOn(ctx);
    }

    @Override
    public Component getName(ItemStack stack) {
        String bound = RcLink.boundName(stack);
        return bound.isEmpty() ? super.getName(stack)
            : Component.translatable("item.fpv.tx_bound_name",
                super.getName(stack), Component.translatable(bound));
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, TooltipDisplay display,
                                Consumer<Component> tooltip, TooltipFlag flag) {
        String name = RcLink.boundName(stack);
        tooltip.accept(name.isEmpty()
            ? Component.translatable("tooltip.fpv.tx.unbound").withStyle(ChatFormatting.DARK_GRAY)
            : Component.translatable("tooltip.fpv.tx.bound", Component.translatable(name))
                .withStyle(ChatFormatting.AQUA));
        tooltip.accept(Component.translatable("tooltip.fpv.tx.range",
            (int) (double) (longRange ? org.restor.fpv.CommonConfig.TX_LR_RANGE.get()
                                      : org.restor.fpv.CommonConfig.TX_RANGE.get()))
            .withStyle(ChatFormatting.GRAY));
        tooltip.accept(Component.translatable("tooltip.fpv.tx.usage").withStyle(ChatFormatting.DARK_GRAY));
        tooltip.accept(Component.translatable("tooltip.fpv.tx.camera").withStyle(ChatFormatting.GOLD));
    }

    private static void say(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable(key, args), true);
    }
}
