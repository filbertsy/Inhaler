package org.inhaler;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Floating-window ClickGUI based on the layout in guis/new.lua. */
public final class InhalerScreen extends Screen {
    private static final int WINDOW_WIDTH = 220;
    private static final int HEADER_HEIGHT = 41;
    private static final int ROW_HEIGHT = 31;
    private static final int PANEL = 0xF01A191A;
    private static final int HOVER = 0xFF242326;
    private static final int TEXT = 0xFFC8C8C8;
    private static final int MUTED = 0xFF8C8C8C;
    private static final int BORDER = 0x33555555;

    private final List<CategoryWindow> categories = new ArrayList<>();
    private int draggingIndex = -1;
    private double dragOffsetX;
    private double dragOffsetY;
    private String searchText = "";
    private boolean searchFocused;

    public InhalerScreen() {
        super(Text.literal("Inhaler"));
        add("Combat", "C", 6, 60);
        add("Blatant", "B", 236, 60);
        add("Render", "R", 466, 60);
        add("Utility", "U", 696, 60);
        add("World", "W", 926, 60);
        add("Inventory", "I", 1156, 60);
        add("Friends", "F", 6, 420);
        add("Profiles", "P", 236, 420);
        add("Targets", "T", 466, 420);
    }

    private void add(String name, String icon, int x, int y) {
        categories.add(new CategoryWindow(name, icon, x, y));
    }

    @Override
    protected void init() {
        for (CategoryWindow category : categories) clamp(category);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0x55000000);

        context.drawTextWithShadow(textRenderer, "INHALER", 12, 13, 0xFFE6E6E6);
        context.drawTextWithShadow(textRenderer, "V4  •  FABRIC 1.21.4", 12, 27, MUTED);

        int searchX = Math.max(8, width - 270);
        drawPanel(context, searchX, 14, 256, 34, mouseX, mouseY);
        context.drawTextWithShadow(textRenderer, "⌕", searchX + 10, 24, MUTED);
        String label = searchText.isEmpty() && !searchFocused
                ? "Search mods" : searchText + (searchFocused ? "_" : "");
        context.drawTextWithShadow(textRenderer, label, searchX + 30, 25,
                searchText.isEmpty() && !searchFocused ? MUTED : TEXT);

        String filter = searchText.toLowerCase(Locale.ROOT);
        for (CategoryWindow category : categories) {
            if (filter.isEmpty() || category.name.toLowerCase(Locale.ROOT).contains(filter)) {
                renderCategory(context, category, mouseX, mouseY);
            }
        }

        context.drawTextWithShadow(textRenderer, "RIGHT SHIFT  •  CLOSE",
                12, height - 18, 0xFF777777);
        super.render(context, mouseX, mouseY, delta);
    }

    private void renderCategory(DrawContext context, CategoryWindow category, int mouseX, int mouseY) {
        int panelHeight = category.height();
        drawPanel(context, category.x, category.y, WINDOW_WIDTH, panelHeight, mouseX, mouseY);

        context.fill(category.x + 10, category.y + 10, category.x + 30, category.y + 30, 0xFF29282A);
        context.drawCenteredTextWithShadow(textRenderer, category.icon,
                category.x + 20, category.y + 16, TEXT);
        context.drawTextWithShadow(textRenderer, category.name, category.x + 39, category.y + 15, TEXT);
        context.drawCenteredTextWithShadow(textRenderer, category.expanded ? "⌃" : "⌄",
                category.x + WINDOW_WIDTH - 17, category.y + 16, MUTED);

        if (category.expanded) {
            context.fill(category.x + 1, category.y + HEADER_HEIGHT,
                    category.x + WINDOW_WIDTH - 1, category.y + HEADER_HEIGHT + 1, BORDER);
            context.drawTextWithShadow(textRenderer, "No modules registered",
                    category.x + 12, category.y + HEADER_HEIGHT + 11, 0xFFAAAAAA);
        }
    }

    private void drawPanel(DrawContext context, int x, int y, int w, int h, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        context.fill(x, y, x + w, y + h, hovered ? HOVER : PANEL);
        context.fill(x, y, x + w, y + 1, BORDER);
        context.fill(x, y + h - 1, x + w, y + h, BORDER);
        context.fill(x, y, x + 1, y + h, BORDER);
        context.fill(x + w - 1, y, x + w, y + h, BORDER);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int searchX = Math.max(8, width - 270);
        if (mouseX >= searchX && mouseX <= searchX + 256 && mouseY >= 14 && mouseY <= 48) {
            searchFocused = true;
            return true;
        }
        searchFocused = false;

        for (int i = categories.size() - 1; i >= 0; i--) {
            CategoryWindow category = categories.get(i);
            if (mouseX < category.x || mouseX > category.x + WINDOW_WIDTH
                    || mouseY < category.y || mouseY > category.y + category.height()) continue;

            if (mouseY <= category.y + HEADER_HEIGHT && mouseX >= category.x + WINDOW_WIDTH - 35) {
                category.expanded = !category.expanded;
            } else if (mouseY <= category.y + HEADER_HEIGHT) {
                draggingIndex = i;
                dragOffsetX = mouseX - category.x;
                dragOffsetY = mouseY - category.y;
            }

            categories.remove(i);
            categories.add(category);
            if (draggingIndex >= 0) draggingIndex = categories.size() - 1;
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button,
                                double deltaX, double deltaY) {
        if (draggingIndex >= 0 && button == 0) {
            CategoryWindow category = categories.get(draggingIndex);
            category.x = (int) (mouseX - dragOffsetX);
            category.y = (int) (mouseY - dragOffsetY);
            clamp(category);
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
        if (searchFocused && keyCode == GLFW.GLFW_KEY_ESCAPE) {
            searchFocused = false;
            searchText = "";
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void clamp(CategoryWindow category) {
        category.x = Math.max(0, Math.min(Math.max(0, width - WINDOW_WIDTH), category.x));
        category.y = Math.max(48, Math.min(Math.max(48, height - category.height()), category.y));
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
        private boolean expanded;

        private CategoryWindow(String name, String icon, int x, int y) {
            this.name = name;
            this.icon = icon;
            this.x = x;
            this.y = y;
        }

        private int height() {
            return expanded ? HEADER_HEIGHT + ROW_HEIGHT + 1 : HEADER_HEIGHT;
        }
    }
}
