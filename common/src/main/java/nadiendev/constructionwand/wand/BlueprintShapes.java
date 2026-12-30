package nadiendev.constructionwand.wand;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import nadiendev.constructionwand.basics.option.WandOptions;

import java.util.ArrayList;
import java.util.List;

/**
 * Block positions of the shapes the Blueprint core builds between two corners. Positions come out from the lowest
 * layer to the highest (except lines), so that falling blocks have something to stand on.
 */
public final class BlueprintShapes
{
    /** Most positions a shape may produce. The preview computes it on the client, so it has to stay bounded. */
    private static final int MAX_POSITIONS = 32768;
    private static final int MAX_RADIUS = 128;

    private BlueprintShapes() {
    }

    public static List<BlockPos> get(WandOptions.SHAPE shape, BlockPos first, BlockPos second) {
        List<BlockPos> positions = new ArrayList<>();

        switch(shape) {
            case LINE -> line(positions, first, second);
            case WALL -> {
                // Vertical plane along the horizontal axis the two corners are furthest apart on
                boolean alongX = Math.abs(second.getX() - first.getX()) >= Math.abs(second.getZ() - first.getZ());
                BlockPos end = new BlockPos(alongX ? second.getX() : first.getX(), second.getY(),
                        alongX ? first.getZ() : second.getZ());
                cuboid(positions, first, end, false);
            }
            case FLOOR -> cuboid(positions, first, new BlockPos(second.getX(), first.getY(), second.getZ()), false);
            case BOX -> cuboid(positions, first, second, true);
            case CUBE -> cuboid(positions, first, second, false);
            case CIRCLE -> circle(positions, first, second, false);
            case RING -> circle(positions, first, second, true);
        }
        return positions;
    }

    private static void line(List<BlockPos> positions, BlockPos first, BlockPos second) {
        int dx = second.getX() - first.getX();
        int dy = second.getY() - first.getY();
        int dz = second.getZ() - first.getZ();
        int steps = Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dz)));

        for(int i = 0; i <= steps && positions.size() < MAX_POSITIONS; i++) {
            double t = steps == 0 ? 0 : (double) i / steps;
            positions.add(first.offset((int) Math.round(dx * t), (int) Math.round(dy * t), (int) Math.round(dz * t)));
        }
    }

    private static void cuboid(List<BlockPos> positions, BlockPos first, BlockPos second, boolean hollow) {
        int minX = Math.min(first.getX(), second.getX()), maxX = Math.max(first.getX(), second.getX());
        int minY = Math.min(first.getY(), second.getY()), maxY = Math.max(first.getY(), second.getY());
        int minZ = Math.min(first.getZ(), second.getZ()), maxZ = Math.max(first.getZ(), second.getZ());

        for(int y = minY; y <= maxY; y++) {
            for(int x = minX; x <= maxX; x++) {
                // Inside a hollow box only the two Z faces are left to fill
                boolean shell = !hollow || y == minY || y == maxY || x == minX || x == maxX;
                int step = shell ? 1 : Math.max(1, maxZ - minZ);

                for(int z = minZ; z <= maxZ; z += step) {
                    if(positions.size() >= MAX_POSITIONS) return;
                    positions.add(new BlockPos(x, y, z));
                }
            }
        }
    }

    /**
     * Disc (or its outline) centred on the first corner. It lies flat unless the second corner is higher or lower
     * than it is far away along one of the horizontal axes, in which case it stands upright.
     */
    private static void circle(List<BlockPos> positions, BlockPos center, BlockPos edge, boolean outline) {
        int dx = Math.abs(edge.getX() - center.getX());
        int dy = Math.abs(edge.getY() - center.getY());
        int dz = Math.abs(edge.getZ() - center.getZ());

        Direction.Axis normal = Direction.Axis.Y;
        if(dz < dy && dz <= dx) normal = Direction.Axis.Z;
        else if(dx < dy && dx < dz) normal = Direction.Axis.X;

        double distance = switch(normal) {
            case X -> Math.sqrt((double) dy * dy + (double) dz * dz);
            case Y -> Math.sqrt((double) dx * dx + (double) dz * dz);
            case Z -> Math.sqrt((double) dx * dx + (double) dy * dy);
        };
        int radius = (int) Math.min(Math.round(distance), MAX_RADIUS);

        // v is the vertical axis of an upright circle, so those are filled from the bottom as well
        for(int v = -radius; v <= radius; v++) {
            for(int u = -radius; u <= radius; u++) {
                if(!inDisc(u, v, radius)) continue;
                // Outline: blocks of the disc with a neighbour outside of it
                if(outline && inDisc(u + 1, v, radius) && inDisc(u - 1, v, radius)
                        && inDisc(u, v + 1, radius) && inDisc(u, v - 1, radius)) continue;
                if(positions.size() >= MAX_POSITIONS) return;

                positions.add(switch(normal) {
                    case X -> center.offset(0, v, u);
                    case Y -> center.offset(u, 0, v);
                    case Z -> center.offset(u, v, 0);
                });
            }
        }
    }

    private static boolean inDisc(int u, int v, int radius) {
        // Half a block of slack gives round looking circles without single blocks sticking out
        return u * u + v * v <= (radius + 0.5) * (radius + 0.5);
    }
}
