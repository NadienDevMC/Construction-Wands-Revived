package nadiendev.constructionwand.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.component.ModDataComponents;

import static nadiendev.constructionwand.ConstructionWand.MODID;

/** Stores the blocks per click of the held wand; 0 means the maximum of the wand. */
public record PacketBlockLimit(int limit) implements CustomPacketPayload
{
    public static final StreamCodec<FriendlyByteBuf, PacketBlockLimit> CODEC = CustomPacketPayload.codec(
            PacketBlockLimit::encode,
            PacketBlockLimit::new);
    public static final Type<PacketBlockLimit> ID = new Type<>(ResourceLocation.fromNamespaceAndPath(MODID, "block_limit"));

    private PacketBlockLimit(FriendlyByteBuf buffer) {
        this(buffer.readVarInt());
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeVarInt(limit);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public static class Handler
    {
        public static void handle(final PacketBlockLimit msg, final IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (ctx.player() instanceof ServerPlayer player) {
                    ItemStack wand = WandUtil.holdingWand(player);
                    if(wand == null) return;

                    if(msg.limit > 0) wand.set(ModDataComponents.BLOCK_LIMIT.get(), msg.limit);
                    else wand.remove(ModDataComponents.BLOCK_LIMIT.get());
                    player.getInventory().setChanged();
                }
            })
            .exceptionally(e -> {
                ctx.disconnect(Component.translatable("constructionwand.networking.wand_option.failed", e.getMessage()));
                return null;
            });
        }
    }
}
