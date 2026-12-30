package nadiendev.constructionwand.wand.supplier;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.basics.WandUtil;

import org.jetbrains.annotations.Nullable;

/**
 * Block sources outside of the carried inventory: the chest bound to a wand and the Ender Chest of the player.
 * Containers are only read and modified on the server.
 */
public final class RemoteSources
{
    private static final String TAG_BOUND = "bound_chest";

    private RemoteSources() {
    }

    @Nullable
    private static GlobalPos getBound(ItemStack wand) {
        CompoundTag tag = wand.getTagElement(TAG_BOUND);
        if(tag == null) return null;

        ResourceLocation dimension = ResourceLocation.tryParse(tag.getString("dim"));
        if(dimension == null) return null;
        return GlobalPos.of(ResourceKey.create(Registries.DIMENSION, dimension), BlockPos.of(tag.getLong("pos")));
    }

    private static void setBound(ItemStack wand, GlobalPos bound) {
        CompoundTag tag = wand.getOrCreateTagElement(TAG_BOUND);
        tag.putString("dim", bound.dimension().location().toString());
        tag.putLong("pos", bound.pos().asLong());
    }

    public static boolean isBindable(Level world, BlockPos pos) {
        BlockState state = world.getBlockState(pos);
        return state.getBlock() instanceof ChestBlock || state.getBlock() instanceof BarrelBlock
                || state.getBlock() instanceof ShulkerBoxBlock;
    }

    /** Binds the container at pos to the wand, or unbinds it when it is already the bound one. */
    public static boolean toggleBinding(Level world, Player player, ItemStack wand, BlockPos pos) {
        if(!world.mayInteract(player, pos)) return false;

        GlobalPos bound = getBound(wand);
        if(bound != null && bound.dimension().equals(world.dimension()) && isSameContainer(world, pos, bound.pos())) {
            wand.removeTagKey(TAG_BOUND);
            player.displayClientMessage(Component.translatable(ConstructionWand.MODID + ".message.chest_unbound")
                    .withStyle(ChatFormatting.YELLOW), true);
        }
        else {
            setBound(wand, GlobalPos.of(world.dimension(), pos.immutable()));
            player.displayClientMessage(Component.translatable(ConstructionWand.MODID + ".message.chest_bound",
                    pos.getX(), pos.getY(), pos.getZ()).withStyle(ChatFormatting.GREEN), true);
        }
        player.getInventory().setChanged();
        return true;
    }

    /** Both halves of a double chest count as the same container. */
    private static boolean isSameContainer(Level world, BlockPos clicked, BlockPos bound) {
        if(clicked.equals(bound)) return true;

        BlockState state = world.getBlockState(clicked);
        if(!(state.getBlock() instanceof ChestBlock) || state.getValue(ChestBlock.TYPE) == ChestType.SINGLE) return false;

        Direction connected = ChestBlock.getConnectedDirection(state);
        return clicked.relative(connected).equals(bound);
    }

    /** True when the wand has a chest bound in the dimension the player is in. Works on both sides. */
    public static boolean hasBoundChest(Player player, ItemStack wand) {
        GlobalPos bound = getBound(wand);
        return bound != null && bound.dimension().equals(player.level().dimension());
    }

    /** The bound container, if the player can use it right now. Always null on the client. */
    @Nullable
    public static Container getBoundContainer(Player player, ItemStack wand) {
        if(!(player instanceof ServerPlayer) || !hasBoundChest(player, wand)) return null;

        Level world = player.level();
        BlockPos pos = getBound(wand).pos();
        if(!world.isLoaded(pos) || !isBindable(world, pos) || !world.mayInteract(player, pos)) return null;

        BlockState state = world.getBlockState(pos);
        BlockEntity blockEntity = world.getBlockEntity(pos);
        if(blockEntity instanceof BaseContainerBlockEntity locked && !locked.canOpen(player)) return null;

        if(state.getBlock() instanceof ChestBlock chest) {
            // Do not load the chunk of the other half of a double chest
            if(state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                BlockPos other = pos.relative(ChestBlock.getConnectedDirection(state));
                if(!world.isLoaded(other)) return blockEntity instanceof Container single ? single : null;
                if(!world.mayInteract(player, other)) return null;
                if(world.getBlockEntity(other) instanceof BaseContainerBlockEntity otherLocked
                        && !otherLocked.canOpen(player)) return null;
            }
            return ChestBlock.getContainer(chest, state, world, pos, true);
        }
        return blockEntity instanceof Container container ? container : null;
    }

    public static int count(Container container, ItemStack template) {
        long total = 0;
        for(int i = 0; i < container.getContainerSize(); i++) {
            ItemStack stack = container.getItem(i);
            if(!stack.isEmpty() && WandUtil.stackEquals(stack, template)) total += stack.getCount();
        }
        return (int) Math.min(total, Integer.MAX_VALUE);
    }

    /** Removes up to count items matching the template; returns how many are still missing. */
    public static int take(Container container, ItemStack template, int count) {
        boolean changed = false;
        for(int i = 0; i < container.getContainerSize() && count > 0; i++) {
            ItemStack stack = container.getItem(i);
            if(stack.isEmpty() || !WandUtil.stackEquals(stack, template)) continue;

            count -= container.removeItem(i, Math.min(count, stack.getCount())).getCount();
            changed = true;
        }
        if(changed) container.setChanged();
        return count;
    }
}
