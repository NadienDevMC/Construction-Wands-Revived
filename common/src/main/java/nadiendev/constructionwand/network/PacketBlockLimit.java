package nadiendev.constructionwand.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.wand.WandJob;

/** Stores the blocks per click of the held wand; 0 means the maximum of the wand. */
public class PacketBlockLimit
{
    public final int limit;

    public PacketBlockLimit(int limit) {
        this.limit = limit;
    }

    public static void encode(PacketBlockLimit msg, FriendlyByteBuf buffer) {
        buffer.writeVarInt(msg.limit);
    }

    public static PacketBlockLimit decode(FriendlyByteBuf buffer) {
        return new PacketBlockLimit(buffer.readVarInt());
    }

    public static class Handler
    {
        public static void handle(final PacketBlockLimit msg, final IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if(!(ctx.player() instanceof ServerPlayer player)) return;

                ItemStack wand = WandUtil.holdingWand(player);
                if(wand == null) return;

                WandJob.setChosenLimit(wand, msg.limit);
                player.getInventory().setChanged();
            });
        }
    }
}
