package nadiendev.constructionwand.containers;

import net.minecraftforge.fml.ModList;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.containers.handlers.HandlerBotania;
import nadiendev.constructionwand.containers.handlers.HandlerDimensionsNet;
import nadiendev.constructionwand.containers.handlers.HandlerLightland;
import nadiendev.constructionwand.containers.handlers.HandlerOccultism;
import nadiendev.constructionwand.containers.handlers.HandlerProjectE;

/** Registers the container handlers that need APIs of optional mods. */
public class ContainerRegistrar
{
    public static void register() {
        ContainerManager manager = ConstructionWand.instance.containerManager;

        register("botania", "Botania", () -> manager.register(new HandlerBotania()));
        // Backpacks also expose a generic item handler, so their handler has to come first
        register("l2backpack", "L2 Backpack", () -> manager.registerFirst(new HandlerLightland()));
        register("beyonddimensions", "Beyond Dimensions", () -> manager.register(new HandlerDimensionsNet()));
        register("occultism", "Occultism", () -> manager.register(new HandlerOccultism()));
        register("projecte", "ProjectE", () -> manager.register(new HandlerProjectE()));
    }

    private static void register(String modId, String name, Runnable registration) {
        if(!ModList.get().isLoaded(modId)) return;

        try {
            registration.run();
            ConstructionWand.LOGGER.info(name + " integration added");
        } catch(Exception | LinkageError e) {
            ConstructionWand.LOGGER.warn("Could not load " + name + " integration: " + e);
        }
    }
}
