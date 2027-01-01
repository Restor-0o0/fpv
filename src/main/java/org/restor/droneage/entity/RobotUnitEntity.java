package org.restor.droneage.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.restor.droneage.menu.CarryMenu;
import org.restor.droneage.robot.RobotRules;

import java.util.UUID;

/** Shared walking follower/carrier base for the Phase 5 robot dog and humanoid. */
public abstract class RobotUnitEntity extends PathfinderMob {
    public static final int OWNER_SCAN_RADIUS = 32;

    protected final SimpleContainer inventory = new SimpleContainer(RobotRules.CARRY_SLOTS);
    protected UUID ownerId;
    protected boolean following = true;
    protected boolean working;
    protected int aiCooldown;

    protected RobotUnitEntity(EntityType<? extends RobotUnitEntity> type, Level level) {
        super(type, level);
        setPersistenceRequired();
        this.xpReward = 5;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.8));
    }

    public SimpleContainer inventory() {
        return inventory;
    }

    public boolean isFollowingOwner() {
        return following;
    }

    public boolean isWorking() {
        return working;
    }

    public void setOwner(UUID ownerId) {
        this.ownerId = ownerId;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    protected ServerPlayer resolveOwner() {
        if (ownerId == null || level().getServer() == null) return null;
        ServerPlayer p = level().getServer().getPlayerList().getPlayer(ownerId);
        return p != null && !p.isRemoved() && p.level() == level() ? p : null;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) serverTick();
    }

    protected void serverTick() {
        aiCooldown++;
        if (working) {
            if (aiCooldown % 10 == 0) workTick();
            return;
        }
        if (canPickUpItems() && aiCooldown % 20 == 0) pickupItems();
        if (!following) return;
        ServerPlayer owner = resolveOwner();
        if (owner == null) return;
        double d2 = distanceToSqr(owner);
        if (RobotRules.exceedsTeleport(d2)) {
            if (level() instanceof ServerLevel sl) {
                teleportTo(owner.getX() + 1.0, owner.getY(), owner.getZ() + 1.0);
            }
            getNavigation().stop();
            return;
        }
        if (!RobotRules.withinFollowStop(d2)) {
            if (aiCooldown % 10 == 0) getNavigation().moveTo(owner, 1.15);
        } else {
            getNavigation().stop();
        }
    }

    protected boolean canPickUpItems() {
        return false;
    }

    protected void pickupItems() {
        if (!(level() instanceof ServerLevel sl)) return;
        double r = RobotRules.DOG_PICKUP_RADIUS;
        for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class,
            getBoundingBox().inflate(r, 1.0, r), ItemEntity::isAlive)) {
            ItemStack stack = item.getItem();
            if (stack.isEmpty() || !inventory.canAddItem(stack)) continue;
            ItemStack remainder = inventory.addItem(stack.copy());
            if (remainder.isEmpty()) item.discard();
            else item.setItem(remainder);
            inventory.setChanged();
        }
    }

    /** Called every 10 ticks while the unit is in working mode. */
    protected void workTick() {
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!level().isClientSide) {
            if (ownerId == null && player instanceof ServerPlayer sp) ownerId = sp.getUUID();
            if (player.isSecondaryUseActive()) {
                onSneakInteract(player);
            } else if (player instanceof ServerPlayer sp) {
                openCarry(sp);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    protected void onSneakInteract(Player player) {
        following = !following;
        player.displayClientMessage(Component.translatable(
            following ? "msg.droneage.robot.following" : "msg.droneage.robot.staying"), true);
    }

    public void openCarry(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
            (id, inv, p) -> new CarryMenu(id, inv, inventory), getDisplayName()),
            buf -> buf.writeVarInt(inventory.getContainerSize()));
    }

    @Override
    public void die(DamageSource source) {
        if (!level().isClientSide) {
            Containers.dropContents(level(), blockPosition(), inventory);
        }
        super.die(source);
    }

    protected void clearInventoryKeepSlots() {
        inventory.clearContent();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (ownerId != null) tag.putUUID("Owner", ownerId);
        tag.putBoolean("Following", following);
        tag.putBoolean("Working", working);
        tag.put("Carry", inventory.createTag(registryAccess()));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Owner")) ownerId = tag.getUUID("Owner");
        following = !tag.contains("Following") || tag.getBoolean("Following");
        working = tag.getBoolean("Working");
        if (tag.contains("Carry")) {
            inventory.fromTag(tag.getList("Carry", net.minecraft.nbt.Tag.TAG_COMPOUND), registryAccess());
        }
    }

    protected BlockPos ownerPosOrSelf() {
        ServerPlayer owner = resolveOwner();
        return owner != null ? owner.blockPosition() : blockPosition();
    }
}
