package nadiendev.constructionwand.containers.handlers;

import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IContainerHandler;

public class HandlerShulkerbox implements IContainerHandler
{
    private final int SLOTS = 27;

    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return inventoryStack != null && inventoryStack.getCount() == 1 && Block.byItem(inventoryStack.getItem()) instanceof ShulkerBoxBlock;
    }

    @Override
    public boolean isNestable() {
        return true;
    }

    @Override
    public int countItems(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return ConstructionWand.instance.containerManager
                .countInList(player, itemStack, getItemList(inventoryStack));
    }

    @Override
    public int useItems(Player player, ItemStack itemStack, ItemStack inventoryStack, int count) {
        NonNullList<ItemStack> itemList = getItemList(inventoryStack);
        int remaining = ConstructionWand.instance.containerManager
                .useFromList(player, itemStack, itemList, count);

        if(remaining < count) {
            setItemList(inventoryStack, itemList);
            player.getInventory().setChanged();
        }
        return remaining;
    }

    private NonNullList<ItemStack> getItemList(ItemStack itemStack) {
        CompoundTag rootTag = itemStack.getTag();
        CompoundTag entityTag = rootTag != null && rootTag.contains("BlockEntityTag", Tag.TAG_COMPOUND)
                ? rootTag.getCompound("BlockEntityTag") : new CompoundTag();

        // Never smaller than what is stored: bigger modded boxes must not lose items on write back
        int size = SLOTS;
        ListTag list = entityTag.getList("Items", Tag.TAG_COMPOUND);
        for(int i = 0; i < list.size(); i++) size = Math.max(size, (list.getCompound(i).getByte("Slot") & 255) + 1);

        NonNullList<ItemStack> itemStacks = NonNullList.withSize(size, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(entityTag, itemStacks);
        return itemStacks;
    }

    private void setItemList(ItemStack itemStack, NonNullList<ItemStack> itemStacks) {
        CompoundTag rootTag = itemStack.getOrCreateTag();
        if(!rootTag.contains("BlockEntityTag", Tag.TAG_COMPOUND)) {
            rootTag.put("BlockEntityTag", new CompoundTag());
        }
        ContainerHelper.saveAllItems(rootTag.getCompound("BlockEntityTag"), itemStacks);
    }
}
