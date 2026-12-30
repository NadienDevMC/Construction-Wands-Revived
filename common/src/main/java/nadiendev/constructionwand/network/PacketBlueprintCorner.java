package nadiendev.constructionwand.network;

import net.minecraft.core.GlobalPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import nadiendev.constructionwand.wand.action.ActionBlueprint;

import javax.annotation.Nullable;

import static nadiendev.constructionwand.ConstructionWand.MODID;

/** Server to client: the stored corner of the Blueprint core, null when there is none. */
public record PacketBlueprintCorner(@Nullable GlobalPos corner) implements CustomPacketPayload
{
    public static final StreamCodec<FriendlyByteBuf, PacketBlueprintCorner> CODEC = CustomPacketPayload.codec(
            PacketBlueprintCorner::encode,
            PacketBlueprintCorner::new);
    public static final Type<PacketBlueprintCorner> ID = new Type<>(ResourceLocation.fromNamespaceAndPath(MODID, "blueprint_corner"));

    private PacketBlueprintCorner(FriendlyByteBuf buffer) {
        this(buffer.readBoolean() ? GlobalPos.STREAM_CODEC.decode(buffer) : null);
    }

    public void encode(FriendlyByteBuf buffer) {
        buffer.writeBoolean(corner != null);
        if(corner != null) GlobalPos.STREAM_CODEC.encode(buffer, corner);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return ID;
    }

    public static class Handler
    {
        public static void handle(final PacketBlueprintCorner msg, final IPayloadContext ctx) {
            ctx.enqueueWork(() -> ActionBlueprint.setClientCorner(ctx.player(), msg.corner))
                    .exceptionally(e -> {
                        ctx.disconnect(Component.translatable("constructionwand.networking.blueprint_corner.failed", e.getMessage()));
                        return null;
                    });
        }
    }
}
