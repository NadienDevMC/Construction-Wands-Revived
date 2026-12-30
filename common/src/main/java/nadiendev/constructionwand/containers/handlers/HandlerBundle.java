package nadiendev.constructionwand.containers.handlers;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IContainerHandler;

import java.util.ArrayList;
import java.util.List;

public class HandlerBundle implements IContainerHandler
{
    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return inventoryStack != null && inventoryStack.getCount() == 1 && inventoryStack.getItem() instanceof BundleItem;
    }

    @Override
    public boolean isNestable() {
        return true;
    }

    @Override
    public int countItems(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return ConstructionWand.instance.containerManager
                .countInList(player, itemStack, getContents(inventoryStack));
    }

    @Override
    public int useItems(Player player, ItemStack itemStack, ItemStack inventoryStack, int count) {
        List<ItemStack> contents = getContents(inventoryStack);
        int remaining = ConstructionWand.instance.containerManager
                .useFromList(player, itemStack, contents, count);

        if(remaining < count) {
            contents.removeIf(ItemStack::isEmpty);
            setItemList(inventoryStack, contents);
        }
        return remaining;
    }

    /** Copies of the stored stacks, free to be modified. */
    private List<ItemStack> getContents(ItemStack bundleStack) {
        List<ItemStack> stacks = new ArrayList<>();
        CompoundTag tag = bundleStack.getTag();
        if(tag == null) return stacks;

        ListTag list = tag.getList("Items", 10);
        for(int i = 0; i < list.size(); i++) stacks.add(ItemStack.of(list.getCompound(i)));
        return stacks;
    }

    private void setItemList(ItemStack itemStack, List<ItemStack> itemStacks) {
        ListTag listTag = new ListTag();
        for(ItemStack stack : itemStacks) listTag.add(stack.save(new CompoundTag()));
        itemStack.getOrCreateTag().put("Items", listTag);
    }
}
