package nadiendev.constructionwand.items.core;

import net.minecraft.resources.ResourceLocation;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.api.IWandAction;
import nadiendev.constructionwand.wand.action.ActionBlueprint;

public class ItemCoreBlueprint extends ItemCore
{
    public ItemCoreBlueprint(Properties properties) {
        super(properties);
    }

    @Override
    public int getColor() {
        return 0x3A8DFF;
    }

    @Override
    public IWandAction getWandAction() {
        return new ActionBlueprint();
    }

    @Override
    public ResourceLocation getRegistryName() {
        return ConstructionWand.loc("core_blueprint");
    }
}
