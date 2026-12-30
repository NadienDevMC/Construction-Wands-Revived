package nadiendev.constructionwand.containers.handlers;

import com.tom.storagemod.item.AdvWirelessTerminalItem;
import com.tom.storagemod.tile.StorageTerminalBlockEntity;
import com.tom.storagemod.util.StoredItemStack;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.basics.WandUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;
import java.util.Objects;

/** Supplies blocks from the Tom's Simple Storage network an advanced wireless terminal is bound to. */
public class HandlerAdvWirelessTerminal implements IContainerHandler
{
    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return inventoryStack.getItem() instanceof AdvWirelessTerminalItem;
    }

    @Override
    public int countItems(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        // Several terminals may be bound to the same block: count its network once
        if(!isFirstForTarget(player, inventoryStack)) return 0;
        StorageTerminalBlockEntity terminal = terminal(player, inventoryStack);
        if(terminal == null) return 0;

        long total = 0;
        for(Map.Entry<StoredItemStack, Long> stored : terminal.getStacks().entrySet()) {
            if(WandUtil.stackEquals(stored.getKey().getStack(), itemStack)) total += stored.getValue();
        }
        return (int) Math.min(total, Integer.MAX_VALUE);
    }

    @Override
    public int useItems(Player player, ItemStack itemStack, ItemStack inventoryStack, int count) {
        StorageTerminalBlockEntity terminal = terminal(player, inventoryStack);
        if(terminal == null) return count;

        ItemStack single = itemStack.copy();
        single.setCount(1);
        StoredItemStack wanted = new StoredItemStack(single);
        while(count > 0) {
            StoredItemStack pulled = terminal.pullStack(wanted, count);
            if(pulled == null || pulled.getQuantity() <= 0) break;
            count -= (int) Math.min(count, pulled.getQuantity());
        }
        return count;
    }

    /** False if an earlier slot of the inventory holds a terminal bound to the same block. */
    private static boolean isFirstForTarget(Player player, ItemStack wireless) {
        for(ItemStack other : player.getInventory().items) {
            if(other == wireless) return true;
            if(other.getItem() instanceof AdvWirelessTerminalItem && sameBinding(other, wireless)) return false;
        }
        return true;
    }

    private static boolean sameBinding(ItemStack a, ItemStack b) {
        CompoundTag first = a.getTag();
        CompoundTag second = b.getTag();
        if(first == null || second == null) return false;

        for(String key : new String[]{"BindX", "BindY", "BindZ", "BindDim"}) {
            if(!Objects.equals(first.get(key), second.get(key))) return false;
        }
        return true;
    }

    /** The bound terminal, only if it is loaded and the player is allowed to reach it from here. */
    private static StorageTerminalBlockEntity terminal(Player player, ItemStack wireless) {
        if(!(player instanceof ServerPlayer serverPlayer)) return null;

        CompoundTag tag = wireless.getTag();
        if(tag == null || !tag.contains("BindX")) return null;

        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("BindDim"));
        if(dimension == null) return null;

        ServerLevel level = serverPlayer.getServer().getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        BlockPos pos = new BlockPos(tag.getInt("BindX"), tag.getInt("BindY"), tag.getInt("BindZ"));
        if(level == null || !level.isLoaded(pos)) return null;

        if(level.getBlockEntity(pos) instanceof StorageTerminalBlockEntity terminal && terminal.canInteractWith(player)) {
            // The terminal only rebuilds its item list and storage access when asked to, on its next tick
            terminal.getStacks();
            terminal.updateServer();
            return terminal;
        }
        return null;
    }
}
