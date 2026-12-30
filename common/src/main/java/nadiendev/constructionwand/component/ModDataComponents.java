package nadiendev.constructionwand.component;

import com.mojang.serialization.Codec;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import nadiendev.constructionwand.registry.Registrar;
import nadiendev.constructionwand.registry.RegistryObject;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.basics.option.WandOptions;

import java.util.function.Supplier;

public class ModDataComponents
{
    public static final Registrar<DataComponentType<?>> DATA_COMPONENT_TYPES = new Registrar<>(BuiltInRegistries.DATA_COMPONENT_TYPE);

    public static final Supplier<DataComponentType<WandOptions.LOCK>> LOCK = DATA_COMPONENT_TYPES.register("lock", () ->
            DataComponentType.<WandOptions.LOCK>builder()
                    .persistent(WandOptions.LOCK.CODEC)
                    .networkSynchronized(WandOptions.LOCK.STREAM_CODEC)
                    .build());

    public static final Supplier<DataComponentType<WandOptions.DIRECTION>> DIRECTION = DATA_COMPONENT_TYPES.register("direction", () ->
            DataComponentType.<WandOptions.DIRECTION>builder()
                    .persistent(WandOptions.DIRECTION.CODEC)
                    .networkSynchronized(WandOptions.DIRECTION.STREAM_CODEC)
                    .build());

    public static final Supplier<DataComponentType<Boolean>> REPLACE = DATA_COMPONENT_TYPES.register("replace", () ->
            DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    public static final Supplier<DataComponentType<WandOptions.MATCH>> MATCH = DATA_COMPONENT_TYPES.register("match", () ->
            DataComponentType.<WandOptions.MATCH>builder()
                    .persistent(WandOptions.MATCH.CODEC)
                    .networkSynchronized(WandOptions.MATCH.STREAM_CODEC)
                    .build());

    public static final Supplier<DataComponentType<Boolean>> RANDOM = DATA_COMPONENT_TYPES.register("random", () ->
            DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    public static final Supplier<DataComponentType<WandOptions.SHAPE>> SHAPE = DATA_COMPONENT_TYPES.register("shape", () ->
            DataComponentType.<WandOptions.SHAPE>builder()
                    .persistent(WandOptions.SHAPE.CODEC)
                    .networkSynchronized(WandOptions.SHAPE.STREAM_CODEC)
                    .build());

    public static final Supplier<DataComponentType<CompoundTag>> CORES = DATA_COMPONENT_TYPES.register("cores", () ->
            DataComponentType.<CompoundTag>builder()
                    .persistent(CompoundTag.CODEC)
                    .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
                    .build());

    public static final Supplier<DataComponentType<Boolean>> ENERGY_UPGRADE = DATA_COMPONENT_TYPES.register("energy_upgrade", () ->
            DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build());

    public static final Supplier<DataComponentType<Integer>> ENERGY = DATA_COMPONENT_TYPES.register("energy", () ->
            DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    // ── Void Sack ─────────────────────────────────────────────────────────────
    public static final Supplier<DataComponentType<CompoundTag>> VOID_SACK_DATA =
            DATA_COMPONENT_TYPES.register("void_sack_data", () ->
                    DataComponentType.<CompoundTag>builder()
                            .persistent(CompoundTag.CODEC)
                            .networkSynchronized(ByteBufCodecs.COMPOUND_TAG)
                            .build());

    public static final Supplier<DataComponentType<GlobalPos>> BOUND_CHEST = DATA_COMPONENT_TYPES.register("bound_chest", () ->
            DataComponentType.<GlobalPos>builder()
                    .persistent(GlobalPos.CODEC)
                    .networkSynchronized(GlobalPos.STREAM_CODEC)
                    .build());

    /** Blocks per click chosen by the player; 0 means the maximum of the wand. */
    public static final Supplier<DataComponentType<Integer>> BLOCK_LIMIT = DATA_COMPONENT_TYPES.register("block_limit", () ->
            DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.VAR_INT)
                    .build());

    public static void init() {
    }
}
