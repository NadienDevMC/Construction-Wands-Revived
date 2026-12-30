package nadiendev.constructionwand.containers.handlers;

import moze_intel.projecte.api.ItemInfo;
import moze_intel.projecte.api.capabilities.IKnowledgeProvider;
import moze_intel.projecte.api.proxy.IEMCProxy;
import moze_intel.projecte.api.proxy.ITransmutationProxy;
import moze_intel.projecte.gameObjs.items.TransmutationTablet;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.basics.WandUtil;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.math.BigInteger;

/** With a Transmutation Tablet in the inventory, learned blocks are paid for with the player's EMC. */
public class HandlerProjectE implements IContainerHandler
{
    @Override
    public boolean matches(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        return inventoryStack.getItem() instanceof TransmutationTablet;
    }

    @Override
    public int countItems(Player player, ItemStack itemStack, ItemStack inventoryStack) {
        // The EMC belongs to the player, not to the tablet: count it once
        if(!(player instanceof ServerPlayer) || !isFirstTablet(player, inventoryStack)) return 0;

        long price = price(itemStack);
        if(price <= 0) return 0;

        IKnowledgeProvider knowledge = ITransmutationProxy.INSTANCE.getKnowledgeProviderFor(player.getUUID());
        if(!knowledge.hasKnowledge(itemStack)) return 0;

        return knowledge.getEmc().divide(BigInteger.valueOf(price))
                .min(BigInteger.valueOf(Integer.MAX_VALUE)).intValue();
    }

    @Override
    public int useItems(Player player, ItemStack itemStack, ItemStack inventoryStack, int count) {
        if(!(player instanceof ServerPlayer serverPlayer)) return count;

        long price = price(itemStack);
        if(price <= 0) return count;

        IKnowledgeProvider knowledge = ITransmutationProxy.INSTANCE.getKnowledgeProviderFor(player.getUUID());
        if(!knowledge.hasKnowledge(itemStack)) return count;

        BigInteger unit = BigInteger.valueOf(price);
        int taken = knowledge.getEmc().divide(unit).min(BigInteger.valueOf(count)).intValue();
        if(taken <= 0) return count;

        knowledge.setEmc(knowledge.getEmc().subtract(unit.multiply(BigInteger.valueOf(taken))));
        knowledge.syncEmc(serverPlayer);
        return count - taken;
    }

    private static boolean isFirstTablet(Player player, ItemStack tablet) {
        for(ItemStack other : player.getInventory().items) {
            if(other == tablet) return true;
            if(other.getItem() instanceof TransmutationTablet) return false;
        }
        return true;
    }

    /** EMC per item, or 0 if transmuting would not give exactly this stack (e.g. it carries extra data). */
    private static long price(ItemStack itemStack) {
        ItemInfo info = IEMCProxy.INSTANCE.getPersistentInfo(ItemInfo.fromStack(itemStack));
        ItemStack result = info.createStack();
        if(!WandUtil.stackEquals(result, itemStack)) return 0;
        return IEMCProxy.INSTANCE.getValue(info);
    }
}
