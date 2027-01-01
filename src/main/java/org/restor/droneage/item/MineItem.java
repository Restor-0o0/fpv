package org.restor.droneage.item;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.restor.droneage.entity.MineEntity;
import org.restor.droneage.entity.ModEntities;

public class MineItem extends Item {
    private final boolean antiTank;

    public MineItem(boolean antiTank) {
        super(new Item.Properties());
        this.antiTank = antiTank;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (level.isClientSide) return InteractionResult.SUCCESS;
        BlockPos place = context.getClickedPos().relative(context.getClickedFace());
        if (!level.getBlockState(place).isAir()) return InteractionResult.PASS;
        Vec3 at = new Vec3(place.getX() + 0.5, place.getY() + 0.02, place.getZ() + 0.5);
        MineEntity mine = new MineEntity(ModEntities.MINE.get(), level);
        mine.setAntiTank(antiTank);
        if (context.getPlayer() != null) mine.setOwnerUuid(context.getPlayer().getUUID());
        mine.setPos(at);
        if (!level.addFreshEntity(mine)) return InteractionResult.PASS;
        ItemStack stack = context.getItemInHand();
        if (context.getPlayer() != null && !context.getPlayer().getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
