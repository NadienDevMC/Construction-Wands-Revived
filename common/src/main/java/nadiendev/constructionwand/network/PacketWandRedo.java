package nadiendev.constructionwand.network;

import nadiendev.constructionwand.basics.MessageCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.basics.WandUtil;
import net.minecraft.world.item.ItemStack;

import java.util.Set;

import static nadiendev.constructionwand.ConstructionWand.MODID;


public record PacketWandRedo() implements CustomPacketPayload
{
    public static final StreamCodec<FriendlyByteBuf, PacketWandRedo> CODEC = CustomPacketPayload.codec(
            PacketWandRedo::encode,
            PacketWandRedo::new);

    public static final Type<PacketWandRedo> ID = new Type<>(
            ResourceLocation.fromNamespaceAndPath(MODID, "wand_redo"));

    /** Constructor de decodificación — no hay datos que leer. */
    public PacketWandRedo(FriendlyByteBuf buffer) {
        this();
    }

    public void encode(FriendlyByteBuf buffer) {
        // Sin datos
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    // ── Handler ───────────────────────────────────────────────────────────────

    public static class Handler
    {
        public static void handle(final PacketWandRedo msg, final IPayloadContext ctx) {
            ctx.enqueueWork(() -> {
                if (!(ctx.player() instanceof ServerPlayer player)) return;

                // Solo si tiene varita en mano
                ItemStack wand = WandUtil.holdingWand(player);
                if (wand == null) return;

                
                boolean success = ConstructionWand.instance.undoHistory.redoLast(player, player.level(), wand);

                if (success) {
                    MessageCompat.overlay(player, 
                            Component.translatable("constructionwand.redo.success")
                                    .withStyle(net.minecraft.ChatFormatting.GREEN),
                            true);
                } else {
                    MessageCompat.overlay(player, 
                            Component.translatable("constructionwand.redo.nothing")
                                    .withStyle(net.minecraft.ChatFormatting.GRAY),
                            true);
                }
            })
            .exceptionally(e -> {
                ctx.disconnect(Component.translatable(
                        "constructionwand.networking.wand_redo.failed", e.getMessage()));
                return null;
            });
        }
    }
}