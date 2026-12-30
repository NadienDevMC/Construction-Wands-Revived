package nadiendev.constructionwand.platform;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/** Exposes a NeoForge {@link IItemHandler} as a common inventory. */
public record NeoItemInventory(IItemHandler handler) implements IItemInventory {

    @Override
    public int getSlots() {
        return handler.getSlots();
    }

    @Override
    public ItemStack getStack(int slot) {
        return handler.getStackInSlot(slot);
    }

    @Override
    public ItemStack extract(int slot, int amount, boolean simulate) {
        return handler.extractItem(slot, amount, simulate);
    }

    @Override
    public ItemStack insert(int slot, ItemStack stack, boolean simulate) {
        return handler.insertItem(slot, stack, simulate);
    }

    @Override
    public boolean canSetStack(int slot, ItemStack stack) {
        return handler instanceof IItemHandlerModifiable && handler.isItemValid(slot, stack);
    }

    @Override
    public boolean setStack(int slot, ItemStack stack) {
        if (!canSetStack(slot, stack)) return false;
        ((IItemHandlerModifiable) handler).setStackInSlot(slot, stack);
        return true;
    }
}
