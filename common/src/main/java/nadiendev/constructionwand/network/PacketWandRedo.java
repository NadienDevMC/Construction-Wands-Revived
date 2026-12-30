package nadiendev.constructionwand.network;

import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.basics.WandUtil;

public class PacketWandRedo
{
    public PacketWandRedo() {}

    public static void encode(PacketWandRedo msg, FriendlyByteBuf buffer) {}

    public static PacketWandRedo decode(FriendlyByteBuf buffer) {
        return new PacketWandRedo();
    }

    public static class Handler
    {
        public static void handle(final PacketWandRedo msg, final IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if(!(ctx.player() instanceof ServerPlayer player)) return;

                ItemStack wand = WandUtil.holdingWand(player);
                if(wand == null) return;

                boolean success = ConstructionWand.instance.undoHistory.redoLast(player, player.level(), wand);

                player.displayClientMessage(
                        Component.translatable(success
                                        ? "constructionwand.redo.success"
                                        : "constructionwand.redo.nothing")
                                .withStyle(success ? ChatFormatting.GREEN : ChatFormatting.GRAY),
                        true);
            });
        }
    }
}
