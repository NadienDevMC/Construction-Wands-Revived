package nadiendev.constructionwand.client;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IWandAction;
import nadiendev.constructionwand.basics.ConfigServer;
import nadiendev.constructionwand.basics.MessageCompat;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.basics.option.WandOptions;
import nadiendev.constructionwand.component.ModDataComponents;
import nadiendev.constructionwand.items.ModItems;
import nadiendev.constructionwand.network.ModMessages;
import nadiendev.constructionwand.network.PacketBlockLimit;
import nadiendev.constructionwand.wand.action.ActionAngel;

/** Client side handling of the blocks per click setting of a wand. */
public final class BlockLimitControl
{
    private BlockLimitControl() {
    }

    /** Most blocks the wand can handle per click with its active core. */
    public static int maxLimit(Player player, ItemStack wand) {
        if(player.isCreative() && wand.getItem() == ModItems.WAND_INFINITY.get()) return ConfigServer.LIMIT_CREATIVE.get();
        return new WandOptions(wand).cores.get().getWandAction().getLimit(wand);
    }

    /** Blocks per click that apply right now. */
    public static int currentLimit(Player player, ItemStack wand) {
        int max = maxLimit(player, wand);
        int chosen = wand.getOrDefault(ModDataComponents.BLOCK_LIMIT.get(), 0);
        return chosen > 0 ? Math.min(chosen, max) : max;
    }

    /** @return true when the scroll was consumed */
    static boolean scroll(Player player, double scroll) {
        ItemStack wand = WandUtil.holdingWand(player);
        if(wand == null) return false;

        IWandAction action = new WandOptions(wand).cores.get().getWandAction();
        if(action instanceof ActionAngel) return false;

        int max = maxLimit(player, wand);
        int current = currentLimit(player, wand);
        int next = scroll > 0 ? current + step(current) : current - step(current - 1);
        next = Math.max(1, Math.min(next, max));

        // 0 stands for "the maximum", so a better core or config raises the amount with it
        int stored = next >= max ? 0 : next;
        if(stored > 0) wand.set(ModDataComponents.BLOCK_LIMIT.get(), stored);
        else wand.remove(ModDataComponents.BLOCK_LIMIT.get());
        ModMessages.sendToServer(new PacketBlockLimit(stored));

        if(ConstructionWand.instance.renderBlockPreview != null) ConstructionWand.instance.renderBlockPreview.reset();

        String key = ConstructionWand.MODID + (stored == 0 ? ".message.block_limit_max" : ".message.block_limit");
        MessageCompat.overlay(player, Component.translatable(key, next).withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    /** Bigger amounts move in bigger steps. */
    private static int step(int value) {
        if(value < 16) return 1;
        if(value < 64) return 4;
        if(value < 256) return 16;
        return 64;
    }
}
