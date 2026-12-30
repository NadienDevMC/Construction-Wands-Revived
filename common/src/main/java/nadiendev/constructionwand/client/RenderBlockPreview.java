package nadiendev.constructionwand.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.client.Camera;
import nadiendev.constructionwand.basics.ConfigClient;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.items.wand.ItemWand;
import nadiendev.constructionwand.wand.WandJob;
import nadiendev.constructionwand.wand.action.ActionBlueprint;

import java.util.Set;

public class RenderBlockPreview
{
    private WandJob wandJob;
    /** State of the Blueprint core the cached job was made with. */
    private int blueprintKey;
    /** Whether the last call replaced the vanilla outline; the outline is drawn in two passes since 1.21.9. */
    public boolean blockOutlineHandled;
    public Set<BlockPos> undoBlocks;

    /**
     * Renders the placement preview instead of the vanilla block outline.
     *
     * @return true when the vanilla outline must be skipped
     */
    public boolean renderBlockHighlight(BlockHitResult rtr, Camera camera, PoseStack ms, MultiBufferSource buffer,
                                        double partialTicks) {
        return blockOutlineHandled = renderPreview(rtr, camera, ms, buffer, partialTicks);
    }

    private boolean renderPreview(BlockHitResult rtr, Camera camera, PoseStack ms, MultiBufferSource buffer,
                                  double partialTicks) {
        if(rtr.getType() != HitResult.Type.BLOCK) return false;

        Entity entity = camera.entity();
        if(!(entity instanceof Player player)) return false;
        Set<BlockPos> blocks;
        int color = ConfigClient.PREVIEW_COLOR.get();

        ItemStack wand = WandUtil.holdingWand(player);
        if(wand == null) return false;

        if(!(player.isCrouching() && ClientEvents.isOptKeyDown())) {
            // Use cached wandJob for previews of the same target pos/dir
            // Exception: always update if blockCount < 2 to prevent 1-block previews when block updates
            // from the last placement are lagging
            int key = ActionBlueprint.previewKey(player, wand);
            if(wandJob == null || !compareRTR(wandJob.rayTraceResult, rtr) || !(wandJob.wand.equals(wand))
                || wandJob.blockCount() < 2 || key != blueprintKey) {
                blueprintKey = key;
                wandJob = ItemWand.getWandJob(player, player.level(), rtr, wand);
            }
            blocks = wandJob.getBlockPositions();
            if(wandJob.isMissingBlocks()) {
                color = ConfigClient.MISSING_COLOR.get();
                // Not a single block can be placed: mark the targeted block so the player still gets the warning
                if(blocks.isEmpty()) blocks = Set.of(rtr.getBlockPos());
            }
        }
        else {
            blocks = undoBlocks;
            color = ConfigClient.UNDO_COLOR.get();
        }

        if(blocks == null || blocks.isEmpty()) return false;

        VertexConsumer lineBuilder = buffer.getBuffer(net.minecraft.client.renderer.rendertype.RenderTypes.lines());

        // Relative to the camera given: for blocks of moving structures it is already in their own coordinates
        Vec3 view = camera.position();

        float colorR = (color >> 16 & 0xFF) / 255F;
        float colorG = (color >> 8 & 0xFF) / 255F;
        float colorB = (color & 0xFF) / 255F;

        for(BlockPos block : blocks) {
            AABB aabb = new AABB(block).move(-view.x, -view.y, -view.z);
            ShapeRenderer.renderShape(ms, lineBuilder, net.minecraft.world.phys.shapes.Shapes.create(aabb), 0, 0, 0,
                    net.minecraft.util.ARGB.colorFromFloat(0.4F, colorR, colorG, colorB), 1.0F);
        }

        return true;
    }

    public void reset() {
        wandJob = null;
    }

    private static boolean compareRTR(BlockHitResult rtr1, BlockHitResult rtr2) {
        return rtr1.getBlockPos().equals(rtr2.getBlockPos()) && rtr1.getDirection().equals(rtr2.getDirection());
    }
}
