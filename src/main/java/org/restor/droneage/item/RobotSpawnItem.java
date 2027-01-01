package org.restor.droneage.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/** Deployable robot item: places a robot dog or humanoid at the clicked block. */
public class RobotSpawnItem<T extends Mob> extends Item {
    private final Supplier<? extends EntityType<T>> typeSupplier;

    public RobotSpawnItem(Item.Properties props, Supplier<? extends EntityType<T>> typeSupplier) {
        super(props.stacksTo(1));
        this.typeSupplier = typeSupplier;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        var player = context.getPlayer();
        var pos = context.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Vec3 spawnPos = new Vec3(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
        if (!state.getCollisionShape(level, pos).isEmpty()) spawnPos = spawnPos.add(0, 0.5, 0);
        T entity = typeSupplier.get().create((ServerLevel) level);
        if (entity == null) return InteractionResult.PASS;
        if (player instanceof net.minecraft.server.level.ServerPlayer sp
            && entity instanceof org.restor.droneage.entity.RobotUnitEntity robot) {
            int existing = 0;
            for (net.minecraft.world.entity.Entity e : ((ServerLevel) level).getAllEntities()) {
                if (e instanceof org.restor.droneage.entity.RobotUnitEntity r
                    && sp.getUUID().equals(r.getOwnerId())) existing++;
            }
            int limit = org.restor.droneage.CommonConfig.MAX_ROBOTS_PER_PLAYER.get();
            if (!org.restor.droneage.automation.FleetLimits.canDeployRobot(existing, limit)) {
                sp.displayClientMessage(net.minecraft.network.chat.Component.translatable(
                    "msg.droneage.robot.limit", limit), true);
                return InteractionResult.FAIL;
            }
            robot.setOwner(player.getUUID());
        }
        entity.setPos(spawnPos);
        entity.setYRot(player != null ? player.getYRot() : 0f);
        level.addFreshEntity(entity);
        ItemStack stack = context.getItemInHand();
        if (player != null && !player.getAbilities().instabuild) stack.shrink(1);
        return InteractionResult.SUCCESS;
    }
}
