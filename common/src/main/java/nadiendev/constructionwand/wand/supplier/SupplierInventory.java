package nadiendev.constructionwand.wand.supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IWandSupplier;
import nadiendev.constructionwand.basics.ReplacementRegistry;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.basics.option.WandOptions;
import nadiendev.constructionwand.basics.pool.IPool;
import nadiendev.constructionwand.basics.pool.OrderedPool;
import nadiendev.constructionwand.containers.ContainerManager;
import nadiendev.constructionwand.wand.undo.PlaceSnapshot;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * Default WandSupplier. Takes items from player inventory.
 */
public class SupplierInventory implements IWandSupplier
{
    protected final Player player;
    protected final WandOptions options;

    protected HashMap<BlockItem, Integer> itemCounts;
    protected IPool<BlockItem> itemPool;
    private boolean ranOut;

    public SupplierInventory(Player player, WandOptions options) {
        this.player = player;
        this.options = options;
    }

    @Override
    public boolean ranOutOfBlocks() {
        return ranOut;
    }

    public void getSupply(@Nullable BlockItem target) {
        itemCounts = new LinkedHashMap<>();
        ItemStack offhandStack = player.getItemInHand(InteractionHand.OFF_HAND);

        itemPool = new OrderedPool<>();

        // Block in offhand -> override
        if(!offhandStack.isEmpty() && offhandStack.getItem() instanceof BlockItem) {
            addBlockItem((BlockItem) offhandStack.getItem());
        }
        // Otherwise use target block
        else if(target != null && target != Items.AIR) {
            addBlockItem(target);

            // Add replacement items
            if(options.match.get() != WandOptions.MATCH.EXACT) {
                for(Item it : ReplacementRegistry.getMatchingSet(target)) {
                    if(it instanceof BlockItem) addBlockItem((BlockItem) it);
                }
            }
        }
    }

    protected void addBlockItem(BlockItem item) {
        if(itemCounts.containsKey(item)) return;

        ItemStack template = new ItemStack(item);
        // Carried stock, including what is inside containers carried in the inventory (creative mode and handlers
        // that report an unlimited supply come back as Integer.MAX_VALUE)
        int count = WandUtil.countItem(player, item);
        // Saturating add: MAX_VALUE must not overflow
        if(count != Integer.MAX_VALUE) {
            count = (int) Math.min((long) count + countItemInRemoteSources(template), Integer.MAX_VALUE);
        }
        // Some containers can only be looked into on the server. The client only draws the preview, so assume the
        // carried container or bound chest can supply it. The server counts what is really there when placing.
        if(count == 0 && !(player instanceof ServerPlayer)
                && (hasContainerWithItem(template) || RemoteSources.hasBoundChest(player, options.getWandStack()))) {
            count = Integer.MAX_VALUE;
        }

        if(count > 0) {
            itemCounts.put(item, count);
            itemPool.add(item);
        }
    }

    private boolean hasContainerWithItem(ItemStack itemStack) {
        ContainerManager containerManager = ConstructionWand.instance.containerManager;

        for(ItemStack stack : WandUtil.getFullInv(player)) {
            if(containerManager.hasHandler(player, itemStack, stack)) return true;
        }
        return false;
    }

    /** Bound chest and Ender Chest, server side only. */
    private int countItemInRemoteSources(ItemStack itemStack) {
        if(!(player instanceof ServerPlayer)) return 0;

        Container bound = RemoteSources.getBoundContainer(player, options.getWandStack());
        long total = RemoteSources.count(player.getEnderChestInventory(), itemStack);
        if(bound != null) total += RemoteSources.count(bound, itemStack);
        return (int) Math.min(total, Integer.MAX_VALUE);
    }

    private int takeItemsRemote(int count, Item item) {
        if(!(player instanceof ServerPlayer) || count == 0) return count;

        ItemStack single = new ItemStack(item);
        Container bound = RemoteSources.getBoundContainer(player, options.getWandStack());
        if(bound != null) count = RemoteSources.take(bound, single, count);
        return RemoteSources.take(player.getEnderChestInventory(), single, count);
    }

    @Override
    @Nullable
    public PlaceSnapshot getPlaceSnapshot(Level world, BlockPos pos, BlockHitResult rayTraceResult,
                                          @Nullable BlockState supportingBlock) {
        if(!WandUtil.isPositionPlaceable(world, player, pos, options.replace.get())) return null;
        itemPool.reset();

        while(true) {
            // Draw item from pool (returns null if none are left)
            BlockItem item = itemPool.draw();
            if(item == null) {
                // Nothing left to draw: either nothing was carried at all or a stock has been used up
                if(itemCounts.isEmpty() || itemCounts.containsValue(0)) ranOut = true;
                return null;
            }

            int count = itemCounts.get(item);
            if(count == 0) continue;

            PlaceSnapshot placeSnapshot = PlaceSnapshot.get(world, player, rayTraceResult, pos, item, supportingBlock, options);
            if(placeSnapshot != null) {
                int ncount = count - 1;
                itemCounts.put(item, ncount);

                // Remove item from pool if there are no items left
                if(ncount == 0) itemPool.remove(item);

                return placeSnapshot;
            }
        }
    }

    @Override
    public int takeItemStack(ItemStack stack) {
        int count = stack.getCount();
        Item item = stack.getItem();

        if(player.getInventory().items == null) return count;
        if(player.isCreative()) return 0;

        List<ItemStack> hotbar = WandUtil.getHotbarWithOffhand(player);
        List<ItemStack> mainInv = WandUtil.getMainInv(player);

        // Take items from main inv, loose items first
        count = takeItemsInvList(count, item, mainInv, false);
        count = takeItemsInvList(count, item, mainInv, true);

        // Then containers in the hotbar, the bound chest and Ender Chest, and the loose stacks of the hotbar last
        count = takeItemsInvList(count, item, hotbar, true);
        count = takeItemsRemote(count, item);
        count = takeItemsInvList(count, item, hotbar, false);

        return count;
    }

    private int takeItemsInvList(int count, Item item, List<ItemStack> inv, boolean container) {
        ContainerManager containerManager = ConstructionWand.instance.containerManager;

        for(ItemStack stack : inv) {
            if(count == 0) break;

            if(container) {
                count = containerManager.useItems(player, new ItemStack(item), stack, count);
            }

            if(!container && WandUtil.stackEquals(stack, item)) {
                int toTake = Math.min(count, stack.getCount());
                stack.shrink(toTake);
                count -= toTake;
                player.getInventory().setChanged();
            }
        }
        return count;
    }
}
