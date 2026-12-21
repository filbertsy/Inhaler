package org.inhaler;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.inhaler.config.ConfigManager;

import java.util.ArrayList;
import java.util.List;

public final class InhalerScreen extends Screen {
    private static final int PANEL_WIDTH = 430;
    private static final int PANEL_HEIGHT = 270;
    private static final int SIDEBAR_WIDTH = 112;
    private static final int ROW_HEIGHT = 43;

    private final List<Category> categories = new ArrayList<>();
    private int selectedCategory;
    private int panelX;
    private int panelY;
    private boolean dragging;
    private double dragOffsetX;
    private double dragOffsetY;

    public InhalerScreen() {
        super(Text.literal("Inhaler"));
        categories.add(new Category("Combat", "Aim Assist", "Velocity", "Hit Select"));
        categories.add(new Category("Render", "ESP", "Nametags", "HUD"));
        categories.add(new Category("Movement", "Sprint", "Speed", "Inventory Move"));
        categories.add(new Category("Player", "No Fall", "Auto Tool", "Fast Place"));
        categories.add(new Category("World", "Scaffold", "Bed Nuker", "Chest Stealer"));
        categories.add(new Category("Misc", "Timer", "Staff Detector", "Notifications"));
        categories.add(new Category("Settings", "GUI", "Profiles", "Theme"));
    }

    @Override
    protected void init() {
        panelX = (width - PANEL_WIDTH) / 2;
        panelY = (height - PANEL_HEIGHT) / 2;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        int right = panelX + PANEL_WIDTH;
        int bottom = panelY + PANEL_HEIGHT;
        context.fill(panelX, panelY, right, bottom, 0xF0181A20);
        context.fill(panelX, panelY, right, panelY + 31, 0xFF20232B);
        context.fill(panelX, panelY + 31, panelX + SIDEBAR_WIDTH, bottom, 0xFF17191F);
        context.fill(panelX + SIDEBAR_WIDTH, panelY + 31, panelX + SIDEBAR_WIDTH + 1, bottom, 0xFF30343D);

        context.drawTextWithShadow(textRenderer, "INHALER", panelX + 12, panelY + 11, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, "1.21.4", right - 48, panelY + 11, 0xFF9298A5);

        for (int i = 0; i < categories.size(); i++) {
            int y = panelY + 43 + i * 29;
            boolean selected = i == selectedCategory;
            if (selected) {
                context.fill(panelX + 7, y - 5, panelX + SIDEBAR_WIDTH - 7, y + 18, 0xFF343B4A);
                context.fill(panelX + 7, y - 5, panelX + 9, y + 18, 0xFF7C9DFF);
            }
            context.drawTextWithShadow(textRenderer, categories.get(i).name,
                    panelX + 17, y + 2, selected ? 0xFFFFFFFF : 0xFF9DA3AF);
        }

        Category category = categories.get(selectedCategory);
        context.drawTextWithShadow(textRenderer, category.name,
                panelX + SIDEBAR_WIDTH + 15, panelY + 45, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, "Modules",
                panelX + SIDEBAR_WIDTH + 15, panelY + 57, 0xFF858D9A);

        int startX = panelX + SIDEBAR_WIDTH + 15;
        int startY = panelY + 75;
        int cardWidth = PANEL_WIDTH - SIDEBAR_WIDTH - 30;
        for (int i = 0; i < category.modules.size(); i++) {
            ModuleEntry module = category.modules.get(i);
            int y = startY + i * ROW_HEIGHT;
            boolean hovered = mouseX >= startX && mouseX <= startX + cardWidth
                    && mouseY >= y && mouseY <= y + 34;
            context.fill(startX, y, startX + cardWidth, y + 34,
                    hovered ? 0xFF303641 : 0xFF242831);
            context.drawTextWithShadow(textRenderer, module.name, startX + 10, y + 7, 0xFFE7EAF0);
            context.fill(startX + cardWidth - 38, y + 8, startX + cardWidth - 10, y + 25,
                    module.enabled ? 0xFF315D4B : 0xFF414650);
            context.drawTextWithShadow(textRenderer, module.enabled ? "ON" : "OFF",
                    startX + cardWidth - 33, y + 12,
                    module.enabled ? 0xFFB8F0CE : 0xFFB3B8C2);
        }

        context.drawTextWithShadow(textRenderer, "Right Shift  •  Close GUI",
                panelX + SIDEBAR_WIDTH + 15, bottom - 17, 0xFF747B88);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        if (mouseY >= panelY && mouseY <= panelY + 31
                && mouseX >= panelX && mouseX <= panelX + PANEL_WIDTH) {
            dragging = true;
            dragOffsetX = mouseX - panelX;
            dragOffsetY = mouseY - panelY;
            return true;
        }

        if (mouseX >= panelX + 7 && mouseX <= panelX + SIDEBAR_WIDTH - 7
                && mouseY >= panelY + 38 && mouseY < panelY + 38 + categories.size() * 29) {
            int index = (int) ((mouseY - (panelY + 38)) / 29);
            if (index >= 0 && index < categories.size()) selectedCategory = index;
            return true;
        }

        Category category = categories.get(selectedCategory);
        int startX = panelX + SIDEBAR_WIDTH + 15;
        int startY = panelY + 75;
        int cardWidth = PANEL_WIDTH - SIDEBAR_WIDTH - 30;
        if (mouseX >= startX && mouseX <= startX + cardWidth
                && mouseY >= startY && mouseY < startY + category.modules.size() * ROW_HEIGHT) {
            int index = (int) ((mouseY - startY) / ROW_HEIGHT);
            if (index >= 0 && index < category.modules.size()) {
                ModuleEntry module = category.modules.get(index);
                module.enabled = !module.enabled;
                ConfigManager.setEnabled(module.id, module.enabled);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (dragging && button == 0) {
            panelX = (int) (mouseX - dragOffsetX);
            panelY = (int) (mouseY - dragOffsetY);
            panelX = Math.max(0, Math.min(width - PANEL_WIDTH, panelX));
            panelY = Math.max(0, Math.min(height - PANEL_HEIGHT, panelY));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) dragging = false;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static final class Category {
        private final String name;
        private final List<ModuleEntry> modules = new ArrayList<>();

        private Category(String name, String... moduleNames) {
            this.name = name;
            for (String moduleName : moduleNames) modules.add(new ModuleEntry(name, moduleName));
        }
    }

    private static final class ModuleEntry {
        private final String name;
        private final String id;
        private boolean enabled;

        private ModuleEntry(String category, String name) {
            this.name = name;
            this.id = (category + "." + name).toLowerCase().replace(' ', '_');
            this.enabled = ConfigManager.isEnabled(id);
        }
    }
}
