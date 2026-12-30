package nadiendev.constructionwand.containers.handlers;

import com.tom.storagemod.Content;
import com.tom.storagemod.block.entity.StorageTerminalBlockEntity;
import com.tom.storagemod.components.WorldPos;
import com.tom.storagemod.inventory.StoredItemStack;
import com.tom.storagemod.item.AdvWirelessTerminalItem;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.containers.ContainerTrace;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Objects;

/** Supplies blocks from the Tom's Simple Storage network an advanced wireless terminal is bound to. */
public class HandlerAdvWirelessTerminal implements IContainerHandler
{
    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return inventoryStack.getItem() instanceof AdvWirelessTerminalItem;
    }

    @Override
    public int countItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack) {
        StorageTerminalBlockEntity terminal = terminal(player, inventoryStack);
        // Several terminals may be bound to the same block: count its network once
        if (terminal == null || !trace.push(Objects.hash("toms", terminal.getBlockPos(), terminal.getLevel().dimension()))) {
            return 0;
        }

        long total = 0;
        for (StoredItemStack stored : terminal.getStacks().values()) {
            if (WandUtil.stackEquals(stored.getStack(), itemStack)) total += stored.getQuantity();
        }
        return (int) Math.min(total, Integer.MAX_VALUE);
    }

    @Override
    public int useItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack, int count) {
        StorageTerminalBlockEntity terminal = terminal(player, inventoryStack);
        if (terminal == null) return count;

        StoredItemStack wanted = new StoredItemStack(itemStack.copyWithCount(1));
        while (count > 0) {
            StoredItemStack pulled = terminal.pullStack(wanted, count);
            if (pulled == null || pulled.getQuantity() <= 0) break;
            count -= (int) Math.min(count, pulled.getQuantity());
        }
        return count;
    }

    /** The bound terminal, only if it is loaded and the player is allowed to reach it from here. */
    private static StorageTerminalBlockEntity terminal(Player player, ItemStack wireless) {
        if (!(player instanceof ServerPlayer serverPlayer)) return null;

        WorldPos bound = wireless.get(Content.boundPosComponent.get());
        if (bound == null) return null;

        ServerLevel level = serverPlayer.level().getServer().getLevel(bound.dim());
        if (level == null || !level.isLoaded(bound.pos())) return null;

        if (level.getBlockEntity(bound.pos()) instanceof StorageTerminalBlockEntity terminal
                && terminal.canInteractWith(player, false)) {
            return terminal;
        }
        return null;
    }
}
