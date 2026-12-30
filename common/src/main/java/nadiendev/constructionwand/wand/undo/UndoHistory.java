package nadiendev.constructionwand.wand.undo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import nadiendev.constructionwand.basics.ConfigServer;
import nadiendev.constructionwand.basics.option.WandOptions;
import nadiendev.constructionwand.items.wand.ItemWand;
import nadiendev.constructionwand.wand.WandJob;
import nadiendev.constructionwand.wand.supplier.SupplierInventory;
import nadiendev.constructionwand.network.ModMessages;
import nadiendev.constructionwand.network.PacketUndoBlocks;

import javax.annotation.Nullable;
import java.util.*;
import java.util.stream.Collectors;

public class UndoHistory
{
    private final HashMap<UUID, PlayerEntry> history;

    public UndoHistory() {
        history = new HashMap<>();
    }

    private PlayerEntry getEntryFromPlayer(Player player) {
        return history.computeIfAbsent(player.getUUID(), k -> new PlayerEntry());
    }

    public void add(Player player, Level world, List<ISnapshot> placeSnapshots, BlockHitResult hit) {
        PlayerEntry playerEntry = getEntryFromPlayer(player);
        LinkedList<HistoryEntry> list = playerEntry.entries;
        list.add(new HistoryEntry(placeSnapshots, world, hit));
        while(list.size() > ConfigServer.UNDO_HISTORY.get()) list.removeFirst();
        // A new action starts a new line of history: what was undone can no longer be redone
        playerEntry.redoEntries.clear();
    }

    public void removePlayer(Player player) {
        history.remove(player.getUUID());
    }

    public void updateClient(Player player, boolean ctrlDown) {
        Level world = player.level();
        if(world.isClientSide()) return;

        // Set state of CTRL key
        PlayerEntry playerEntry = getEntryFromPlayer(player);
        playerEntry.undoActive = ctrlDown;

        LinkedList<HistoryEntry> historyEntries = playerEntry.entries;
        Set<BlockPos> positions;

        // Send block positions of most recent entry to client
        if(historyEntries.isEmpty()) positions = Collections.emptySet();
        else {
            HistoryEntry entry = historyEntries.getLast();

            if(entry == null || !entry.world.equals(world)) positions = Collections.emptySet();
            else positions = entry.getBlockPositions();
        }

        PacketUndoBlocks packet = new PacketUndoBlocks(positions);
        ModMessages.sendToPlayer(packet, (ServerPlayer) player);
    }

    public boolean isUndoActive(Player player) {
        return getEntryFromPlayer(player).undoActive;
    }

    /**
     * Deshace la última operación de la varita sin requerir apuntar a un bloque.
     * Usado por la tecla K (PacketWandUndo).
     */
    public boolean undoLast(Player player, Level world) {
        PlayerEntry playerEntry = getEntryFromPlayer(player);
        LinkedList<HistoryEntry> historyEntries = playerEntry.entries;
        if (historyEntries.isEmpty()) return false;

        HistoryEntry entry = historyEntries.getLast();
        if (!entry.world.equals(world)) return false;

        if (entry.undo(player)) {
            historyEntries.remove(entry);
            playerEntry.pushRedo(entry);
            updateClient(player, playerEntry.undoActive);
            return true;
        }
        return false;
    }

    /**
     * Rehace la última operación deshecha. Solo las operaciones de colocación se pueden rehacer: cada bloque se
     * vuelve a colocar y su objeto se toma otra vez del inventario, así que no se puede usar para duplicar.
     */
    public boolean redoLast(Player player, Level world, ItemStack wand) {
        PlayerEntry playerEntry = getEntryFromPlayer(player);
        if(playerEntry.redoEntries.isEmpty()) return false;

        HistoryEntry entry = playerEntry.redoEntries.getLast();
        if(!entry.world.equals(world)) return false;
        playerEntry.redoEntries.removeLast();

        if(!entry.canRedo()) return false;

        ArrayList<ISnapshot> executed = new ArrayList<>();
        WandOptions options = new WandOptions(wand);
        SupplierInventory supplier = new SupplierInventory(player, options);
        supplier.getSupply(null);

        for(ISnapshot snapshot : entry.placeSnapshots) {
            if(wand.isEmpty() || ((ItemWand) wand.getItem()).remainingDurability(wand) == 0) break;
            if(!snapshot.execute(world, player, entry.hit)) continue;

            if(player.isCreative()) {
                executed.add(snapshot);
            }
            else if(supplier.takeItemStack(snapshot.getRequiredItems()) == 0) {
                executed.add(snapshot);
                WandJob.payBlock(player, wand);
            }
            else {
                snapshot.forceRestore(world);
            }
        }
        if(executed.isEmpty()) return false;

        // The redone blocks are the newest operation again, so they can be undone once more
        LinkedList<HistoryEntry> list = playerEntry.entries;
        list.add(new HistoryEntry(executed, world, entry.hit));
        while(list.size() > ConfigServer.UNDO_HISTORY.get()) list.removeFirst();

        SoundEvent sound = SoundEvents.CHORUS_FRUIT_TELEPORT;
        world.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, 1.2F);
        updateClient(player, playerEntry.undoActive);
        return true;
    }

    public boolean undo(Player player, Level world, BlockPos pos) {
        // If CTRL key is not pressed, return
        PlayerEntry playerEntry = getEntryFromPlayer(player);
        if(!playerEntry.undoActive) return false;

        // Get the most recent entry for undo
        LinkedList<HistoryEntry> historyEntries = playerEntry.entries;
        if(historyEntries.isEmpty()) return false;
        HistoryEntry entry = historyEntries.getLast();

        // Player has to be in the same world and near the blocks
        if(!entry.world.equals(world) || !entry.withinRange(pos)) return false;

        if(entry.undo(player)) {
            historyEntries.remove(entry);
            playerEntry.pushRedo(entry);
            updateClient(player, true);
            return true;
        }
        return false;
    }

    /**
     * Bloque seleccionado por el jugador con Shift + Click derecho usando el
     * Exchange core. Es el bloque que se usará para reemplazar el/los bloque(s)
     * objetivo en el próximo click normal (sin sneak).
     */
    @Nullable
    public BlockItem getExchangeSelection(Player player) {
        return getEntryFromPlayer(player).exchangeSelection;
    }

    public void setExchangeSelection(Player player, @Nullable BlockItem item) {
        getEntryFromPlayer(player).exchangeSelection = item;
    }

    /** First corner chosen with the Blueprint core, kept until the shape is built or the player leaves. */
    @Nullable
    public GlobalPos getBlueprintCorner(Player player) {
        return getEntryFromPlayer(player).blueprintCorner;
    }

    public void setBlueprintCorner(Player player, @Nullable GlobalPos corner) {
        getEntryFromPlayer(player).blueprintCorner = corner;
    }

    private static class PlayerEntry
    {
        public final LinkedList<HistoryEntry> entries;
        public final LinkedList<HistoryEntry> redoEntries = new LinkedList<>();
        public boolean undoActive;
        @Nullable
        public BlockItem exchangeSelection;
        @Nullable
        public GlobalPos blueprintCorner;

        public void pushRedo(HistoryEntry entry) {
            redoEntries.add(entry);
            while(redoEntries.size() > ConfigServer.UNDO_HISTORY.get()) redoEntries.removeFirst();
        }

        public PlayerEntry() {
            entries = new LinkedList<>();
            undoActive = false;
            exchangeSelection = null;
        }
    }

    private static class HistoryEntry
    {
        public final List<ISnapshot> placeSnapshots;
        public final Level world;
        public final BlockHitResult hit;

        public HistoryEntry(List<ISnapshot> placeSnapshots, Level world, BlockHitResult hit) {
            this.placeSnapshots = placeSnapshots;
            this.world = world;
            this.hit = hit;
        }

        public boolean canRedo() {
            for(ISnapshot snapshot : placeSnapshots) {
                if(!(snapshot instanceof PlaceSnapshot)) return false;
            }
            return !placeSnapshots.isEmpty();
        }

        public Set<BlockPos> getBlockPositions() {
            return placeSnapshots.stream().map(ISnapshot::getPos).collect(Collectors.toSet());
        }

        public boolean withinRange(BlockPos pos) {
            Set<BlockPos> positions = getBlockPositions();

            if(positions.contains(pos)) return true;

            for(BlockPos p : positions) {
                if(pos.closerThan(p, 3)) return true;
            }
            return false;
        }

        public boolean undo(Player player) {
            // Check first if all snapshots can be restored
            for(ISnapshot snapshot : placeSnapshots) {
                if(!snapshot.canRestore(world, player)) return false;
            }
            for(ISnapshot snapshot : placeSnapshots) {
                if(snapshot.restore(world, player) && !player.isCreative()) {
                    ItemStack stack = snapshot.getRequiredItems();

                    if(!player.getInventory().add(stack)) {
                        player.drop(stack, false, net.minecraft.util.Prediction.SERVER_ONLY);
                    }
                }
            }
            player.getInventory().setChanged();

            // Play teleport sound
            SoundEvent sound = SoundEvents.CHORUS_FRUIT_TELEPORT;
            world.playSound(null, player.blockPosition(), sound, SoundSource.PLAYERS, 1.0F, 1.0F);

            return true;
        }
    }
}