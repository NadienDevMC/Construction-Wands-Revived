package nadiendev.constructionwand.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import nadiendev.constructionwand.api.IWandCore;
import nadiendev.constructionwand.basics.option.WandOptions;
import nadiendev.constructionwand.network.ModMessages;
import nadiendev.constructionwand.network.PacketWandOption;

import javax.annotation.Nonnull;
import java.util.List;

/**
 * Radial core selector. It stays open while the wheel key is held: point at a core and release the key.
 */
public class ScreenCoreWheel extends Screen {
    private static final int RADIUS = 60;
    private static final int DEAD_ZONE = 16;
    private static final int SLOT_HALF = 14;

    private final ItemStack wand;
    private final WandOptions wandOptions;
    private final List<IWandCore> cores;
    private int hovered = -1;

    public ScreenCoreWheel(ItemStack wand) {
        super(Component.translatable("constructionwand.screen.wheel"));
        this.wand = wand;
        wandOptions = new WandOptions(wand);
        cores = wandOptions.cores.getUpgrades();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** The wheel only dims the world; the vanilla background would blur it. */
    @Override
    public void renderBackground(@Nonnull GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTicks) {
    }

    @Override
    public void render(@Nonnull GuiGraphics guiGraphics,int mouseX, int mouseY, float partialTicks) {
        int centerX = width / 2;
        int centerY = height / 2;
        hovered = sectorAt(mouseX - centerX, mouseY - centerY);

        guiGraphics.fill(0, 0, width, height, 0x60000000);

        IWandCore active = wandOptions.cores.get();
        for (int i = 0; i < cores.size(); i++) {
            IWandCore core = cores.get(i);
            double angle = Math.PI * 2 * i / cores.size() - Math.PI / 2;
            int x = centerX + (int) Math.round(Math.cos(angle) * RADIUS);
            int y = centerY + (int) Math.round(Math.sin(angle) * RADIUS);

            int background = i == hovered ? 0xC0FFFFFF : core == active ? 0xC040A040 : 0xA0202020;
            guiGraphics.fill(x - SLOT_HALF, y - SLOT_HALF, x + SLOT_HALF, y + SLOT_HALF, background);
            // The default core has no item of its own, so the wand stands for it
            guiGraphics.renderItem(core instanceof Item item ? new ItemStack(item) : wand, x - 8, y - 8);
        }

        IWandCore shown = hovered >= 0 ? cores.get(hovered) : active;
        String key = wandOptions.cores.getKeyTranslation() + "." + shown.getRegistryName();
        guiGraphics.drawCenteredString(font, Component.translatable(key), centerX, centerY + RADIUS + SLOT_HALF + 8, 0xFFFFFFFF);
    }

    /** Index of the core the mouse points at, or -1 near the center. */
    private int sectorAt(double dx, double dy) {
        if (cores.isEmpty() || dx * dx + dy * dy < DEAD_ZONE * DEAD_ZONE) return -1;
        double step = Math.PI * 2 / cores.size();
        // 0 is straight up, growing clockwise like the slots
        double angle = Math.atan2(dy, dx) + Math.PI / 2 + step / 2;
        angle = (angle % (Math.PI * 2) + Math.PI * 2) % (Math.PI * 2);
        return Math.min((int) (angle / step), cores.size() - 1);
    }

    private void selectAndClose() {
        if (hovered >= 0 && cores.get(hovered) != wandOptions.cores.get()) {
            wandOptions.cores.set(cores.get(hovered));
            ModMessages.sendToServer(new PacketWandOption(wandOptions.cores, true));
        }
        onClose();
    }

    // The release event is lost when the key is let go before the screen opens, so the key is also polled
    @Override
    public void tick() {
        InputConstants.Key bound = InputConstants.getKey(KeybindHandler.KEY_WHEEL.saveString());
        if (bound.getValue() == InputConstants.UNKNOWN.getValue()) return;

        long window = minecraft.getWindow().getWindow();
        boolean down;
        if (bound.getType() == InputConstants.Type.MOUSE)
            down = GLFW.glfwGetMouseButton(window, bound.getValue()) == GLFW.GLFW_PRESS;
        else if (bound.getType() == InputConstants.Type.KEYSYM)
            down = InputConstants.isKeyDown(window, bound.getValue());
        else return;

        if (!down) selectAndClose();
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (KeybindHandler.KEY_WHEEL.matches(keyCode, scanCode)) {
            selectAndClose();
            return true;
        }
        return super.keyReleased(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT || KeybindHandler.KEY_WHEEL.matchesMouse(button)) {
            selectAndClose();
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }
}
