package nadiendev.constructionwand.containers;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.containers.handlers.HandlerBundle;
import nadiendev.constructionwand.containers.handlers.HandlerCapability;
import nadiendev.constructionwand.containers.handlers.HandlerShulkerbox;

import java.util.ArrayList;
import java.util.List;
import nadiendev.constructionwand.basics.WandUtil;

public class ContainerManager
{
    /** How many containers deep, below the carried one, are still looked into. */
    private static final int MAX_DEPTH = 4;

    private final ArrayList<IContainerHandler> handlers;
    // Per thread: the client and the integrated server look into containers at the same time
    private final ThreadLocal<Integer> depth = ThreadLocal.withInitial(() -> 0);

    public ContainerManager() {
        handlers = new ArrayList<IContainerHandler>();
    }

    /** Handlers that only depend on vanilla or on the loader's item handler system. */
    public void registerDefaults() {
        // Component based containers go first: they are written directly, without the item handler's insertion rules
        register(new HandlerShulkerbox());
        register(new HandlerBundle());
        register(new HandlerCapability());
    }

    public boolean register(IContainerHandler handler) {
        return handlers.add(handler);
    }

    /** For handlers that must win over the generic item handler one. */
    public void registerFirst(IContainerHandler handler) {
        handlers.add(0, handler);
    }

    /** Counts what a container stored inside another container holds. */
    public int countNested(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inner) {
        IContainerHandler handler = nestedHandler(player, itemStack, inner);
        if (handler == null) return 0;

        int level = depth.get();
        depth.set(level + 1);
        try {
            return handler.countItems(player, trace, itemStack, inner);
        } finally {
            depth.set(level);
        }
    }

    /**
     * Takes items from a container stored inside another container. {@code inner} is modified, so the caller must pass
     * a copy it owns and write it back into the parent if the returned remaining amount went down.
     */
    public int useNested(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inner, int count) {
        IContainerHandler handler = nestedHandler(player, itemStack, inner);
        if (handler == null) return count;

        int level = depth.get();
        depth.set(level + 1);
        try {
            return handler.useItems(player, trace, itemStack, inner, count);
        } finally {
            depth.set(level);
        }
    }

    private IContainerHandler nestedHandler(Player player, ItemStack itemStack, ItemStack inner) {
        // Stacked containers share their data, taking from them would not be exact
        if (depth.get() >= MAX_DEPTH || inner.isEmpty() || inner.getCount() != 1) return null;

        for (IContainerHandler handler : handlers) {
            if (handler.isNestable() && handler.matches(player, itemStack, inner)) return handler;
        }
        return null;
    }

    /** Count over the contents of a container, including the containers among them. */
    public int countInList(Player player, ContainerTrace trace, ItemStack itemStack, List<ItemStack> contents) {
        long total = 0;
        for (ItemStack stack : contents) {
            if (stack.isEmpty()) continue;
            total += WandUtil.stackEquals(stack, itemStack) ? stack.getCount()
                    : countNested(player, trace, itemStack, stack);
        }
        return (int) Math.min(total, Integer.MAX_VALUE);
    }

    /**
     * Takes items from the contents of a container, loose ones first. The stacks are modified in place, so they must be
     * copies of what the container stores; write them back if the returned remaining amount went down.
     */
    public int useFromList(Player player, ContainerTrace trace, ItemStack itemStack, List<ItemStack> contents, int count) {
        for (ItemStack stack : contents) {
            if (count <= 0) return count;
            if (stack.isEmpty() || !WandUtil.stackEquals(stack, itemStack)) continue;
            int toTake = Math.min(count, stack.getCount());
            stack.shrink(toTake);
            count -= toTake;
        }
        for (ItemStack stack : contents) {
            if (count <= 0) break;
            if (stack.isEmpty() || WandUtil.stackEquals(stack, itemStack)) continue;
            count = useNested(player, trace, itemStack, stack, count);
        }
        return count;
    }

    /**
     * Devuelve true si algún handler registrado reconoce inventoryStack como
     * un container válido. Funciona en cliente y servidor.
     */
    public boolean hasHandler(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        for (IContainerHandler handler : handlers) {
            if (handler.matches(player, itemStack, inventoryStack)) {
                return true;
            }
        }
        return false;
    }

    public int countItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack) {
        for(IContainerHandler handler : handlers) {
            if(handler.matches(player, itemStack, inventoryStack)) {
                return handler.countItems(player, trace, itemStack, inventoryStack);
            }
        }
        return 0;
    }

    public int useItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack, int count) {
        for(IContainerHandler handler : handlers) {
            if(handler.matches(player, itemStack, inventoryStack)) {
                int prevCount = count;
                int remainingCount = handler.useItems(player, trace, itemStack, inventoryStack, count);
                if(remainingCount < prevCount) {
                    player.getInventory().setChanged();
                }
                return remainingCount;
            }
        }
        return count;
    }
}