package nadiendev.constructionwand.containers.handlers;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BundleItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BundleContents;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.containers.ContainerTrace;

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
    public int countItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack) {
        return ConstructionWand.instance.containerManager
                .countInList(player, trace, itemStack, getContents(inventoryStack));
    }

    @Override
    public int useItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack, int count) {
        List<ItemStack> contents = getContents(inventoryStack);
        int remaining = ConstructionWand.instance.containerManager
                .useFromList(player, trace, itemStack, contents, count);

        if(remaining < count) {
            contents.removeIf(ItemStack::isEmpty);
            inventoryStack.set(DataComponents.BUNDLE_CONTENTS, new BundleContents(contents.stream()
                    .map(net.minecraft.world.item.ItemStackTemplate::fromNonEmptyStack).toList()));
        }
        return remaining;
    }

    /** Copies of the stored stacks, free to be modified. */
    private List<ItemStack> getContents(ItemStack bundleStack) {
        BundleContents contents = bundleStack.getOrDefault(DataComponents.BUNDLE_CONTENTS, BundleContents.EMPTY);
        List<ItemStack> stacks = new ArrayList<>();
        contents.itemCopyStream().forEach(stacks::add);
        return stacks;
    }
}