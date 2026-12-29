package nadiendev.constructionwand.integrations.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Enables the Config button of Mod Menu. Only Mod Menu loads this class, so the mod does not depend on it. */
public class ConstructionWandModMenu implements ModMenuApi
{
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ScreenConfig::new;
    }
}
