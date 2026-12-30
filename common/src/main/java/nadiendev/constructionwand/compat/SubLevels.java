package nadiendev.constructionwand.compat;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Some mods keep the blocks of moving structures far away from where they are shown. This is the bridge between those
 * storage positions and the world. Without such a mod both are the same.
 */
public final class SubLevels
{
    public interface Resolver
    {
        /** Where a stored position is in the world. */
        Vec3 toWorld(Level level, Vec3 pos);

        /** Whether both positions belong to the same structure, or both to the world itself. */
        boolean sameSpace(Level level, BlockPos first, BlockPos second);
    }

    private static Resolver resolver = new Resolver()
    {
        @Override
        public Vec3 toWorld(Level level, Vec3 pos) {
            return pos;
        }

        @Override
        public boolean sameSpace(Level level, BlockPos first, BlockPos second) {
            return true;
        }
    };

    private SubLevels() {
    }

    public static void setResolver(Resolver newResolver) {
        resolver = newResolver;
    }

    /** The block position in the world where the center of the block at a stored position is. */
    public static BlockPos toWorld(Level level, BlockPos pos) {
        return BlockPos.containing(resolver.toWorld(level, Vec3.atCenterOf(pos)));
    }

    public static boolean sameSpace(Level level, BlockPos first, BlockPos second) {
        return resolver.sameSpace(level, first, second);
    }
}
