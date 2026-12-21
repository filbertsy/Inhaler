package org.inhaler;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.inhaler.module.ModuleManager;
import org.inhaler.module.ModuleManager.Module;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Floating-window ClickGUI based on Inhaler's original category and module layout. */
public final class InhalerScreen extends Screen {
    private static final int WINDOW_WIDTH = 220;
    private static final int HEADER_HEIGHT = 41;
    private static final int ROW_HEIGHT = 30;
    private static final int PANEL = 0xF01A191A;
    private static final int HOVER = 0xFF29282A;
    private static final int TEXT = 0xFFC8C8C8;
    private static final int MUTED = 0xFF858285;
    private static final int ACCENT = 0xFF058669;
    private static final int BORDER = 0x66555555;

    private final List<CategoryWindow> categories = new ArrayList<>();
    private int draggingIndex = -1;
    private double dragOffsetX;
    private double dragOffsetY;
    private String searchText = "";
    private boolean searchFocused;
    private Module selectedModule;

    public InhalerScreen() {
        super(Text.literal("Inhaler"));
        add("Combat", "C");
        add("Blatant", "B");
        add("Render", "R");
        add("Utility", "U");
        add("World", "W");
        add("Inventory", "I");
    }

    private void add(String name, String icon) {
        categories.add(new CategoryWindow(name, icon));
    }

    @Override
    protected void init() {
        int gap = 12;
        int columns = Math.max(1, Math.min(3, (width - 24 + gap) / (WINDOW_WIDTH + gap)));
        int startX = Math.max(12, (width - (columns * WINDOW_WIDTH + (columns - 1) * gap)) / 2);
        for (int i = 0; i < categories.size(); i++) {
            CategoryWindow category = categories.get(i);
            if (!category.positioned) {
                category.x = startX + (i % columns) * (WINDOW_WIDTH + gap);
                category.y = 62 + (i / columns) * 210;
                category.positioned = true;
            }
            clamp(category);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x55000000);
        context.drawTextWithShadow(textRenderer, "INHALER", 12, 12, 0xFFE6E6E6);
        context.drawTextWithShadow(textRenderer, "V4  •  FABRIC 1.21.4", 12, 27, MUTED);

        int searchX = Math.max(8, width - 230);
        drawPanel(context, searchX, 12, 218, 30, mouseX, mouseY);
        context.drawTextWithShadow(textRenderer, "⌕", searchX + 9, 20, MUTED);
        String label = searchText.isEmpty() && !searchFocused
                ? "Search modules" : searchText + (searchFocused ? "_" : "");
        context.drawTextWithShadow(textRenderer, label, searchX + 28, 21,
                searchText.isEmpty() && !searchFocused ? MUTED : TEXT);

        String filter = searchText.toLowerCase(Locale.ROOT);
        for (CategoryWindow category : categories) {
            List<Module> visible = visibleModules(category.name, filter);
            if (filter.isEmpty() || !visible.isEmpty()
                    || category.name.toLowerCase(Locale.ROOT).contains(filter)) {
                renderCategory(context, category, visible, mouseX, mouseY);
            }
        }
        if (selectedModule != null) renderSettings(context, mouseX, mouseY);

        context.drawTextWithShadow(textRenderer, "RIGHT SHIFT  •  CLOSE",
                12, height - 18, 0xFF777777);
        super.render(context, mouseX, mouseY, delta);
    }

    private List<Module> visibleModules(String category, String filter) {
        return ModuleManager.inCategory(category).stream()
                .filter(module -> filter.isEmpty()
                        || module.name().toLowerCase(Locale.ROOT).contains(filter)
                        || module.description().toLowerCase(Locale.ROOT).contains(filter))
                .toList();
    }

    private void renderCategory(DrawContext context, CategoryWindow category,
                                List<Module> modules, int mouseX, int mouseY) {
        int panelHeight = category.expanded
                ? HEADER_HEIGHT + Math.max(1, modules.size()) * ROW_HEIGHT + 1
                : HEADER_HEIGHT;
        drawPanel(context, category.x, category.y, WINDOW_WIDTH, panelHeight, mouseX, mouseY);

        context.fill(category.x + 10, category.y + 10, category.x + 30, category.y + 30, 0xFF29282A);
        context.drawCenteredTextWithShadow(textRenderer, category.icon,
                category.x + 20, category.y + 16, TEXT);
        context.drawTextWithShadow(textRenderer, category.name,
                category.x + 39, category.y + 15, TEXT);

        context.drawTextWithShadow(textRenderer, category.pinned ? "◆" : "◇",
                category.x + WINDOW_WIDTH - 53, category.y + 15,
                category.pinned ? ACCENT : MUTED);
        context.drawCenteredTextWithShadow(textRenderer, category.expanded ? "⌃" : "⋮",
                category.x + WINDOW_WIDTH - 17, category.y + 15, MUTED);

        if (!category.expanded) return;
        context.fill(category.x + 1, category.y + HEADER_HEIGHT,
                category.x + WINDOW_WIDTH - 1, category.y + HEADER_HEIGHT + 1, BORDER);

        if (modules.isEmpty()) {
            context.drawTextWithShadow(textRenderer, "No modules registered",
                    category.x + 12, category.y + HEADER_HEIGHT + 11, MUTED);
            return;
        }

        int y = category.y + HEADER_HEIGHT + 1;
        for (Module module : modules) {
            boolean hovered = mouseX >= category.x && mouseX <= category.x + WINDOW_WIDTH
                    && mouseY >= y && mouseY < y + ROW_HEIGHT;
            if (hovered || module == selectedModule) {
                context.fill(category.x + 1, y, category.x + WINDOW_WIDTH - 1,
                        y + ROW_HEIGHT, module == selectedModule ? 0xFF303033 : HOVER);
            }
            context.drawText(textRenderer, module.name(), category.x + 12, y + 10,
                    module.enabled() ? 0xFFFFFFFF : TEXT, false);

            int toggleX = category.x + WINDOW_WIDTH - 34;
            int toggleY = y + 9;
            context.fill(toggleX, toggleY, toggleX + 22, toggleY + 12,
                    module.enabled() ? ACCENT : 0xFF454347);
            int knobX = module.enabled() ? toggleX + 12 : toggleX + 2;
            context.fill(knobX, toggleY + 2, knobX + 8, toggleY + 10, 0xFFE8E8E8);
            context.drawTextWithShadow(textRenderer, "⋯", toggleX - 20, y + 8, MUTED);
            y += ROW_HEIGHT;
        }
    }

    private void renderSettings(DrawContext context, int mouseX, int mouseY) {
        int x = Math.min(Math.max(8, width - 236), Math.max(8, width - 236));
        int y = 54;
        int w = 224;
        int h = 146;
        drawPanel(context, x, y, w, h, mouseX, mouseY);
        context.drawTextWithShadow(textRenderer, selectedModule.name(), x + 12, y + 12, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, "MODULE SETTINGS", x + 12, y + 28, MUTED);
        context.drawTextWithShadow(textRenderer, selectedModule.description(), x + 12, y + 53,
                TEXT);
        context.drawTextWithShadow(textRenderer, "Status:", x + 12, y + 83, MUTED);
        context.drawTextWithShadow(textRenderer, selectedModule.enabled() ? "Enabled" : "Disabled",
                x + 58, y + 83, selectedModule.enabled() ? ACCENT : TEXT);
        context.fill(x + 12, y + 108, x + w - 12, y + 109, BORDER);
        context.drawTextWithShadow(textRenderer, "LEFT CLICK  Toggle", x + 12, y + 119, MUTED);
        context.drawTextWithShadow(textRenderer, "ESC  Close panel", x + 12, y + 132, MUTED);
        context.drawTextWithShadow(textRenderer, "×", x + w - 19, y + 10, TEXT);
    }

    private void drawPanel(DrawContext context, int x, int y, int w, int h,
                           int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        context.fill(x, y, x + w, y + h, hovered ? HOVER : PANEL);
        context.fill(x + 1, y + 1, x + w - 1, y + h - 1, PANEL);
        context.fill(x, y, x + w, y + 1, BORDER);
        context.fill(x, y + h - 1, x + w, y + h, BORDER);
        context.fill(x, y, x + 1, y + h, BORDER);
        context.fill(x + w - 1, y, x + w, y + h, BORDER);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int searchX = Math.max(8, width - 230);
        if (button == 0 && mouseX >= searchX && mouseX <= searchX + 218
                && mouseY >= 12 && mouseY <= 42) {
            searchFocused = true;
            return true;
        }
        searchFocused = false;

        if (selectedModule != null && mouseX >= Math.max(8, width - 236)
                && mouseX <= Math.max(8, width - 236) + 224
                && mouseY >= 54 && mouseY <= 200) {
            int panelX = Math.max(8, width - 236);
            if (button == 0 && mouseX >= panelX + 194 && mouseY <= 82) {
                selectedModule = null;
            } else if (button == 0 && mouseY >= 108 && mouseY <= 143) {
                ModuleManager.toggle(selectedModule);
            }
            return true;
        }

        for (int i = categories.size() - 1; i >= 0; i--) {
            CategoryWindow category = categories.get(i);
            List<Module> modules = visibleModules(category.name, searchText.toLowerCase(Locale.ROOT));
            int panelHeight = category.expanded
                    ? HEADER_HEIGHT + Math.max(1, modules.size()) * ROW_HEIGHT + 1
                    : HEADER_HEIGHT;
            if (mouseX < category.x || mouseX > category.x + WINDOW_WIDTH
                    || mouseY < category.y || mouseY > category.y + panelHeight) continue;

            if (mouseY <= category.y + HEADER_HEIGHT) {
                if (mouseX >= category.x + WINDOW_WIDTH - 34) {
                    category.expanded = !category.expanded;
                } else if (mouseX >= category.x + WINDOW_WIDTH - 64) {
                    category.pinned = !category.pinned;
                    if (category.pinned && draggingIndex == i) draggingIndex = -1;
                } else if (button == 0 && !category.pinned) {
                    draggingIndex = i;
                    dragOffsetX = mouseX - category.x;
                    dragOffsetY = mouseY - category.y;
                }
            } else if (category.expanded) {
                int row = (int) ((mouseY - category.y - HEADER_HEIGHT - 1) / ROW_HEIGHT);
                if (row >= 0 && row < modules.size()) {
                    Module module = modules.get(row);
                    if (button == 1) {
                        selectedModule = module;
                    } else if (button == 0) {
                        ModuleManager.toggle(module);
                    }
                }
            }

            categories.remove(i);
            categories.add(category);
            if (draggingIndex >= 0) draggingIndex = categories.size() - 1;
            return true;
        }
        if (button == 0) selectedModule = null;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button,
                                double deltaX, double deltaY) {
        if (draggingIndex >= 0 && button == 0) {
            CategoryWindow category = categories.get(draggingIndex);
            if (!category.pinned) {
                category.x = (int) (mouseX - dragOffsetX);
                category.y = (int) (mouseY - dragOffsetY);
                clamp(category);
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0) draggingIndex = -1;
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (searchFocused && !Character.isISOControl(chr)) {
            searchText += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchFocused && keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (!searchText.isEmpty()) searchText = searchText.substring(0, searchText.length() - 1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (selectedModule != null) {
                selectedModule = null;
                return true;
            }
            if (searchFocused) {
                searchFocused = false;
                searchText = "";
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void clamp(CategoryWindow category) {
        category.x = Math.max(0, Math.min(Math.max(0, width - WINDOW_WIDTH), category.x));
        category.y = Math.max(48, Math.min(Math.max(48, height - 70), category.y));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private static final class CategoryWindow {
        private final String name;
        private final String icon;
        private int x;
        private int y;
        private boolean expanded = true;
        private boolean pinned;
        private boolean positioned;

        private CategoryWindow(String name, String icon) {
            this.name = name;
            this.icon = icon;
        }
    }
}
