package nadiendev.constructionwand.basics;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * Block tags a datapack can edit to decide what the wands may touch.
 */
public final class ModTags
{
    /** Blocks the wands never place, replace, remove or exchange. */
    public static final TagKey<Block> DENIED = block("denied");

    /** Blocks the Destruction and Exchange cores leave alone (they can still be built next to). */
    public static final TagKey<Block> NO_DISMANTLE = block("no_dismantle");

    private static TagKey<Block> block(String name) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.fromNamespaceAndPath("constructionwand", name));
    }

    private ModTags() {
    }
}
