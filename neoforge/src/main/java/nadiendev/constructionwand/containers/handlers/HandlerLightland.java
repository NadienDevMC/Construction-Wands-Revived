package nadiendev.constructionwand.containers.handlers;

import dev.xkmc.l2backpack.content.common.BaseBagItem;
import dev.xkmc.l2backpack.content.drawer.BaseDrawerItem;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.containers.ContainerTrace;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** L2 Backpack: bags with their own inventory and drawers that hold a single kind of item. */
public class HandlerLightland implements IContainerHandler
{
    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return inventoryStack.getCount() == 1
                && (inventoryStack.getItem() instanceof BaseBagItem || inventoryStack.getItem() instanceof BaseDrawerItem);
    }

    @Override
    public boolean isNestable() {
        return true;
    }

    @Override
    public int countItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack) {
        if (inventoryStack.getItem() instanceof BaseDrawerItem drawer) {
            if (!WandUtil.stackEquals(drawer.getDrawerContent(inventoryStack), itemStack)) return 0;
            return drawer.takeItem(inventoryStack, Integer.MAX_VALUE, player, true).getCount();
        }
        return ConstructionWand.instance.containerManager
                .countInList(player, trace, itemStack, contents(inventoryStack));
    }

    @Override
    public int useItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack, int count) {
        if (inventoryStack.getItem() instanceof BaseDrawerItem drawer) {
            if (!WandUtil.stackEquals(drawer.getDrawerContent(inventoryStack), itemStack)) return count;
            while (count > 0) {
                ItemStack taken = drawer.takeItem(inventoryStack, count, player, false);
                if (taken.isEmpty()) break;
                count -= Math.min(count, taken.getCount());
            }
            return count;
        }

        List<ItemStack> contents = contents(inventoryStack);
        int remaining = ConstructionWand.instance.containerManager
                .useFromList(player, trace, itemStack, contents, count);
        if (remaining < count) BaseBagItem.setItems(inventoryStack, contents);
        return remaining;
    }

    /** A copy of what the bag stores, safe to modify. */
    private static List<ItemStack> contents(ItemStack bag) {
        List<ItemStack> copy = new ArrayList<>();
        for (ItemStack stack : BaseBagItem.getItems(bag)) {
            copy.add(stack.copy());
        }
        return copy;
    }
}
