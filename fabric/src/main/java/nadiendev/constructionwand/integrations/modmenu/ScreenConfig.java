package nadiendev.constructionwand.integrations.modmenu;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import nadiendev.constructionwand.basics.ConfigClient;
import nadiendev.constructionwand.basics.ConfigServer;
import nadiendev.constructionwand.platform.FabricConfigSpec;

import java.util.ArrayList;
import java.util.List;

/**
 * Config screen of Mod Menu. Edits the numbers and switches of the client config (keys) and of the server config
 * (block limits of every wand and core, durability, undo history...). Lists (similar blocks, tile entity list) are
 * left to the config file. Only plain widgets are used, so the screen does not depend on the GUI rendering code,
 * which changes a lot between Minecraft versions.
 */
public class ScreenConfig extends Screen
{
    private static final int ROW_HEIGHT = 24;

    private final Screen parent;
    private final FabricConfigSpec clientSpec = (FabricConfigSpec) ConfigClient.SPEC;
    private final FabricConfigSpec serverSpec = (FabricConfigSpec) ConfigServer.SPEC;
    private final List<Setting> clientSettings = new ArrayList<>();
    private final List<Setting> serverSettings = new ArrayList<>();

    private boolean serverTab;
    private int page;

    public ScreenConfig(Screen parent) {
        super(Component.literal("Construction Wands Revived"));
        this.parent = parent;
        collect(clientSpec, clientSettings);
        collect(serverSpec, serverSettings);
    }

    // ── Settings ──────────────────────────────────────────────────────────────

    private static class Setting
    {
        final FabricConfigSpec spec;
        final FabricConfigSpec.Entry entry;
        Object pending;
        boolean valid = true;

        Setting(FabricConfigSpec spec, FabricConfigSpec.Entry entry) {
            this.spec = spec;
            this.entry = entry;
            this.pending = spec.get(entry.id());
        }

        boolean isBoolean() {
            return entry.defaultValue() instanceof Boolean;
        }

        Tooltip tooltip() {
            String comment = String.join("\n", entry.comment()).trim();
            return comment.isEmpty() ? null : Tooltip.create(Component.literal(comment));
        }
    }

    private static void collect(FabricConfigSpec spec, List<Setting> out) {
        for(FabricConfigSpec.Entry entry : spec.entries()) {
            if(entry.defaultValue() instanceof Integer || entry.defaultValue() instanceof Boolean) {
                out.add(new Setting(spec, entry));
            }
        }
    }

    // ── Screen ────────────────────────────────────────────────────────────────

    @Override
    protected void init() {
        List<Setting> settings = serverTab ? serverSettings : clientSettings;
        int perPage = Math.max(1, (height - 90) / ROW_HEIGHT);
        int pages = Math.max(1, (settings.size() + perPage - 1) / perPage);
        page = Math.min(page, pages - 1);

        int left = width / 2 - 150;
        int y = 20;
        for(int i = page * perPage; i < Math.min(settings.size(), (page + 1) * perPage); i++) {
            addSetting(settings.get(i), left, y);
            y += ROW_HEIGHT;
        }

        // Paging
        int pageY = height - 52;
        Button previous = Button.builder(Component.literal("<"), b -> {
            page--;
            rebuildWidgets();
        }).bounds(left, pageY, 40, 20).build();
        previous.active = page > 0;
        addRenderableWidget(previous);

        Button pageLabel = Button.builder(Component.literal("Page " + (page + 1) + " / " + pages), b -> {
        }).bounds(left + 44, pageY, 212, 20).build();
        pageLabel.active = false;
        addRenderableWidget(pageLabel);

        Button next = Button.builder(Component.literal(">"), b -> {
            page++;
            rebuildWidgets();
        }).bounds(left + 260, pageY, 40, 20).build();
        next.active = page < pages - 1;
        addRenderableWidget(next);

        // Tab, accept and cancel
        int bottomY = height - 28;
        addRenderableWidget(Button.builder(Component.literal(serverTab ? "Server config" : "Client config"), b -> {
            serverTab = !serverTab;
            page = 0;
            rebuildWidgets();
        }).bounds(left, bottomY, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
            save();
            onClose();
        }).bounds(left + 100, bottomY, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(left + 200, bottomY, 100, 20).build());
    }

    private void addSetting(Setting setting, int left, int y) {
        String name = setting.entry.section().isEmpty() ? setting.entry.key()
                : setting.entry.section() + "." + setting.entry.key();

        Button label = Button.builder(Component.literal(name), b -> {
        }).bounds(left, y, 200, 20).build();
        label.active = false;
        label.setTooltip(setting.tooltip());
        addRenderableWidget(label);

        if(setting.isBoolean()) {
            Button button = Button.builder(booleanLabel(setting), b -> {
                setting.pending = !(Boolean) setting.pending;
                b.setMessage(booleanLabel(setting));
            }).bounds(left + 204, y, 96, 20).build();
            button.setTooltip(setting.tooltip());
            addRenderableWidget(button);
        }
        else {
            EditBox box = new EditBox(font, left + 204, y, 96, 20, Component.literal(name));
            box.setValue(String.valueOf(setting.pending));
            box.setResponder(text -> {
                try {
                    int number = Integer.parseInt(text);
                    setting.valid = setting.entry.validator().test(number);
                    if(setting.valid) setting.pending = number;
                } catch(NumberFormatException e) {
                    setting.valid = false;
                }
                box.setTextColor(setting.valid ? 0xE0E0E0 : 0xFF5555);
            });
            box.setTooltip(setting.tooltip());
            addRenderableWidget(box);
        }
    }

    private static Component booleanLabel(Setting setting) {
        return (Boolean) setting.pending ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
    }

    private void save() {
        applyAll(clientSettings);
        applyAll(serverSettings);
        clientSpec.save();
        serverSpec.save();
    }

    private static void applyAll(List<Setting> settings) {
        for(Setting setting : settings) {
            if(setting.valid) setting.spec.set(setting.entry.id(), setting.pending);
        }
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}
