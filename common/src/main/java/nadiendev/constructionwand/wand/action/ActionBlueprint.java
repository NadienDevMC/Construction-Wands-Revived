package nadiendev.constructionwand.wand.action;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IWandAction;
import nadiendev.constructionwand.api.IWandSupplier;
import nadiendev.constructionwand.basics.ConfigServer;
import nadiendev.constructionwand.basics.MessageCompat;
import nadiendev.constructionwand.compat.SubLevels;
import nadiendev.constructionwand.basics.option.WandOptions;
import nadiendev.constructionwand.network.ModMessages;
import nadiendev.constructionwand.network.PacketBlueprintCorner;
import nadiendev.constructionwand.wand.BlueprintShapes;
import nadiendev.constructionwand.wand.undo.ISnapshot;
import nadiendev.constructionwand.wand.undo.PlaceSnapshot;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Builds a shape between two corners: the first right click stores one, the second one builds.
 */
public class ActionBlueprint implements IWandAction
{
    // Client copy of the stored corner, only for the preview. It belongs to the player entity it was received for, so
    // it does not show up again after joining another world.
    private static WeakReference<Player> clientOwner = new WeakReference<>(null);
    @Nullable
    private static GlobalPos clientCorner;

    @Override
    public int getLimit(ItemStack wand) {
        return ConfigServer.getWandProperties(wand.getItem()).getBlueprint();
    }

    public static void setClientCorner(Player player, @Nullable GlobalPos corner) {
        clientOwner = new WeakReference<>(player);
        clientCorner = corner;
    }

    /** The stored corner of this player, or null when there is none in the dimension the player is in. */
    @Nullable
    public static BlockPos getCorner(Player player) {
        GlobalPos corner;
        if(player.level().isClientSide()) corner = clientOwner.get() == player ? clientCorner : null;
        else corner = ConstructionWand.instance.undoHistory.getBlueprintCorner(player);

        if(corner == null || !corner.dimension().equals(player.level().dimension())) return null;
        return corner.pos();
    }

    /** Server side: stores (or clears, with null) the corner and tells the client. */
    public static void setCorner(Player player, @Nullable BlockPos pos) {
        GlobalPos corner = pos == null ? null : GlobalPos.of(player.level().dimension(), pos.immutable());
        ConstructionWand.instance.undoHistory.setBlueprintCorner(player, corner);
        if(player instanceof ServerPlayer serverPlayer)
            ModMessages.sendToPlayer(new PacketBlueprintCorner(corner), serverPlayer);
    }

    /** Server side: the first of the two clicks. */
    public static void selectCorner(Level world, Player player, BlockHitResult hit) {
        BlockPos pos = targetPos(world, hit);
        setCorner(player, pos);
        MessageCompat.overlay(player,
                Component.translatable(ConstructionWand.MODID + ".message.blueprint_corner",
                        pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GREEN), true);
    }

    /** Server side: right click in the air. */
    public static void clearCorner(Player player) {
        if(getCorner(player) == null) return;
        setCorner(player, null);
        MessageCompat.overlay(player,
                Component.translatable(ConstructionWand.MODID + ".message.blueprint_cleared")
                        .withStyle(ChatFormatting.YELLOW), true);
    }

    /** Changes whenever something the preview depends on, besides the aimed block, changes. */
    public static int previewKey(Player player, ItemStack wand) {
        WandOptions options = new WandOptions(wand);
        return Objects.hash(options.cores.get().getRegistryName(), options.shape.get(), getCorner(player));
    }

    /** The position a corner stands for: where a block clicked there would be placed. */
    private static BlockPos targetPos(Level world, BlockHitResult hit) {
        BlockPos pos = hit.getBlockPos();
        return world.getBlockState(pos).canBeReplaced() ? pos : pos.relative(hit.getDirection());
    }

    @Nonnull
    @Override
    public List<ISnapshot> getSnapshots(Level world, Player player, BlockHitResult rayTraceResult,
                                        ItemStack wand, WandOptions options, IWandSupplier supplier, int limit) {
        List<ISnapshot> placeSnapshots = new ArrayList<>();
        BlockPos corner = getCorner(player);
        if(corner == null) return placeSnapshots;

        // The two corners must be on the same structure: between structures there is no shape to build
        BlockPos target = targetPos(world, rayTraceResult);
        if(!SubLevels.sameSpace(world, corner, target)) return placeSnapshots;

        for(BlockPos pos : BlueprintShapes.get(options.shape.get(), corner, target)) {
            if(placeSnapshots.size() >= limit) break;

            PlaceSnapshot snapshot = supplier.getPlaceSnapshot(world, pos, rayTraceResult, null);
            if(snapshot != null) placeSnapshots.add(snapshot);
        }
        return placeSnapshots;
    }

    @Nonnull
    @Override
    public List<ISnapshot> getSnapshotsFromAir(Level world, Player player, BlockHitResult rayTraceResult,
                                               ItemStack wand, WandOptions options, IWandSupplier supplier, int limit) {
        return new ArrayList<>();
    }
}
