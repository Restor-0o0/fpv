package org.restor.fpv.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.restor.fpv.entity.ModEntities;
import org.restor.fpv.entity.RoverEntity;

import java.util.function.Supplier;

public class RoverItem extends Item {
    private final Supplier<? extends EntityType<? extends RoverEntity>> typeSupplier;

    public RoverItem(Item.Properties props, Supplier<? extends EntityType<? extends RoverEntity>> typeSupplier) {
        super(props.stacksTo(1));
        this.typeSupplier = typeSupplier;
    }

    public RoverEntity spawn(ServerLevel level, Vec3 pos, float yRot) {
        RoverEntity rover = typeSupplier.get().create(level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (rover == null) return null;
        rover.setPos(pos);
        rover.setYRot(yRot);
        level.addFreshEntity(rover);
        return rover;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide()) return InteractionResult.SUCCESS;
        var player = context.getPlayer();
        var pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Vec3 spawnPos = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        if (!state.getCollisionShape(level, pos).isEmpty()) spawnPos = spawnPos.add(0, 0.5, 0);
        RoverEntity rover = typeSupplier.get().create((ServerLevel) level, EntitySpawnReason.SPAWN_ITEM_USE);
        if (rover == null) return InteractionResult.PASS;
        rover.setPos(spawnPos);
        rover.setYRot(player != null ? player.getYRot() : 0f);
        level.addFreshEntity(rover);
        ItemStack stack = context.getItemInHand();
        if (player != null && !player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.SUCCESS;
    }
}
