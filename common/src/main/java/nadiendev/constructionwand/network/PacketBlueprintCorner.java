package nadiendev.constructionwand.network;

import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import nadiendev.constructionwand.wand.action.ActionBlueprint;

import javax.annotation.Nullable;

/** Server to client: the stored corner of the Blueprint core, null when there is none. */
public class PacketBlueprintCorner
{
    @Nullable
    public final GlobalPos corner;

    public PacketBlueprintCorner(@Nullable GlobalPos corner) {
        this.corner = corner;
    }

    public static void encode(PacketBlueprintCorner msg, FriendlyByteBuf buffer) {
        buffer.writeBoolean(msg.corner != null);
        if(msg.corner == null) return;

        buffer.writeResourceKey(msg.corner.dimension());
        buffer.writeBlockPos(msg.corner.pos());
    }

    public static PacketBlueprintCorner decode(FriendlyByteBuf buffer) {
        if(!buffer.readBoolean()) return new PacketBlueprintCorner(null);

        return new PacketBlueprintCorner(GlobalPos.of(buffer.readResourceKey(Registries.DIMENSION), buffer.readBlockPos()));
    }

    public static class Handler
    {
        public static void handle(final PacketBlueprintCorner msg, final IPayloadContext ctx) {
            ctx.enqueueWork(() -> ActionBlueprint.setClientCorner(ctx.player(), msg.corner));
        }
    }
}
