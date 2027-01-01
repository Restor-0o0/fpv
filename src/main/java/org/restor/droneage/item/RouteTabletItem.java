package org.restor.droneage.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.restor.droneage.assembly.ModularDroneEntity;
import org.restor.droneage.component.FirmwareType;
import org.restor.droneage.delivery.CourierOrder;
import org.restor.droneage.entity.DroneEntity;
import org.restor.droneage.entity.DroneMode;
import org.restor.droneage.entity.RoverEntity;

import java.util.List;

/**
 * Courier route tablet (Phase 2): right-click two container blocks to record pickup and
 * drop-off points, then right-click a courier drone or rover with courier firmware to assign
 * the route. Shift-right-click air to clear the stored points.
 */
public class RouteTabletItem extends Item {
    private static final String A = "PointA";
    private static final String B = "PointB";
    private static final String DIM = "Dim";

    public RouteTabletItem() {
        super(new Item.Properties().stacksTo(1));
    }

    private static CompoundTag data(ItemStack stack) {
        CustomData d = stack.get(DataComponents.CUSTOM_DATA);
        return d == null ? new CompoundTag() : d.copyTag();
    }

    private static void save(ItemStack stack, CompoundTag tag) {
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (ctx.getLevel().isClientSide || !(ctx.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = ctx.getClickedPos();
        if (player.isSecondaryUseActive()) {
            save(ctx.getItemInHand(), new CompoundTag());
            player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.cleared"), true);
            return InteractionResult.CONSUME;
        }
        if (!(ctx.getLevel().getBlockEntity(pos) instanceof net.minecraft.world.Container)) {
            player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.need_container"), true);
            return InteractionResult.CONSUME;
        }
        CompoundTag tag = data(ctx.getItemInHand());
        String dim = ctx.getLevel().dimension().location().toString();
        if (!tag.contains(A) || (tag.contains(B) && tag.getString(DIM).equals(dim))) {
            // Start a fresh route: set A and clear B.
            tag = new CompoundTag();
            tag.putLong(A, pos.asLong());
            tag.putString(DIM, dim);
            save(ctx.getItemInHand(), tag);
            player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.pickup_set",
                pos.getX(), pos.getY(), pos.getZ()), false);
        } else if (!tag.getString(DIM).equals(dim)) {
            player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.wrong_dimension"), true);
            return InteractionResult.CONSUME;
        } else {
            tag.putLong(B, pos.asLong());
            save(ctx.getItemInHand(), tag);
            player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.dropoff_set",
                pos.getX(), pos.getY(), pos.getZ()), false);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CompoundTag tag = data(stack);
        tooltip.add(pointLine("tooltip.droneage.route_tablet.pickup", tag, A));
        tooltip.add(pointLine("tooltip.droneage.route_tablet.dropoff", tag, B));
        tooltip.add(Component.translatable("tooltip.droneage.route_tablet.hint").withStyle(ChatFormatting.DARK_GRAY));
    }

    private static Component pointLine(String key, CompoundTag tag, String field) {
        if (!tag.contains(field)) {
            return Component.translatable(key, Component.translatable("tooltip.droneage.route_tablet.not_set"))
                .withStyle(ChatFormatting.GRAY);
        }
        BlockPos pos = BlockPos.of(tag.getLong(field));
        return Component.translatable(key, pos.getX() + " " + pos.getY() + " " + pos.getZ())
            .withStyle(ChatFormatting.GRAY);
    }

    /** Server-side assignment from an entity interaction. */
    public boolean assignToCraft(ServerPlayer player, Entity craft, ItemStack tablet) {
        CompoundTag tag = data(tablet);
        if (!tag.contains(A) || !tag.contains(B)) {
            player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.incomplete"), true);
            return false;
        }
        String dim = tag.getString(DIM);
        if (!dim.equals(craft.level().dimension().location().toString())) {
            player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.wrong_dimension"), true);
            return false;
        }
        BlockPos pickup = BlockPos.of(tag.getLong(A));
        BlockPos dropoff = BlockPos.of(tag.getLong(B));
        if (craft instanceof DroneEntity drone) {
            if (!(craft instanceof ModularDroneEntity modular)
                || modular.firmware() != FirmwareType.COURIER) {
                player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.need_courier_firmware"), true);
                return false;
            }
            if (modular.getAssembly().moduleType() != org.restor.droneage.component.ModuleType.STORAGE) {
                player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.need_cargo"), true);
                return false;
            }
            CourierOrder.assign(craft, pickup, dropoff, dim);
            drone.setAutoMode(DroneMode.DELIVER, player);
            player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.assigned"), false);
            return true;
        }
        if (craft instanceof RoverEntity rover) {
            if (rover.firmware() != FirmwareType.COURIER) {
                player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.need_courier_firmware"), true);
                return false;
            }
            if (!rover.hasCargoModule()) {
                player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.need_cargo"), true);
                return false;
            }
            CourierOrder.assign(craft, pickup, dropoff, dim);
            rover.setAutoMode(DroneMode.DELIVER, player);
            player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.assigned"), false);
            return true;
        }
        player.displayClientMessage(Component.translatable("msg.droneage.route_tablet.unsupported"), true);
        return false;
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, net.minecraft.world.entity.LivingEntity target,
                                                  InteractionHand hand) {
        return InteractionResult.PASS;
    }
}
