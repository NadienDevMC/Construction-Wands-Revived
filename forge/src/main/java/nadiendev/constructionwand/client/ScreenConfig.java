package nadiendev.constructionwand.client;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraftforge.common.ForgeConfigSpec;
import nadiendev.constructionwand.ConstructionWand;
import nadiendev.constructionwand.basics.ConfigClient;
import nadiendev.constructionwand.basics.ConfigServer;

import java.util.ArrayList;
import java.util.List;

/**
 * Config screen of the Mods menu (Forge 1.20.1 has no automatic one). Edits the numbers and switches of the client
 * config (keys) and, inside a world, of the server config (block limits of every wand and core, durability, undo
 * history...). Lists (similar blocks, tile entity list) are left to the config file.
 */
public class ScreenConfig extends Screen
{
    private final Screen parent;
    private final ForgeConfigSpec clientSpec = (ForgeConfigSpec) ConfigClient.SPEC;
    private final ForgeConfigSpec serverSpec = (ForgeConfigSpec) ConfigServer.SPEC;
    private final List<Setting> clientSettings = new ArrayList<>();
    private final List<Setting> serverSettings = new ArrayList<>();

    private boolean serverTab;
    private ConfigList list;

    public ScreenConfig(Screen parent) {
        super(Component.literal("Construction Wands Revived"));
        this.parent = parent;

        collect(clientSpec, clientSpec.getSpec(), new ArrayList<>(), clientSettings);
        // The server config only exists while a world is loaded
        if(serverSpec.isLoaded()) collect(serverSpec, serverSpec.getSpec(), new ArrayList<>(), serverSettings);
    }

    // ── Settings ──────────────────────────────────────────────────────────────

    private static class Setting
    {
        final ForgeConfigSpec spec;
        final ForgeConfigSpec.ValueSpec valueSpec;
        final ForgeConfigSpec.ConfigValue<Object> value;
        final String header;
        final String label;
        Object pending;
        boolean valid = true;

        @SuppressWarnings("unchecked")
        Setting(ForgeConfigSpec spec, ForgeConfigSpec.ValueSpec valueSpec, ForgeConfigSpec.ConfigValue<?> value,
                String header, String label) {
            this.spec = spec;
            this.valueSpec = valueSpec;
            this.value = (ForgeConfigSpec.ConfigValue<Object>) value;
            this.header = header;
            this.label = label;
            this.pending = value.get();
        }

        boolean isBoolean() {
            return valueSpec.getDefault() instanceof Boolean;
        }

        Tooltip tooltip() {
            String comment = valueSpec.getComment();
            return comment == null || comment.isEmpty() ? null : Tooltip.create(Component.literal(comment));
        }
    }

    private static void collect(ForgeConfigSpec spec, UnmodifiableConfig node, List<String> path, List<Setting> out) {
        for(UnmodifiableConfig.Entry entry : node.entrySet()) {
            List<String> entryPath = new ArrayList<>(path);
            entryPath.add(entry.getKey());
            Object raw = entry.getRawValue();

            if(raw instanceof UnmodifiableConfig child) {
                collect(spec, child, entryPath, out);
            }
            else if(raw instanceof ForgeConfigSpec.ValueSpec valueSpec) {
                Object def = valueSpec.getDefault();
                if(!(def instanceof Integer) && !(def instanceof Boolean)) continue;
                Object configValue = spec.getValues().get(entryPath);
                if(!(configValue instanceof ForgeConfigSpec.ConfigValue<?> cv)) continue;
                String header = String.join(".", path);
                out.add(new Setting(spec, valueSpec, cv, header, entry.getKey()));
            }
        }
    }

    // ── Screen ────────────────────────────────────────────────────────────────

    @Override
    protected void init() {
        list = new ConfigList(minecraft, width, height, 32, height - 36);
        fillList();
        addWidget(list);

        int y = height - 28;
        addRenderableWidget(Button.builder(Component.literal(serverTab ? "Server config" : "Client config"), b -> {
            serverTab = !serverTab;
            rebuildWidgets();
        }).bounds(width / 2 - 155, y, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> {
            save();
            onClose();
        }).bounds(width / 2 - 50, y, 100, 20).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose())
                .bounds(width / 2 + 55, y, 100, 20).build());
    }

    private void fillList() {
        if(serverTab && !serverSpec.isLoaded()) {
            list.add(new HeaderRow("Open a world to edit the server config (block limits of the wands and cores)."));
            return;
        }

        String lastHeader = null;
        for(Setting setting : serverTab ? serverSettings : clientSettings) {
            if(!setting.header.equals(lastHeader)) {
                lastHeader = setting.header;
                if(!lastHeader.isEmpty()) list.add(new HeaderRow(lastHeader));
            }
            list.add(setting.isBoolean() ? new BooleanRow(setting) : new IntRow(setting));
        }
    }

    private void save() {
        List<ForgeConfigSpec> changed = new ArrayList<>();
        applyAll(clientSettings, changed);
        applyAll(serverSettings, changed);

        for(ForgeConfigSpec spec : changed) {
            try {
                spec.save();
            } catch(RuntimeException e) {
                ConstructionWand.LOGGER.error("Could not save the config", e);
            }
        }
    }

    private static void applyAll(List<Setting> settings, List<ForgeConfigSpec> changed) {
        for(Setting setting : settings) {
            if(!setting.valid || setting.pending.equals(setting.value.get())) continue;
            setting.value.set(setting.pending);
            if(!changed.contains(setting.spec)) changed.add(setting.spec);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        list.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, title, width / 2, 12, 0xFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    // ── List ──────────────────────────────────────────────────────────────────

    private static class ConfigList extends ContainerObjectSelectionList<Row>
    {
        ConfigList(Minecraft minecraft, int width, int height, int top, int bottom) {
            super(minecraft, width, height, top, bottom, 24);
        }

        void add(Row row) {
            addEntry(row);
        }

        @Override
        public int getRowWidth() {
            return 300;
        }

        @Override
        protected int getScrollbarPosition() {
            return width / 2 + 160;
        }
    }

    private abstract static class Row extends ContainerObjectSelectionList.Entry<Row>
    {
    }

    private class HeaderRow extends Row
    {
        private final String text;

        HeaderRow(String text) {
            this.text = text;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovering, float partialTick) {
            graphics.drawCenteredString(font, text, left + width / 2, top + 8, 0xFFFF55);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of();
        }
    }

    private abstract class SettingRow extends Row
    {
        final Setting setting;
        AbstractWidget widget;

        SettingRow(Setting setting) {
            this.setting = setting;
        }

        @Override
        public void render(GuiGraphics graphics, int index, int top, int left, int width, int height,
                           int mouseX, int mouseY, boolean hovering, float partialTick) {
            graphics.drawString(font, setting.label, left + 4, top + 6, 0xFFFFFF);
            widget.setX(left + width - 90);
            widget.setY(top + 1);
            widget.render(graphics, mouseX, mouseY, partialTick);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(widget);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(widget);
        }
    }

    private class IntRow extends SettingRow
    {
        IntRow(Setting setting) {
            super(setting);
            EditBox box = new EditBox(font, 0, 0, 86, 20, Component.literal(setting.label));
            box.setFilter(s -> s.matches("\\d{0,10}"));
            box.setValue(String.valueOf(setting.pending));
            box.setResponder(text -> {
                try {
                    int number = Integer.parseInt(text);
                    setting.valid = setting.valueSpec.test(number);
                    if(setting.valid) setting.pending = number;
                } catch(NumberFormatException e) {
                    setting.valid = false;
                }
                box.setTextColor(setting.valid ? 0xE0E0E0 : 0xFF5555);
            });
            box.setTooltip(setting.tooltip());
            widget = box;
        }
    }

    private class BooleanRow extends SettingRow
    {
        BooleanRow(Setting setting) {
            super(setting);
            Button button = Button.builder(label(setting), b -> {
                setting.pending = !(Boolean) setting.pending;
                b.setMessage(label(setting));
            }).bounds(0, 0, 86, 20).build();
            button.setTooltip(setting.tooltip());
            widget = button;
        }

        private static Component label(Setting setting) {
            return (Boolean) setting.pending ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF;
        }
    }
}
