package nadiendev.constructionwand.containers.handlers;

import com.wintercogs.beyonddimensions.api.dimensionnet.DimensionsNet;
import com.wintercogs.beyonddimensions.api.dimensionnet.UnifiedStorage;
import com.wintercogs.beyonddimensions.api.storage.key.impl.ItemStackKey;
import com.wintercogs.beyonddimensions.common.item.NetedItem;
import nadiendev.constructionwand.api.IContainerHandler;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** Supplies blocks from the Beyond Dimensions network an item (terminal and others) is linked to. */
public class HandlerDimensionsNet implements IContainerHandler
{
    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return inventoryStack.getItem() instanceof NetedItem;
    }

    @Override
    public int countItems(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        DimensionsNet net = net(player, inventoryStack);
        // Several items may be linked to the same network: count it once
        if(net == null || !isFirstForNet(player, inventoryStack)) return 0;

        long amount = net.getUnifiedStorage().getStackByKey(key(itemStack)).amount();
        return (int) Math.min(amount, Integer.MAX_VALUE);
    }

    @Override
    public int useItems(Player player, ItemStack itemStack, ItemStack inventoryStack, int count) {
        DimensionsNet net = net(player, inventoryStack);
        if(net == null) return count;

        UnifiedStorage storage = net.getUnifiedStorage();
        // Exact match only, neither simulated nor fuzzy
        long taken = storage.extract(key(itemStack), count, false, false).amount();
        return count - (int) Math.min(taken, count);
    }

    private static ItemStackKey key(ItemStack itemStack) {
        ItemStack single = itemStack.copy();
        single.setCount(1);
        return new ItemStackKey(single);
    }

    /** False if an earlier slot of the inventory holds an item linked to the same network. */
    private static boolean isFirstForNet(Player player, ItemStack linked) {
        int id = NetedItem.getNetId(linked);
        for(ItemStack other : player.getInventory().items) {
            if(other == linked) return true;
            if(other.getItem() instanceof NetedItem && NetedItem.getNetId(other) == id) return false;
        }
        return true;
    }

    /** The linked network, only for players that still belong to it. */
    private static DimensionsNet net(Player player, ItemStack linked) {
        if(!(player instanceof ServerPlayer)) return null;

        DimensionsNet net = NetedItem.getNet(linked);
        if(net == null || net.deleted) return null;
        return net.isOwner(player) || net.getPlayers().contains(player.getUUID()) ? net : null;
    }
}
