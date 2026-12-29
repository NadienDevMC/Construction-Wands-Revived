package nadiendev.constructionwand.client;

import nadiendev.constructionwand.ConstructionWand;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/**
 * Client-only entry point: enables the Config button of the Mods screen. The screen edits the client config
 * (keys) and, inside a world, the server config (block limits of every wand and core, durability, undo history...).
 */
@Mod(value = ConstructionWand.MODID, dist = Dist.CLIENT)
public class ConstructionWandNeoForgeClient {

    public ConstructionWandNeoForgeClient(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
    }
}
