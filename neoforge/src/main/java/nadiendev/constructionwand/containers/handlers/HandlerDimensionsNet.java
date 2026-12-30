package nadiendev.constructionwand.containers.handlers;

import com.wintercogs.beyonddimensions.api.dimensionnet.DimensionsNet;
import com.wintercogs.beyonddimensions.api.dimensionnet.UnifiedStorage;
import com.wintercogs.beyonddimensions.api.storage.key.impl.ItemStackKey;
import com.wintercogs.beyonddimensions.common.item.NetedItem;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.containers.ContainerTrace;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/** Supplies blocks from the Beyond Dimensions network an item (terminal and others) is linked to. */
public class HandlerDimensionsNet implements IContainerHandler
{
    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return inventoryStack.getItem() instanceof NetedItem;
    }

    @Override
    public int countItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack) {
        DimensionsNet net = net(player, inventoryStack);
        if (net == null || !trace.push(Objects.hash("beyonddimensions", net.getId()))) return 0;

        long amount = net.getUnifiedStorage().getStackByKey(key(itemStack)).amount();
        return (int) Math.min(amount, Integer.MAX_VALUE);
    }

    @Override
    public int useItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack, int count) {
        DimensionsNet net = net(player, inventoryStack);
        if (net == null) return count;

        UnifiedStorage storage = net.getUnifiedStorage();
        // Exact match only, neither simulated nor fuzzy
        long taken = storage.extract(key(itemStack), count, false, false).amount();
        return count - (int) Math.min(taken, count);
    }

    private static ItemStackKey key(ItemStack itemStack) {
        return new ItemStackKey(itemStack.copyWithCount(1));
    }

    /** The linked network, only for players that still belong to it. */
    private static DimensionsNet net(Player player, ItemStack linked) {
        if (!(player instanceof ServerPlayer)) return null;

        DimensionsNet net = NetedItem.getNet(linked);
        if (net == null || net.deleted) return null;
        return net.isOwner(player) || net.getPlayers().contains(player.getUUID()) ? net : null;
    }
}
