package nadiendev.constructionwand.containers.handlers;

import com.klikli_dev.occultism.api.common.blockentity.IStorageController;
import com.klikli_dev.occultism.api.common.data.GlobalBlockPos;
import com.klikli_dev.occultism.common.item.storage.StorageRemoteItem;
import com.klikli_dev.occultism.common.misc.ItemStackComparator;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.basics.WandUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/** Supplies blocks from the Occultism storage actuator a remote storage accessor is linked to. */
public class HandlerOccultism implements IContainerHandler
{
    /** Where the accessor stores the position of its actuator. */
    private static final String LINK_KEY = "linkedStorageController";

    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return inventoryStack.getItem() instanceof StorageRemoteItem;
    }

    @Override
    public int countItems(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        // Several accessors may be linked to one actuator: count it once
        if(!isFirstForTarget(player, inventoryStack)) return 0;
        IStorageController controller = controller(player, inventoryStack);
        if(controller == null) return 0;

        ItemStack single = itemStack.copy();
        single.setCount(1);
        return controller.getAvailableAmount(new ItemStackComparator(single, true));
    }

    @Override
    public int useItems(Player player, ItemStack itemStack, ItemStack inventoryStack, int count) {
        IStorageController controller = controller(player, inventoryStack);
        if(controller == null) return count;

        while(count > 0) {
            ItemStack taken = controller.getItemStack(stored -> WandUtil.stackEquals(stored, itemStack), count, false);
            if(taken.isEmpty()) break;
            count -= Math.min(count, taken.getCount());
        }
        controller.onContentsChanged();
        return count;
    }

    /** False if an earlier slot of the inventory holds an accessor linked to the same actuator. */
    private static boolean isFirstForTarget(Player player, ItemStack remote) {
        for(ItemStack other : player.getInventory().items) {
            if(other == remote) return true;
            if(other.getItem() instanceof StorageRemoteItem
                    && Objects.equals(other.getTagElement(LINK_KEY), remote.getTagElement(LINK_KEY))) {
                return false;
            }
        }
        return true;
    }

    /** The linked actuator, only if its chunk is loaded. */
    private static IStorageController controller(Player player, ItemStack remote) {
        if(!(player instanceof ServerPlayer serverPlayer)) return null;

        CompoundTag link = remote.getTagElement(LINK_KEY);
        if(link == null) return null;

        GlobalBlockPos target = GlobalBlockPos.from(link);
        ServerLevel level = serverPlayer.getServer().getLevel(target.getDimensionKey());
        if(level == null || !level.isLoaded(target.getPos())) return null;

        return StorageRemoteItem.getStorageController(remote, player.level());
    }
}
