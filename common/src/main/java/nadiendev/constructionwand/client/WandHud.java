package nadiendev.constructionwand.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IContainerHandler;
import nadiendev.constructionwand.basics.ConfigClient;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.containers.handlers.HandlerCapability;
import nadiendev.constructionwand.containers.handlers.HandlerShulkerbox;
import nadiendev.constructionwand.containers.handlers.HandlerBundle;
import nadiendev.constructionwand.platform.Services;
import nadiendev.constructionwand.wand.action.ActionAngel;
import nadiendev.constructionwand.basics.option.WandOptions;

import java.util.ArrayList;
import java.util.List;

/** Small overlay next to the crosshair while a wand is held: blocks available and blocks per click. */
public final class WandHud
{
    /** Only handlers that can read a carried container without asking the server. */
    private static final IContainerHandler[] CLIENT_HANDLERS = {new HandlerShulkerbox(), new HandlerBundle(), new HandlerCapability()};

    private static int cachedTick = -1;
    private static ItemStack cachedTarget = ItemStack.EMPTY;
    private static int cachedCount;

    private WandHud() {
    }

    public static void render(GuiGraphicsExtractor graphics) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if(player == null || mc.gui.hud.isHidden() || player.isSpectator() || !ConfigClient.SHOW_HUD.get()) return;

        ItemStack wand = WandUtil.holdingWand(player);
        if(wand == null) return;

        int x = graphics.guiWidth() / 2 + 12;
        int y = graphics.guiHeight() / 2 + 8;

        ItemStack target = targetBlock(mc, player);
        if(!target.isEmpty()) {
            int count = count(player, target);
            graphics.item(target, x, y);
            graphics.text(mc.font, count == Integer.MAX_VALUE ? "\u221e" : String.valueOf(count),
                    x + 20, y + 4, count == 0 ? 0xFFFF5555 : 0xFFFFFFFF, true);
            y += 18;
        }

        if(!(new WandOptions(wand).cores.get().getWandAction() instanceof ActionAngel)) {
            graphics.text(mc.font, Component.translatable(ConstructionWand.MODID + ".hud.size",
                    BlockLimitControl.currentLimit(player, wand)), x, y, 0xFFFFFFFF, true);
        }
    }

    /** The block the wand would place: the one in the offhand, otherwise the one looked at. */
    private static ItemStack targetBlock(Minecraft mc, Player player) {
        ItemStack offhand = player.getItemInHand(InteractionHand.OFF_HAND);
        if(offhand.getItem() instanceof BlockItem) return offhand;

        if(mc.level == null || !(mc.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK)
            return ItemStack.EMPTY;

        ItemStack stack = new ItemStack(mc.level.getBlockState(hit.getBlockPos()).getBlock().asItem());
        return stack.getItem() instanceof BlockItem ? stack : ItemStack.EMPTY;
    }

    /** Recounted once per tick: looking into carried containers every frame is wasteful. */
    private static int count(Player player, ItemStack target) {
        if(player.isCreative()) return Integer.MAX_VALUE;
        if(cachedTick == player.tickCount && WandUtil.stackEquals(cachedTarget, target)) return cachedCount;

        List<ItemStack> inventory = new ArrayList<>(WandUtil.getFullInv(player));
        inventory.addAll(Services.PLATFORM.getCurioStacks(player));

        long total = 0;
        for(ItemStack stack : inventory) {
            if(stack.isEmpty()) continue;
            if(WandUtil.stackEquals(stack, target)) {
                total += stack.getCount();
                continue;
            }
            for(IContainerHandler handler : CLIENT_HANDLERS) {
                if(!handler.matches(player, target, stack)) continue;
                total += handler.countItems(player, null, target, stack);
                break;
            }
        }

        cachedTick = player.tickCount;
        cachedTarget = target.copy();
        cachedCount = (int) Math.min(total, Integer.MAX_VALUE);
        return cachedCount;
    }
}
