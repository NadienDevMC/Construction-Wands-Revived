package nadiendev.constructionwand.containers.handlers;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.containers.ContainerTrace;

import java.util.List;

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
    public int countItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack) {
        return ConstructionWand.instance.containerManager
                .countInList(player, trace, itemStack, getItemList(inventoryStack));
    }

    @Override
    public int useItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack, int count) {
        NonNullList<ItemStack> itemList = getItemList(inventoryStack);
        int remaining = ConstructionWand.instance.containerManager
                .useFromList(player, trace, itemStack, itemList, count);

        if(remaining < count) {
            setItemList(inventoryStack, itemList);
            player.getInventory().setChanged();
        }
        return remaining;
    }

    private NonNullList<ItemStack> getItemList(ItemStack itemStack) {
        ItemContainerContents contents = itemStack.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
        List<ItemStack> contentList = contents.nonEmptyItemCopyStream().toList();

        // Never smaller than what is stored: bigger modded boxes must not lose items on write back
        NonNullList<ItemStack> itemStacks = NonNullList.withSize(Math.max(SLOTS, contentList.size()), ItemStack.EMPTY);
        for (int i = 0; i < contentList.size(); i++) {
            itemStacks.set(i, contentList.get(i));
        }
        return itemStacks;
    }

    private void setItemList(ItemStack itemStack, NonNullList<ItemStack> itemStacks) {
        itemStack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(itemStacks));
    }
}