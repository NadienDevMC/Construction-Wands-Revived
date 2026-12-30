package nadiendev.constructionwand.containers;

import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.containers.handlers.HandlerBotania;
import nadiendev.constructionwand.containers.handlers.HandlerSophisticatedBackpack;
import nadiendev.constructionwand.containers.handlers.HandlerPortableCell;
import nadiendev.constructionwand.containers.handlers.HandlerWirelessTerminal;
import nadiendev.constructionwand.containers.handlers.HandlerWirelessTerminalAE2WTLib;
import net.neoforged.fml.ModList;

/** Registers the container handlers of optional NeoForge-only mods. Vanilla and generic ones live in common. */
public class ContainerRegistrar
{
    public static void register() {
        registerBotania();
        registerBeyondDimensions();
        registerOccultism();
        registerTomsStorage();

        registerSophisticatedBackpacks();
        registerAppliedEnergistics();
    }

    private static void registerBotania() {
        try {
            if (ModList.get().isLoaded("botania")) {
                ConstructionWand.instance.containerManager.register(new HandlerBotania());
                ConstructionWand.LOGGER.info("Botania integration added");
            }
        } catch (Exception | LinkageError e) {
            ConstructionWand.LOGGER.warn("Could not load Botania integration: " + e);
        }
    }

    private static void registerSophisticatedBackpacks() {
        try {
            boolean loaded = ModList.get().isLoaded("sophisticatedbackpacks");
            if (loaded) {
                ConstructionWand.instance.containerManager.register(new HandlerSophisticatedBackpack());
                ConstructionWand.LOGGER.info("Sophisticated BackPack integration added");
            }
        } catch (Exception e) {
            ConstructionWand.LOGGER.warn("Could not load Sophisticated Backpacks integration: " + e.getMessage());
        }
    }

    private static void registerAppliedEnergistics() {
        try {
            boolean loaded = ModList.get().isLoaded("ae2");
            if (loaded) {
                ConstructionWand.instance.containerManager.register(new HandlerPortableCell());
                ConstructionWand.instance.containerManager.register(new HandlerWirelessTerminal());
                ConstructionWand.LOGGER.info("Applied Energistics 2 integration added");
            }
        } catch (Exception e) {
            ConstructionWand.LOGGER.warn("Could not load Applied Energistics 2 integration: " + e.getMessage());
        }

        try {
            boolean loaded = ModList.get().isLoaded("ae2wtlib");
            if (loaded) {
                ConstructionWand.instance.containerManager.register(new HandlerWirelessTerminalAE2WTLib());
                ConstructionWand.LOGGER.info("AE2 Wireless Terminals integration added");
            }
        } catch (Exception e) {
            ConstructionWand.LOGGER.warn("Could not load AE2 Wireless Terminals integration: " + e.getMessage());
        }
    }

    private static void registerBeyondDimensions() {
        try {
            if (ModList.get().isLoaded("beyonddimensions")) {
                ConstructionWand.instance.containerManager.register(
                        new nadiendev.constructionwand.containers.handlers.HandlerDimensionsNet());
                ConstructionWand.LOGGER.info("Beyond Dimensions integration added");
            }
        } catch (Exception | LinkageError e) {
            ConstructionWand.LOGGER.warn("Could not load Beyond Dimensions integration: " + e);
        }
    }

    private static void registerOccultism() {
        try {
            if (ModList.get().isLoaded("occultism")) {
                ConstructionWand.instance.containerManager.register(
                        new nadiendev.constructionwand.containers.handlers.HandlerOccultism());
                ConstructionWand.LOGGER.info("Occultism integration added");
            }
        } catch (Exception | LinkageError e) {
            ConstructionWand.LOGGER.warn("Could not load Occultism integration: " + e);
        }
    }

    private static void registerTomsStorage() {
        try {
            if (ModList.get().isLoaded("toms_storage")) {
                ConstructionWand.instance.containerManager.register(
                        new nadiendev.constructionwand.containers.handlers.HandlerAdvWirelessTerminal());
                ConstructionWand.LOGGER.info("Tom's Simple Storage integration added");
            }
        } catch (Exception | LinkageError e) {
            ConstructionWand.LOGGER.warn("Could not load Tom's Simple Storage integration: " + e);
        }
    }
}
