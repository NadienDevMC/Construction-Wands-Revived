package nadiendev.constructionwand.containers.handlers;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import nadiendev.constructionwand.platform.IItemInventory;
import nadiendev.constructionwand.platform.Services;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.containers.ContainerManager;
import nadiendev.constructionwand.containers.ContainerTrace;

public class HandlerCapability implements IContainerHandler
{
    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        // Empty slots are passed in as well, and the loaders refuse to build an item access for an empty stack
        return inventoryStack != null && !inventoryStack.isEmpty()
                && Services.PLATFORM.getItemInventory(inventoryStack) != null;
    }

    @Override
    public boolean isNestable() {
        return true;
    }

    @Override
    public int countItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack) {
        IItemInventory itemHandler = Services.PLATFORM.getItemInventory(inventoryStack);
        if(itemHandler == null) return 0;

        ContainerManager containerManager = ConstructionWand.instance.containerManager;
        long total = 0;
        for(int i = 0; i < itemHandler.getSlots(); i++) {
            ItemStack containerStack = itemHandler.getStack(i);
            if(WandUtil.stackEquals(itemStack, containerStack)) {
                total += Math.max(0, containerStack.getCount());
            } else if(!containerStack.isEmpty() && itemHandler.canSetStack(i, containerStack)) {
                total += containerManager.countNested(player, trace, itemStack, containerStack.copy());
            }
        }
        return (int) Math.min(total, Integer.MAX_VALUE);
    }

    @Override
    public int useItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack, int count) {
        IItemInventory itemHandler = Services.PLATFORM.getItemInventory(inventoryStack);
        if(itemHandler == null) return count;

        for(int i = 0; i < itemHandler.getSlots(); i++) {
            ItemStack handlerStack = itemHandler.getStack(i);
            if(WandUtil.stackEquals(itemStack, handlerStack)) {
                ItemStack extracted = itemHandler.extract(i, count, false);
                count -= extracted.getCount();
                if(count <= 0) break;
            }
        }

        // Then the containers stored inside. Only slots that can be written back are touched, or items would be duplicated
        ContainerManager containerManager = ConstructionWand.instance.containerManager;
        for(int i = 0; i < itemHandler.getSlots() && count > 0; i++) {
            ItemStack handlerStack = itemHandler.getStack(i);
            if(handlerStack.isEmpty() || WandUtil.stackEquals(itemStack, handlerStack)
                    || !itemHandler.canSetStack(i, handlerStack)) continue;

            ItemStack inner = handlerStack.copy();
            int remaining = containerManager.useNested(player, trace, itemStack, inner, count);
            if(remaining < count) {
                itemHandler.setStack(i, inner);
                count = remaining;
            }
        }
        return count;
    }
}