package org.restor.fpv.entity;

import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import org.restor.fpv.Fpv;

/** While a player carries a cargo container both hands are busy: no attacks or item/block use. */
@Mod.EventBusSubscriber(modid = Fpv.MODID)
public final class CargoCarryEvents {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("fpv-cargo");
    private CargoCarryEvents() {}

    private static boolean busy(PlayerInteractEvent event) {
        return CargoCarry.findCarried(event.getEntity()) != null;
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (busy(event)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (busy(event)) {
            LOG.info("[FPV-CARGO] right-click block while carrying: cancelled pos={} hand={}",
                event.getPos(), event.getHand());
            event.setCanceled(true);
            return;
        }
        var player = event.getEntity();
        if (player == null || player.isSpectator()) return;
        if (!player.isSecondaryUseActive() || !player.getItemInHand(event.getHand()).isEmpty()) return;
        var level = event.getLevel();
        LOG.info("[FPV-CARGO] sneak+RMB block pos={} side={} be={} hasStorage={}",
            event.getPos(), level.isClientSide() ? "client" : "server",
            level.getBlockEntity(event.getPos()) == null ? "null" : level.getBlockEntity(event.getPos()).getClass().getName(),
            CargoCarry.hasStorage(level, event.getPos()));
        if (!CargoCarry.hasStorage(level, event.getPos())) return;
        event.setCanceled(true);
        if (level.isClientSide()) {
            org.restor.fpv.compat.PacketDistributor.sendToServer(
                new org.restor.fpv.network.PickupBlockCargoPacket(event.getPos()));
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (busy(event)) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (CargoCarry.findCarried(event.getEntity()) != null) event.setCanceled(true);
    }
}
