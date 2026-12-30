package nadiendev.constructionwand.api;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import nadiendev.constructionwand.containers.ContainerTrace;

public interface IContainerHandler
{
    boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack);

    /** Whether this container is also looked into when it is stored inside another container. */
    default boolean isNestable() {
        return false;
    }

    default int getSignature(Player player, ItemStack inventoryStack) {
        return System.identityHashCode(inventoryStack);
    }

    int countItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack);

    int useItems(Player player, ContainerTrace trace, ItemStack itemStack, ItemStack inventoryStack, int count);
}