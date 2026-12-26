package org.restor.fpv.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.UUID;

/**
 * A chest/barrel/backpack taken out of a drone or rover as a physical object.
 * While carried it rides the player, occupies both hands and slows the player down
 * proportionally to how full its inventory is.
 */
public class CarriedCargoEntity extends Entity {
    private static final EntityDataAccessor<ItemStack> DATA_ITEM =
        SynchedEntityData.defineId(CarriedCargoEntity.class, EntityDataSerializers.ITEM_STACK);
    public static final Identifier SLOW_ID = Identifier.fromNamespaceAndPath("fpv", "carried_cargo_weight");
    private static final double MAX_SLOWDOWN = 0.55;

    private final SimpleContainer inventory = new SimpleContainer(27) {
        @Override public void setChanged() {
            super.setChanged();
            CarriedCargoEntity.this.refreshSlowdown();
        }
    };
    private UUID lastCarrier;
    private AttributeModifier activeModifier;
    private double lastSlowFill = -1.0;
    private CompoundTag blockEntityTag;
    private CompoundTag carriedEntityTag;
    private double snapshotFill = -1.0;

    public CarriedCargoEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = false;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_ITEM, ItemStack.EMPTY);
    }

    public ItemStack getContainerItem() { return entityData.get(DATA_ITEM); }
    public SimpleContainer container() { return inventory; }

    public void setCraftSnapshot(ItemStack displayStack, CompoundTag tag, double fill) {
        entityData.set(DATA_ITEM, displayStack.copy());
        inventory.clearContent();
        carriedEntityTag = tag;
        snapshotFill = Math.max(0.0, Math.min(1.0, fill));
        inventory.setChanged();
    }

    public CompoundTag getCarriedEntityTag() { return carriedEntityTag; }

    public void setBlockSnapshot(ItemStack displayStack, CompoundTag tag, double fill) {
        entityData.set(DATA_ITEM, displayStack.copy());
        inventory.clearContent();
        blockEntityTag = tag;
        snapshotFill = Math.max(0.0, Math.min(1.0, fill));
        inventory.setChanged();
    }

    public CompoundTag getBlockEntityTag() { return blockEntityTag; }

    public void setContainer(ItemStack stack, List<ItemStack> items) {
        entityData.set(DATA_ITEM, stack.copy());
        inventory.clearContent();
        for (int i = 0; i < Math.min(items.size(), inventory.getContainerSize()); i++) {
            inventory.setItem(i, items.get(i).copy());
        }
        inventory.setChanged();
    }

    public double fillFraction() {
        if (snapshotFill >= 0.0) return snapshotFill;
        int filled = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (!inventory.getItem(i).isEmpty()) filled++;
        }
        return filled / (double) Math.max(1, inventory.getContainerSize());
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) return;
        Player carrier = getVehicle() instanceof Player p ? p : null;
        if (carrier != null) {
            lastCarrier = carrier.getUUID();
            setNoGravity(true);
            noPhysics = true;
            refreshSlowdown();
            return;
        }
        if (lastCarrier != null) {
            removeSlowdown();
            lastCarrier = null;
        }
        noPhysics = false;
        setNoGravity(false);
        if (!onGround()) {
            setDeltaMovement(getDeltaMovement().add(0.0, -0.045, 0.0));
            move(MoverType.SELF, getDeltaMovement());
            if (onGround()) setDeltaMovement(Vec3.ZERO);
            else setDeltaMovement(getDeltaMovement().scale(0.96));
        } else if (getDeltaMovement().lengthSqr() > 1.0e-5) {
            setDeltaMovement(Vec3.ZERO);
        }
    }

    private void refreshSlowdown() {
        if (level().isClientSide()) return;
        Player carrier = getVehicle() instanceof Player p ? p : null;
        if (carrier == null) return;
        AttributeInstance attr = carrier.getAttribute(Attributes.MOVEMENT_SPEED);
        if (attr == null) return;
        double fill = fillFraction();
        if (activeModifier != null && Math.abs(fill - lastSlowFill) < 0.0005) return;
        if (activeModifier != null) attr.removeModifier(activeModifier);
        lastSlowFill = fill;
        if (fill > 0.001) {
            activeModifier = new AttributeModifier(SLOW_ID, -MAX_SLOWDOWN * fill,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
            attr.addTransientModifier(activeModifier);
        } else {
            activeModifier = null;
        }
    }

    public void removeSlowdown() {
        if (level().isClientSide()) return;
        UUID id = lastCarrier;
        if (id == null && getVehicle() instanceof Player p) id = p.getUUID();
        if (id == null || activeModifier == null || level().getServer() == null) return;
        ServerPlayer p = level().getServer().getPlayerList().getPlayer(id);
        if (p != null) {
            AttributeInstance attr = p.getAttribute(Attributes.MOVEMENT_SPEED);
            if (attr != null) attr.removeModifier(activeModifier);
        }
        activeModifier = null;
        lastSlowFill = -1.0;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, net.minecraft.world.phys.Vec3 location) {
        if (player.isSpectator()) return InteractionResult.PASS;
        if (level().isClientSide()) return InteractionResult.SUCCESS;
        if (blockEntityTag != null || carriedEntityTag != null) {
            player.sendSystemMessage(Component.translatable("msg.fpv.cargo_place_to_open"));
            return InteractionResult.SUCCESS;
        }
        if (player.isSecondaryUseActive()) {
            openContainer(player);
            return InteractionResult.SUCCESS;
        }
        if (CargoCarry.findCarried(player) != null) {
            player.sendSystemMessage(Component.translatable("msg.fpv.cargo_hands_full"));
            return InteractionResult.SUCCESS;
        }
        if (startRiding(player)) {
            noPhysics = true;
            setNoGravity(true);
            CargoCarry.syncCarried(this, player);
        }
        return InteractionResult.SUCCESS;
    }

    public void openContainer(Player player) {
        if (!(player instanceof ServerPlayer sp)) return;
        ItemStack stack = getContainerItem();
        Component title = stack.isEmpty()
            ? Component.translatable("container.fpv.carried_cargo")
            : Component.translatable("container.fpv.carried_cargo.named", stack.getHoverName());
        sp.openMenu(new SimpleMenuProvider((id, inv, p) ->
            new ChestMenu(MenuType.GENERIC_9x3, id, inv, inventory, 3), title));
    }

    @Override
    public boolean isPickable() { return true; }

    @Override
    public boolean hurtServer(net.minecraft.server.level.ServerLevel level,
                              net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    public void remove(RemovalReason reason) {
        removeSlowdown();
        super.remove(reason);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        entityData.set(DATA_ITEM, input.read("Item", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        inventory.fromItemList(input.listOrEmpty("Items", ItemStack.OPTIONAL_CODEC));
        input.read("BlockEntity", CompoundTag.CODEC).ifPresent(tag -> {
            blockEntityTag = tag;
            snapshotFill = input.getDoubleOr("SnapshotFill", 0.0);
        });
        input.read("CarriedEntity", CompoundTag.CODEC).ifPresent(tag -> {
            carriedEntityTag = tag;
            snapshotFill = input.getDoubleOr("SnapshotFill", 0.0);
        });
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.store("Item", ItemStack.OPTIONAL_CODEC, getContainerItem());
        inventory.storeAsItemList(output.list("Items", ItemStack.OPTIONAL_CODEC));
        if (blockEntityTag != null) {
            output.store("BlockEntity", CompoundTag.CODEC, blockEntityTag);
            output.putDouble("SnapshotFill", snapshotFill);
        }
        if (carriedEntityTag != null) {
            output.store("CarriedEntity", CompoundTag.CODEC, carriedEntityTag);
            output.putDouble("SnapshotFill", snapshotFill);
        }
    }
}
