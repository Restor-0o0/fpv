package org.restor.fpv.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.EntityType;
import org.restor.fpv.entity.PlaneEntity;

import java.util.function.Supplier;

public class PlaneItem extends Item {
    private final Supplier<? extends EntityType<? extends PlaneEntity>> type;

    public PlaneItem(Item.Properties props, Supplier<? extends EntityType<? extends PlaneEntity>> type) {
        super(props.stacksTo(16));
        this.type = type;
    }

    public PlaneEntity spawn(net.minecraft.server.level.ServerLevel level, Vec3 pos, float yRot) {
        PlaneEntity plane = type.get().create(level, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
        if (plane == null) return null;
        plane.setPos(pos);
        plane.setYRot(yRot);
        level.addFreshEntity(plane);
        return plane;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        var player = context.getPlayer();
        var pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);

        Vec3 spawnPos = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        if (!state.getCollisionShape(level, pos).isEmpty()) {
            spawnPos = spawnPos.add(0, 0.5, 0);
        }

        PlaneEntity plane = type.get().create(level, net.minecraft.world.entity.EntitySpawnReason.SPAWN_ITEM_USE);
        if (plane != null) {
            plane.setPos(spawnPos);
            plane.setYRot(player != null ? player.getYRot() : 0);
            level.addFreshEntity(plane);
            if (player != null && !player.getAbilities().instabuild) {
                context.getItemInHand().shrink(1);
            }
        }

        return InteractionResult.SUCCESS;
    }
}
