package org.restor.fpv.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.restor.fpv.entity.DroneBoatEntity;

import java.util.function.Supplier;

/** Places the water drone on a water surface, using the same raycast as vanilla boats. */
public class DroneBoatItem extends Item {
    private final Supplier<? extends EntityType<? extends DroneBoatEntity>> typeSupplier;

    public DroneBoatItem(Properties props, Supplier<? extends EntityType<? extends DroneBoatEntity>> typeSupplier) {
        super(props.stacksTo(1));
        this.typeSupplier = typeSupplier;
    }

    public DroneBoatEntity spawn(net.minecraft.server.level.ServerLevel level, Vec3 pos, float yRot) {
        DroneBoatEntity boat = typeSupplier.get().create(level, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
        if (boat == null) return null;
        boat.setPos(pos);
        boat.setYRot(yRot);
        level.addFreshEntity(boat);
        return boat;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        HitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        if (hit.getType() != HitResult.Type.BLOCK) return InteractionResult.PASS;

        Vec3 pos = hit.getLocation();
        DroneBoatEntity boat = typeSupplier.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (boat == null) return InteractionResult.FAIL;
        boat.setYRot(player.getYRot());
        boat.setInitialPos(pos.x, pos.y, pos.z);
        if (!level.noCollision(boat, boat.getBoundingBox())) return InteractionResult.FAIL;
        if (!level.isClientSide()) {
            level.addFreshEntity(boat);
            level.gameEvent(player, GameEvent.ENTITY_PLACE, pos);
            if (!player.getAbilities().instabuild) stack.consume(1, player);
        }
        return InteractionResult.SUCCESS;
    }
}
