package nadiendev.constructionwand.containers.handlers;

import dev.xkmc.l2backpack.content.common.BaseBagItem;
import dev.xkmc.l2backpack.content.drawer.BaseDrawerItem;
import dev.xkmc.l2backpack.content.drawer.DrawerItem;
import dev.xkmc.l2backpack.content.remote.common.DrawerAccess;
import dev.xkmc.l2backpack.content.remote.drawer.EnderDrawerItem;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IContainerHandler;
import net.minecraft.server.level.ServerPlayer;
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
    public int countItems(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        if(inventoryStack.getItem() instanceof BaseDrawerItem drawer) {
            if(!BaseDrawerItem.canAccept(inventoryStack, itemStack)) return 0;
            return drawerCount(player, drawer, inventoryStack);
        }
        return ConstructionWand.instance.containerManager
                .countInList(player, itemStack, contents(inventoryStack));
    }

    @Override
    public int useItems(Player player, ItemStack itemStack, ItemStack inventoryStack, int count) {
        if(inventoryStack.getItem() instanceof BaseDrawerItem drawer) {
            if(!BaseDrawerItem.canAccept(inventoryStack, itemStack)) return count;
            // Ender drawers live in the world data, only the server can take from them
            if(drawer instanceof EnderDrawerItem
                    && (!(player instanceof ServerPlayer) || EnderDrawerItem.getOwner(inventoryStack).isEmpty())) {
                return count;
            }
            // A single call gives one stack at most
            while(count > 0) {
                ItemStack taken = drawer.takeItem(inventoryStack, count, player, false);
                if(taken.isEmpty()) break;
                count -= Math.min(count, taken.getCount());
            }
            return count;
        }

        List<ItemStack> contents = contents(inventoryStack);
        int remaining = ConstructionWand.instance.containerManager
                .useFromList(player, itemStack, contents, count);
        if(remaining < count) BaseBagItem.setItems(inventoryStack, contents);
        return remaining;
    }

    private static int drawerCount(Player player, BaseDrawerItem drawer, ItemStack stack) {
        if(drawer instanceof DrawerItem) return DrawerItem.getCount(stack);
        if(drawer instanceof EnderDrawerItem) {
            if(!(player instanceof ServerPlayer) || EnderDrawerItem.getOwner(stack).isEmpty()) return 0;
            return DrawerAccess.of(player.level(), stack).getCount();
        }
        // Unknown drawer kinds: only what one simulated extraction shows
        return drawer.takeItem(stack, Integer.MAX_VALUE, player, true).getCount();
    }

    /** A copy of what the bag stores, safe to modify. */
    private static List<ItemStack> contents(ItemStack bag) {
        List<ItemStack> copy = new ArrayList<>();
        for(ItemStack stack : BaseBagItem.getItems(bag)) {
            copy.add(stack.copy());
        }
        return copy;
    }
}
