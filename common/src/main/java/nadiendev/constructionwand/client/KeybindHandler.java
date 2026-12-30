package nadiendev.constructionwand.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.basics.WandUtil;
import nadiendev.constructionwand.items.containeritems.ItemVoidSack;
import nadiendev.constructionwand.network.ModMessages;
import nadiendev.constructionwand.network.PacketExchangeSelect;
import nadiendev.constructionwand.network.PacketToggleVoidSackActive;
import nadiendev.constructionwand.network.PacketWandRedo;
import nadiendev.constructionwand.network.PacketWandUndo;

public class KeybindHandler
{
    public static final KeyMapping KEY_VOID_SACK_TOGGLE = key("void_sack_toggle", InputConstants.KEY_M);

    /** Picks the looked at block as the replacement of the Exchange core. */
    public static final KeyMapping KEY_EXCHANGE_SELECT = key("exchange_select", InputConstants.KEY_NUMPAD7);

    public static final KeyMapping KEY_WAND_UNDO = key("wand_undo", InputConstants.KEY_K);

    public static final KeyMapping KEY_WAND_REDO = key("wand_redo", InputConstants.KEY_J);

    /** Held down to open the radial core selector of the wand. */
    public static final KeyMapping KEY_WHEEL = key("wheel", InputConstants.KEY_R);

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key." + ConstructionWand.MODID + "." + name, InputConstants.Type.KEYSYM, code,
                "key.categories." + ConstructionWand.MODID);
    }

    /** Called by the loaders whenever keyboard input is processed (or every client tick). */
    public static void onKey() {
        Player player = Minecraft.getInstance().player;
        if(player == null) return;

        if(KEY_VOID_SACK_TOGGLE.consumeClick()) {
            for(InteractionHand hand : InteractionHand.values()) {
                ItemStack stack = player.getItemInHand(hand);
                if(stack.getItem() instanceof ItemVoidSack) {
                    PacketToggleVoidSackActive.send(hand);
                    break;
                }
            }
        }

        if(KEY_WHEEL.consumeClick() && Minecraft.getInstance().screen == null) {
            ItemStack wand = WandUtil.holdingWand(player);
            if(wand != null) Minecraft.getInstance().setScreen(new ScreenCoreWheel(wand));
        }

        if(KEY_EXCHANGE_SELECT.consumeClick()) {
            if(WandUtil.holdingWand(player) != null) {
                ModMessages.sendToServer(new PacketExchangeSelect());
            }
        }

        if(KEY_WAND_UNDO.consumeClick()) {
            if(WandUtil.holdingWand(player) != null) {
                ModMessages.sendToServer(new PacketWandUndo());
            }
        }

        if(KEY_WAND_REDO.consumeClick()) {
            if(WandUtil.holdingWand(player) != null) {
                ModMessages.sendToServer(new PacketWandRedo());
            }
        }
    }
}
