package nadiendev.constructionwand.containers.handlers;

import com.klikli_dev.occultism.api.common.blockentity.IStorageController;
import com.klikli_dev.occultism.common.item.storage.StorageRemoteItem;
import com.klikli_dev.occultism.common.misc.ItemStackComparator;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.containers.ContainerTrace;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/** Supplies blocks from the Occultism storage actuator a remote storage accessor is linked to. */
public class HandlerOccultism implements IContainerHandler
{
    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return inventoryStack.getItem() instanceof StorageRemoteItem;
    }

    @Override
    public int countItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack) {
        IStorageController controller = controller(player, inventoryStack);
        // Controllers are block entities, so two accessors linked to one give the same object
        if (controller == null || !trace.push(Objects.hash("occultism", System.identityHashCode(controller)))) return 0;

        return controller.getAvailableAmount(new ItemStackComparator(itemStack.copyWithCount(1), true));
    }

    @Override
    public int useItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack, int count) {
        IStorageController controller = controller(player, inventoryStack);
        if (controller == null) return count;

        while (count > 0) {
            ItemStack taken = controller.getItemStack(stored -> WandUtil.stackEquals(stored, itemStack), count, false);
            if (taken.isEmpty()) break;
            count -= Math.min(count, taken.getCount());
        }
        controller.onContentsChanged();
        return count;
    }

    private static IStorageController controller(Player player, ItemStack remote) {
        if (!(player instanceof ServerPlayer)) return null;
        return StorageRemoteItem.getStorageController(remote, player.level());
    }
}
