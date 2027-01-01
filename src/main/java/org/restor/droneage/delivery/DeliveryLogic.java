package org.restor.droneage.delivery;

import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;

/** Container-to-container transfer used by courier drones and rovers. */
public final class DeliveryLogic {
    /** Result of moving as much of one stack as fits into one destination slot. */
    public record TransferPlan(int moved, int sourceRemaining, int targetCount) {}

    private DeliveryLogic() {}

    /** Pure stack arithmetic, kept separate so the transfer rules can be unit-tested headlessly. */
    public static TransferPlan plan(int sourceCount, int targetCount, int maxStack) {
        int source = Math.max(0, sourceCount);
        int target = Math.max(0, Math.min(maxStack, targetCount));
        int space = Math.max(0, maxStack - target);
        int moved = Math.min(source, space);
        return new TransferPlan(moved, source - moved, target + moved);
    }

    /**
     * Moves up to {@code maxStacks} source stacks into {@code to}; partial stacks are allowed
     * when the destination runs out of room. Returns the number of items moved.
     */
    public static int transfer(Container from, Container to, int maxStacks) {
        if (from == null || to == null || maxStacks <= 0) return 0;
        int movedTotal = 0;
        int stacksTouched = 0;
        for (int i = 0; i < from.getContainerSize() && stacksTouched < maxStacks; i++) {
            ItemStack source = from.getItem(i);
            if (source.isEmpty()) continue;
            int remaining = source.getCount();
            int startRemaining = remaining;
            for (int j = 0; j < to.getContainerSize() && remaining > 0; j++) {
                if (!to.canPlaceItem(j, source)) continue;
                ItemStack target = to.getItem(j);
                if (target.isEmpty()) {
                    TransferPlan p = plan(remaining, 0, source.getMaxStackSize());
                    if (p.moved() > 0) to.setItem(j, source.copyWithCount(p.targetCount()));
                    remaining = p.sourceRemaining();
                } else if (ItemStack.isSameItemSameComponents(target, source)) {
                    TransferPlan p = plan(remaining, target.getCount(), target.getMaxStackSize());
                    if (p.moved() > 0) to.setItem(j, target.copyWithCount(p.targetCount()));
                    remaining = p.sourceRemaining();
                }
            }
            if (remaining != startRemaining) {
                from.setItem(i, remaining <= 0 ? ItemStack.EMPTY : source.copyWithCount(remaining));
                movedTotal += startRemaining - remaining;
                stacksTouched++;
            }
        }
        if (movedTotal > 0) {
            from.setChanged();
            to.setChanged();
        }
        return movedTotal;
    }

    public static boolean hasItems(Container container) {
        if (container == null) return false;
        for (int i = 0; i < container.getContainerSize(); i++) {
            if (!container.getItem(i).isEmpty()) return true;
        }
        return false;
    }

    public static int countItems(Container container) {
        if (container == null) return 0;
        int n = 0;
        for (int i = 0; i < container.getContainerSize(); i++) {
            n += container.getItem(i).getCount();
        }
        return n;
    }
}
