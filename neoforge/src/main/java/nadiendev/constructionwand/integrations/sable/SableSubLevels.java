package nadiendev.constructionwand.integrations.sable;

import dev.ryanhcode.sable.companion.SableCompanion;
import nadiendev.constructionwand.compat.SubLevels;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Sable sub-levels. Only load this class when Sable is present. */
public class SableSubLevels implements SubLevels.Resolver
{
    @Override
    public Vec3 toWorld(Level level, Vec3 pos) {
        return SableCompanion.INSTANCE.projectOutOfSubLevel(level, pos);
    }

    @Override
    public boolean sameSpace(Level level, BlockPos first, BlockPos second) {
        return SableCompanion.INSTANCE.getContaining(level, first) == SableCompanion.INSTANCE.getContaining(level, second);
    }
}
