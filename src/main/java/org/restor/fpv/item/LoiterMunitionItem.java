package org.restor.fpv.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.restor.fpv.entity.LancetMunitionEntity;
import org.restor.fpv.entity.ModEntities;

/** Hand-launched Lancet-style loitering munition. */
public class LoiterMunitionItem extends Item {
    public LoiterMunitionItem(Properties props) { super(props); }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && level instanceof ServerLevel sl) {
            LancetMunitionEntity munition = ModEntities.LOITER_MUNITION.get().create(sl, EntitySpawnReason.EVENT);
            if (munition != null) {
                Vec3 look = player.getLookAngle();
                Vec3 spawn = player.getEyePosition().add(look.scale(1.6)).add(0, -0.15, 0);
                munition.setPos(spawn.x, spawn.y, spawn.z);
                munition.setDeltaMovement(look.scale(1.2));
                sl.addFreshEntity(munition);
                level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_LAUNCH,
                    SoundSource.PLAYERS, 0.9f, 1.3f);
                if (!player.getAbilities().instabuild) stack.shrink(1);
            }
        }
        player.swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
        return InteractionResult.SUCCESS;
    }
}
