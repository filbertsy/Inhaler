package org.inhaler;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.text.Text;
import org.inhaler.config.UiDataManager;
import org.inhaler.module.ModuleManager;
import org.inhaler.module.ModuleManager.Module;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Inhaler's floating-window ClickGUI. The Friends, Targets and Profiles panels
 * are UI/configuration tools; they do not add gameplay modules.
 */
public final class InhalerScreen extends Screen {
    private static final int WINDOW_WIDTH = 220;
    private static final int HEADER_HEIGHT = 41;
    private int rowHeight() { return UiDataManager.setting("compact_rows") ? 25 : 30; }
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
    private String utilityInput = "";
    private boolean searchFocused;
    private boolean utilityInputFocused;
    private int utilityScrollOffset;
    private Module selectedModule;
    private Module hoveredModule;
    private int hoverFrames;
    private UtilityPanel utilityPanel;
    private String toastText = "";
    private int toastFrames;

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
                UiDataManager.CategoryState saved = UiDataManager.category(category.name);
                if (saved != null) {
                    category.x = saved.x;
                    category.y = saved.y;
                    category.expanded = saved.expanded;
                    category.pinned = saved.pinned;
                } else {
                    category.x = startX + (i % columns) * (WINDOW_WIDTH + gap);
                    category.y = 62 + (i / columns) * (HEADER_HEIGHT + rowHeight() + 12);
                }
                category.positioned = true;
            }
            clamp(category);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        Module previousHovered = hoveredModule;
        hoveredModule = null;
        context.fill(0, 0, width, height, UiDataManager.setting("dim_background") ? 0x55000000 : 0x22000000);
        drawUiText(context, "INHALER", 12, 12, 0xFFE6E6E6);
        drawUiText(context, "V4  •  FABRIC 1.21.4", 12, 27, MUTED);

        int toolsX = Math.max(8, width - 626);
        drawToolButton(context, toolsX, 12, "Friends", mouseX, mouseY);
        drawToolButton(context, toolsX + 76, 12, "Targets", mouseX, mouseY);
        drawToolButton(context, toolsX + 152, 12, "Profiles", mouseX, mouseY);
        drawToolButton(context, toolsX + 228, 12, "Settings", mouseX, mouseY);
        drawToolButton(context, toolsX + 304, 12, "Arrange", mouseX, mouseY);

        int searchX = Math.max(8, width - 230);
        drawPanel(context, searchX, 12, 218, 30, mouseX, mouseY);
        drawIcon(context, "search", searchX + 8, 19, 14, 14);
        String label = searchText.isEmpty() && !searchFocused
                ? "Search modules" : searchText + (searchFocused ? "_" : "");
        drawUiText(context, textRenderer.trimToWidth(label, 158), searchX + 28, 21,
                searchText.isEmpty() && !searchFocused ? MUTED : TEXT);
        if (!searchText.isEmpty()) context.drawTextWithShadow(textRenderer, "×", searchX + 199, 20, MUTED);

        String filter = searchText.toLowerCase(Locale.ROOT);
        boolean anyMatches = ModuleManager.all().stream().anyMatch(module -> module.name().toLowerCase(Locale.ROOT).contains(filter)
                || module.description().toLowerCase(Locale.ROOT).contains(filter));
        for (CategoryWindow category : categories) {
            List<Module> visible = visibleModules(category.name, filter);
            if (filter.isEmpty() || !visible.isEmpty()
                    || category.name.toLowerCase(Locale.ROOT).contains(filter)) {
                renderCategory(context, category, visible, mouseX, mouseY);
            }
        }

        if (!filter.isEmpty() && !anyMatches) {
            drawUiCenteredText(context, "No matching modules", width / 2, height / 2, MUTED);
        }
        if (hoveredModule != null && hoveredModule == previousHovered) hoverFrames++;
        else hoverFrames = hoveredModule == null ? 0 : 1;
        if (UiDataManager.setting("show_tooltips") && hoveredModule != null && hoverFrames >= 12) {
            String detail = hoveredModule.description();
            int tooltipWidth = Math.min(260, Math.max(150, textRenderer.getWidth(detail) + 20));
            int tooltipX = Math.max(6, Math.min(width - tooltipWidth - 6, mouseX + 14));
            int tooltipY = Math.max(6, Math.min(height - 32, mouseY + 14));
            drawPanel(context, tooltipX, tooltipY, tooltipWidth, 27, -1, -1);
            context.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(detail, tooltipWidth - 16),
                    tooltipX + 8, tooltipY + 10, TEXT);
        }
        if (selectedModule != null) renderSettings(context, mouseX, mouseY);
        if (utilityPanel != null) renderUtilityPanel(context, mouseX, mouseY);

        context.drawTextWithShadow(textRenderer, "RIGHT SHIFT  •  CLOSE",
                12, height - 18, 0xFF777777);
        if (toastFrames > 0) {
            int toastWidth = Math.min(300, textRenderer.getWidth(toastText) + 22);
            int toastX = width - toastWidth - 12;
            int toastY = height - 46;
            drawPanel(context, toastX, toastY, toastWidth, 30, -1, -1);
            context.drawTextWithShadow(textRenderer, toastText, toastX + 11, toastY + 10, TEXT);
            toastFrames--;
        }
        super.render(context, mouseX, mouseY, delta);
    }

    private Text uiFont(String value) {
        return Text.literal(value).setStyle(net.minecraft.text.Style.EMPTY
                .withFont(Identifier.of("inhaler", "arimo")));
    }

    private void drawUiText(DrawContext context, String value, int x, int y, int color) {
        context.drawTextWithShadow(textRenderer, uiFont(value), x, y, color);
    }

    private void drawUiCenteredText(DrawContext context, String value, int centerX, int y, int color) {
        context.drawCenteredTextWithShadow(textRenderer, uiFont(value), centerX, y, color);
    }

    private void arrangeCategories() {
        int gapX = 12;
        int gapY = 12;
        int columns = Math.max(1, Math.min(3, (width - 24 + gapX) / (WINDOW_WIDTH + gapX)));
        int startX = Math.max(12, (width - (columns * WINDOW_WIDTH + (columns - 1) * gapX)) / 2);
        int cellHeight = HEADER_HEIGHT + rowHeight() + gapY;
        for (int i = 0; i < categories.size(); i++) {
            CategoryWindow category = categories.get(i);
            category.x = startX + (i % columns) * (WINDOW_WIDTH + gapX);
            category.y = 62 + (i / columns) * cellHeight;
            category.scrollOffset = 0;
            clamp(category);
            saveCategoryState(category);
        }
        showToast("Categories arranged");
    }

    private int categoryIconWidth(String category) {
        return switch (category) {
            case "Combat" -> 13;
            case "Blatant", "World" -> 14;
            default -> 15;
        };
    }

    private void drawIcon(DrawContext context, String name, int x, int y, int width, int height) {
        Identifier texture = Identifier.of("inhaler", "textures/gui/categories/" + name + ".png");
        int textureWidth = name.equals("search") ? 14 : categoryIconWidth(name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1));
        context.drawTexture(RenderLayer::getGuiTextured, texture, x, y, 0.0f, 0.0f, width, height, textureWidth, 14);
    }

    private void drawToolButton(DrawContext context, int x, int y, String label,
                                int mouseX, int mouseY) {
        drawPanel(context, x, y, 70, 30, mouseX, mouseY);
        context.drawCenteredTextWithShadow(textRenderer, label, x + 35, y + 10,
                utilityPanel != null && utilityPanel.label.equals(label) ? ACCENT : TEXT);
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
        int visibleRows = Math.min(7, modules.size());
        category.scrollOffset = Math.max(0, Math.min(category.scrollOffset, Math.max(0, modules.size() - visibleRows)));
        int panelHeight = category.expanded
                ? HEADER_HEIGHT + (visibleRows == 0 ? 0 : visibleRows * rowHeight() + 1)
                : HEADER_HEIGHT;
        drawPanel(context, category.x, category.y, WINDOW_WIDTH, panelHeight, mouseX, mouseY);

        drawIcon(context, category.name.toLowerCase(Locale.ROOT),
                category.x + 12, category.y + 13, categoryIconWidth(category.name), 14);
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

        if (modules.isEmpty()) return;

        int y = category.y + HEADER_HEIGHT + 1;
        context.enableScissor(category.x + 1, y, category.x + WINDOW_WIDTH - 1, category.y + panelHeight - 1);
        for (int moduleIndex = category.scrollOffset; moduleIndex < Math.min(modules.size(), category.scrollOffset + visibleRows); moduleIndex++) {
            Module module = modules.get(moduleIndex);
            boolean hovered = mouseX >= category.x && mouseX <= category.x + WINDOW_WIDTH
                    && mouseY >= y && mouseY < y + rowHeight();
            if (hovered) hoveredModule = module;
            if (hovered || module == selectedModule) {
                fillRounded(context, category.x + 3, y + 2, WINDOW_WIDTH - 6,
                        rowHeight() - 4, module == selectedModule ? 0xFF303033 : HOVER, 4);
            }
            drawUiText(context, module.name(), category.x + 12, y + 10,
                    module.enabled() ? 0xFFFFFFFF : TEXT, false);

            int toggleX = category.x + WINDOW_WIDTH - 34;
            int toggleY = y + 9;
            fillRounded(context, toggleX, toggleY, 22, 12,
                    module.enabled() ? ACCENT : 0xFF454347, 6);
            int knobX = module.enabled() ? toggleX + 12 : toggleX + 2;
            fillRounded(context, knobX, toggleY + 2, 8, 8, 0xFFE8E8E8, 4);
            context.drawTextWithShadow(textRenderer, "⋯", toggleX - 20, y + 8, MUTED);
            y += rowHeight();
        }
        context.disableScissor();
        if (modules.size() > visibleRows) {
            int trackX = category.x + WINDOW_WIDTH - 3;
            int trackY = category.y + HEADER_HEIGHT + 3;
            int trackHeight = visibleRows * rowHeight() - 5;
            int thumbHeight = Math.max(12, trackHeight * visibleRows / modules.size());
            int thumbY = trackY + (trackHeight - thumbHeight) * category.scrollOffset / Math.max(1, modules.size() - visibleRows);
            context.fill(trackX, trackY, trackX + 1, trackY + trackHeight, 0xFF383638);
            context.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, ACCENT);
        }
    }

    private void renderSettings(DrawContext context, int mouseX, int mouseY) {
        int x = Math.max(8, width - 236);
        int y = 54;
        int w = 224;
        int h = 164;
        drawPanel(context, x, y, w, h, mouseX, mouseY);
        context.drawTextWithShadow(textRenderer, selectedModule.name(), x + 12, y + 12, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, "MODULE SETTINGS", x + 12, y + 28, MUTED);
        drawClose(context, x + w - 23, y + 10);
        context.drawTextWithShadow(textRenderer, selectedModule.description(), x + 12, y + 55, TEXT);
        context.drawTextWithShadow(textRenderer, "Status", x + 12, y + 91, MUTED);
        context.drawTextWithShadow(textRenderer, selectedModule.enabled() ? "Enabled" : "Disabled",
                x + 64, y + 91, selectedModule.enabled() ? ACCENT : TEXT);
        drawPanel(context, x + 12, y + 112, w - 24, 29, mouseX, mouseY);
        context.drawCenteredTextWithShadow(textRenderer,
                selectedModule.enabled() ? "Disable Fullbright" : "Enable Fullbright",
                x + w / 2, y + 122, TEXT);
        context.drawTextWithShadow(textRenderer, "Right-click a module or use ⋯ to open this panel",
                x + 12, y + 147, MUTED);
    }

    private void renderUtilityPanel(DrawContext context, int mouseX, int mouseY) {
        int x = Math.max(8, (width - 300) / 2);
        int y = Math.max(48, (height - 310) / 2);
        int w = Math.min(300, width - 16);
        int h = Math.max(1, Math.min(310, height - 64));
        if (utilityPanel == UtilityPanel.PROFILES) utilityScrollOffset = Math.min(utilityScrollOffset, Math.max(0, UiDataManager.profiles().size() - 8));
        else if (utilityPanel == UtilityPanel.FRIENDS || utilityPanel == UtilityPanel.TARGETS) utilityScrollOffset = Math.min(utilityScrollOffset, Math.max(0, UiDataManager.entries(utilityPanel == UtilityPanel.FRIENDS ? "friends" : "targets").size() - 8));
        drawPanel(context, x, y, w, h, mouseX, mouseY);
        context.drawTextWithShadow(textRenderer, utilityPanel.title, x + 14, y + 13, 0xFFFFFFFF);
        context.drawTextWithShadow(textRenderer, utilityPanel.subtitle, x + 14, y + 29, MUTED);
        drawClose(context, x + w - 23, y + 10);

        if (utilityPanel == UtilityPanel.PROFILES) {
            renderProfiles(context, x, y, w, mouseX, mouseY);
        } else if (utilityPanel == UtilityPanel.SETTINGS) {
            renderGuiSettings(context, x, y, w, mouseX, mouseY);
        } else {
            renderNameList(context, x, y, w, mouseX, mouseY);
        }
    }

    private void renderGuiSettings(DrawContext context, int x, int y, int w, int mouseX, int mouseY) {
        drawSettingRow(context, x, y + 56, w, "Dim background", "dim_background", mouseX, mouseY);
        drawSettingRow(context, x, y + 96, w, "Compact category rows", "compact_rows", mouseX, mouseY);
        drawSettingRow(context, x, y + 136, w, "Show tooltips", "show_tooltips", mouseX, mouseY);
        context.drawTextWithShadow(textRenderer, "Changes are saved automatically.", x + 14, y + 184, MUTED);
        context.drawTextWithShadow(textRenderer, "These options only affect the interface.", x + 14, y + 200, MUTED);
    }

    private void drawSettingRow(DrawContext context, int x, int y, int w, String label, String key, int mouseX, int mouseY) {
        drawPanel(context, x + 10, y, w - 20, 32, mouseX, mouseY);
        context.drawTextWithShadow(textRenderer, label, x + 20, y + 11, TEXT);
        int sx = x + w - 48;
        context.fill(sx, y + 10, sx + 26, y + 22, UiDataManager.setting(key) ? ACCENT : 0xFF454347);
        int knob = UiDataManager.setting(key) ? sx + 15 : sx + 2;
        context.fill(knob, y + 12, knob + 8, y + 20, 0xFFE8E8E8);
    }

    private void renderNameList(DrawContext context, int x, int y, int w,
                                int mouseX, int mouseY) {
        drawInput(context, x + 12, y + 52, w - 64, 27, "Player name");
        drawPanel(context, x + w - 44, y + 52, 32, 27, mouseX, mouseY);
        context.drawCenteredTextWithShadow(textRenderer, "+", x + w - 28, y + 61, ACCENT);
        List<String> values = UiDataManager.entries(utilityPanel == UtilityPanel.FRIENDS
                ? "friends" : "targets");
        if (values.isEmpty()) {
            context.drawTextWithShadow(textRenderer, "No entries yet", x + 14, y + 94, MUTED);
            return;
        }
        int visible = Math.min(Math.max(0, values.size() - utilityScrollOffset), 8);
        for (int i = 0; i < visible; i++) {
            int rowY = y + 88 + i * 25;
            int valueIndex = i + utilityScrollOffset;
            context.fill(x + 10, rowY, x + w - 10, rowY + 23,
                    mouseX >= x + 10 && mouseX <= x + w - 10
                            && mouseY >= rowY && mouseY < rowY + 23 ? HOVER : 0xFF211F21);
            context.drawTextWithShadow(textRenderer, values.get(valueIndex), x + 18, rowY + 7, TEXT);
            context.drawTextWithShadow(textRenderer, "×", x + w - 28, rowY + 6, MUTED);
        }
        if (values.size() > 8) {
            context.drawTextWithShadow(textRenderer, "Showing " + (utilityScrollOffset + 1) + "-" + (utilityScrollOffset + visible) + " of " + values.size(),
                    x + 14, y + 292, MUTED);
        }
    }

    private void renderProfiles(DrawContext context, int x, int y, int w,
                                int mouseX, int mouseY) {
        drawInput(context, x + 12, y + 52, w - 92, 27, "Profile name");
        drawPanel(context, x + w - 80, y + 52, 68, 27, mouseX, mouseY);
        context.drawCenteredTextWithShadow(textRenderer, "Save", x + w - 46, y + 61, ACCENT);
        List<String> profiles = UiDataManager.profiles();
        if (profiles.isEmpty()) {
            context.drawTextWithShadow(textRenderer, "No saved profiles", x + 14, y + 94, MUTED);
            context.drawTextWithShadow(textRenderer, "Save a profile to store module toggles.",
                    x + 14, y + 110, MUTED);
            return;
        }
        int visible = Math.min(Math.max(0, profiles.size() - utilityScrollOffset), 8);
        for (int i = 0; i < visible; i++) {
            int rowY = y + 88 + i * 25;
            int profileIndex = i + utilityScrollOffset;
            context.fill(x + 10, rowY, x + w - 10, rowY + 23,
                    mouseX >= x + 10 && mouseX <= x + w - 10
                            && mouseY >= rowY && mouseY < rowY + 23 ? HOVER : 0xFF211F21);
            context.drawTextWithShadow(textRenderer, profiles.get(profileIndex), x + 18, rowY + 7, TEXT);
            context.drawTextWithShadow(textRenderer, "Load", x + w - 72, rowY + 7, ACCENT);
            context.drawTextWithShadow(textRenderer, "×", x + w - 28, rowY + 6, MUTED);
        }
    }

    private void drawInput(DrawContext context, int x, int y, int w, int h, String placeholder) {
        drawPanel(context, x, y, w, h, -1, -1);
        String value = utilityInput.isEmpty() && !utilityInputFocused
                ? placeholder : utilityInput + (utilityInputFocused ? "_" : "");
        context.drawTextWithShadow(textRenderer, value, x + 8, y + 9,
                utilityInput.isEmpty() && !utilityInputFocused ? MUTED : TEXT);
    }

    private void drawClose(DrawContext context, int x, int y) {
        context.drawTextWithShadow(textRenderer, "×", x, y, TEXT);
    }

    private void drawPanel(DrawContext context, int x, int y, int w, int h,
                           int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        fillRounded(context, x, y, w, h, BORDER, 5);
        fillRounded(context, x + 1, y + 1, w - 2, h - 2, hovered ? HOVER : PANEL, 4);
    }

    private void fillRounded(DrawContext context, int x, int y, int w, int h, int color, int radius) {
        if (w <= 0 || h <= 0) return;
        int r = Math.max(0, Math.min(radius, Math.min(w / 2, h / 2)));
        if (r == 0) {
            context.fill(x, y, x + w, y + h, color);
            return;
        }
        context.fill(x + r, y, x + w - r, y + h, color);
        for (int row = 0; row < r; row++) {
            int inset = r - row - 1;
            context.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
            context.fill(x + inset, y + h - row - 1, x + w - inset, y + h - row, color);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int toolsX = Math.max(8, width - 626);
        if (button == 0 && mouseY >= 12 && mouseY <= 42) {
            if (mouseX >= toolsX && mouseX <= toolsX + 70) {
                openUtility(UtilityPanel.FRIENDS);
                return true;
            }
            if (mouseX >= toolsX + 76 && mouseX <= toolsX + 146) {
                openUtility(UtilityPanel.TARGETS);
                return true;
            }
            if (mouseX >= toolsX + 152 && mouseX <= toolsX + 222) {
                openUtility(UtilityPanel.PROFILES);
                return true;
            }
            if (mouseX >= toolsX + 228 && mouseX <= toolsX + 298) {
                openUtility(UtilityPanel.SETTINGS);
                return true;
            }
            if (mouseX >= toolsX + 304 && mouseX <= toolsX + 374) {
                arrangeCategories();
                return true;
            }
        }

        int searchX = Math.max(8, width - 230);
        if (button == 0 && mouseX >= searchX && mouseX <= searchX + 218
                && mouseY >= 12 && mouseY <= 42) {
            if (!searchText.isEmpty() && mouseX >= searchX + 190) {
                searchText = "";
                searchFocused = false;
            } else {
                searchFocused = true;
            }
            utilityInputFocused = false;
            return true;
        }

        if (utilityPanel != null) {
            if (handleUtilityClick(mouseX, mouseY, button)) return true;
            utilityPanel = null;
            utilityInputFocused = false;
        }

        if (selectedModule != null) {
            int panelX = Math.max(8, width - 236);
            if (mouseX >= panelX && mouseX <= panelX + 224
                    && mouseY >= 54 && mouseY <= 218) {
                if (button == 0 && mouseX >= panelX + 194 && mouseY <= 82) {
                    selectedModule = null;
                } else if (button == 0 && mouseY >= 166) {
                    toggleModule(selectedModule);
                }
                return true;
            }
        }

        searchFocused = false;
        utilityInputFocused = false;
        for (int i = categories.size() - 1; i >= 0; i--) {
            CategoryWindow category = categories.get(i);
            List<Module> modules = visibleModules(category.name, searchText.toLowerCase(Locale.ROOT));
            int visibleRows = Math.min(7, modules.size());
            int panelHeight = category.expanded
                    ? HEADER_HEIGHT + (visibleRows == 0 ? 0 : visibleRows * rowHeight() + 1)
                    : HEADER_HEIGHT;
            if (mouseX < category.x || mouseX > category.x + WINDOW_WIDTH
                    || mouseY < category.y || mouseY > category.y + panelHeight) continue;

            if (mouseY <= category.y + HEADER_HEIGHT) {
                if (button == 0 && mouseX >= category.x + WINDOW_WIDTH - 34) {
                    category.expanded = !category.expanded;
                } else if (button == 0 && mouseX >= category.x + WINDOW_WIDTH - 64) {
                    category.pinned = !category.pinned;
                } else if (button == 0 && !category.pinned) {
                    draggingIndex = i;
                    dragOffsetX = mouseX - category.x;
                    dragOffsetY = mouseY - category.y;
                }
            } else if (category.expanded) {
                int row = (int) ((mouseY - category.y - HEADER_HEIGHT - 1) / rowHeight()) + category.scrollOffset;
                if (row >= category.scrollOffset && row < Math.min(modules.size(), category.scrollOffset + visibleRows)) {
                    Module module = modules.get(row);
                    if (button == 1 || (button == 0
                            && mouseX >= category.x + WINDOW_WIDTH - 58
                            && mouseX <= category.x + WINDOW_WIDTH - 36)) {
                        selectedModule = module;
                    } else if (button == 0) {
                        toggleModule(module);
                    }
                }
            }

            categories.remove(i);
            categories.add(category);
            if (draggingIndex == i) draggingIndex = categories.size() - 1;
            saveCategoryState(category);
            return true;
        }
        if (button == 0) selectedModule = null;
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private void openUtility(UtilityPanel panel) {
        utilityPanel = panel;
        selectedModule = null;
        utilityInput = "";
        utilityScrollOffset = 0;
        searchFocused = false;
        utilityInputFocused = false;
    }

    private boolean handleUtilityClick(double mouseX, double mouseY, int button) {
        if (button != 0) return true;
        int x = Math.max(8, (width - 300) / 2);
        int y = Math.max(48, (height - 310) / 2);
        int w = Math.min(300, width - 16);
        int h = Math.min(310, height - 64);
        if (mouseX < x || mouseX > x + w || mouseY < y || mouseY > y + h) {
            return false;
        }
        if (mouseX >= x + w - 28 && mouseY <= y + 34) {
            utilityPanel = null;
            utilityInputFocused = false;
            return true;
        }

        if (utilityPanel == UtilityPanel.SETTINGS) {
            if (mouseY >= y + 56 && mouseY <= y + 88) {
                UiDataManager.toggleSetting("dim_background");
                return true;
            }
            if (mouseY >= y + 96 && mouseY <= y + 128) {
                UiDataManager.toggleSetting("compact_rows");
                return true;
            }
            if (mouseY >= y + 136 && mouseY <= y + 168) {
                UiDataManager.toggleSetting("show_tooltips");
                return true;
            }
            return true;
        }

        if (utilityPanel == UtilityPanel.PROFILES) {
            if (mouseY >= y + 52 && mouseY <= y + 79) {
                if (mouseX >= x + w - 80) {
                    boolean saved = UiDataManager.saveProfile(utilityInput);
                    showToast(saved ? "Profile saved" : "Invalid profile name");
                    utilityInput = "";
                    utilityInputFocused = false;
                } else {
                    utilityInputFocused = true;
                }
                return true;
            }
            List<String> profiles = UiDataManager.profiles();
            int index = mouseY < y + 88 ? -1 : (int) ((mouseY - (y + 88)) / 25) + utilityScrollOffset;
            if (index >= utilityScrollOffset && index < Math.min(profiles.size(), utilityScrollOffset + 8)) {
                String name = profiles.get(index);
                if (mouseX >= x + w - 36) {
                    UiDataManager.deleteProfile(name);
                    showToast("Profile deleted");
                } else if (mouseX >= x + w - 86) {
                    showToast(UiDataManager.loadProfile(name) ? "Profile loaded" : "Profile not found");
                } else {
                    showToast(UiDataManager.loadProfile(name) ? "Profile loaded" : "Profile not found");
                }
                return true;
            }
        } else {
            if (mouseY >= y + 52 && mouseY <= y + 79) {
                if (mouseX >= x + w - 48) {
                    boolean added = UiDataManager.addEntry(utilityPanel == UtilityPanel.FRIENDS
                            ? "friends" : "targets", utilityInput);
                    showToast(added ? "Player added" : "Invalid or duplicate name");
                    utilityInput = "";
                    utilityInputFocused = false;
                } else {
                    utilityInputFocused = true;
                }
                return true;
            }
            List<String> values = UiDataManager.entries(utilityPanel == UtilityPanel.FRIENDS
                    ? "friends" : "targets");
            int index = mouseY < y + 88 ? -1 : (int) ((mouseY - (y + 88)) / 25) + utilityScrollOffset;
            if (index >= utilityScrollOffset && index < Math.min(values.size(), utilityScrollOffset + 8)
                    && mouseX >= x + w - 38) {
                UiDataManager.removeEntry(utilityPanel == UtilityPanel.FRIENDS
                        ? "friends" : "targets", values.get(index));
                showToast("Player removed");
                return true;
            }
        }
        return true;
    }

    private void saveCategoryState(CategoryWindow category) {
        UiDataManager.saveCategory(category.name, category.x, category.y, category.expanded, category.pinned);
    }

    private void toggleModule(Module module) {
        ModuleManager.toggle(module);
        showToast(module.name() + (module.enabled() ? " enabled" : " disabled"));
    }

    private void showToast(String message) {
        toastText = message;
        toastFrames = 110;
    }

    private void submitUtilityInput() {
        if (utilityPanel == UtilityPanel.PROFILES) {
            boolean saved = UiDataManager.saveProfile(utilityInput);
            showToast(saved ? "Profile saved" : "Invalid profile name");
        } else if (utilityPanel != null && utilityPanel != UtilityPanel.SETTINGS) {
            boolean added = UiDataManager.addEntry(utilityPanel == UtilityPanel.FRIENDS
                    ? "friends" : "targets", utilityInput);
            showToast(added ? "Player added" : "Invalid or duplicate name");
        }
        utilityInput = "";
        utilityInputFocused = false;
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
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (utilityPanel != null && utilityPanel != UtilityPanel.SETTINGS) {
            int x = Math.max(8, (width - 300) / 2);
            int y = Math.max(48, (height - 310) / 2);
            if (mouseX >= x && mouseX <= x + Math.min(300, width - 16) && mouseY >= y + 84) {
                int count = utilityPanel == UtilityPanel.PROFILES ? UiDataManager.profiles().size()
                        : UiDataManager.entries(utilityPanel == UtilityPanel.FRIENDS ? "friends" : "targets").size();
                utilityScrollOffset = Math.max(0, Math.min(Math.max(0, count - 8), utilityScrollOffset + (verticalAmount < 0 ? 1 : -1)));
                return true;
            }
        }
        for (CategoryWindow category : categories) {
            List<Module> modules = visibleModules(category.name, searchText.toLowerCase(Locale.ROOT));
            int visibleRows = Math.min(7, modules.size());
            int panelHeight = HEADER_HEIGHT + (visibleRows == 0 ? 0 : visibleRows * rowHeight() + 1);
            if (category.expanded && mouseX >= category.x && mouseX <= category.x + WINDOW_WIDTH
                    && mouseY >= category.y + HEADER_HEIGHT && mouseY <= category.y + panelHeight) {
                category.scrollOffset = Math.max(0, Math.min(Math.max(0, modules.size() - visibleRows), category.scrollOffset + (verticalAmount < 0 ? 1 : -1)));
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && draggingIndex >= 0 && draggingIndex < categories.size()) {
            saveCategoryState(categories.get(draggingIndex));
            draggingIndex = -1;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        int inputLimit = utilityPanel == UtilityPanel.PROFILES ? 24 : 16;
        if (utilityInputFocused && !Character.isISOControl(chr) && utilityInput.length() < inputLimit) {
            utilityInput += chr;
            return true;
        }
        if (searchFocused && !Character.isISOControl(chr)) {
            searchText += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchFocused && (keyCode == GLFW.GLFW_KEY_DELETE
                || (keyCode == GLFW.GLFW_KEY_BACKSPACE && (modifiers & GLFW.GLFW_MOD_CONTROL) != 0))) {
            searchText = "";
            return true;
        }
        if ((searchFocused || utilityInputFocused) && keyCode == GLFW.GLFW_KEY_BACKSPACE) {
            if (utilityInputFocused && !utilityInput.isEmpty()) {
                utilityInput = utilityInput.substring(0, utilityInput.length() - 1);
            } else if (searchFocused && !searchText.isEmpty()) {
                searchText = searchText.substring(0, searchText.length() - 1);
            }
            return true;
        }
        if (utilityInputFocused && keyCode == GLFW.GLFW_KEY_ENTER) {
            submitUtilityInput();
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            if (utilityPanel != null) {
                utilityPanel = null;
                utilityInputFocused = false;
                return true;
            }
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
        category.y = Math.max(48, Math.min(Math.max(48, height - HEADER_HEIGHT - rowHeight() - 18), category.y));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    private enum UtilityPanel {
        FRIENDS("Friends", "Manage your local friends list"),
        TARGETS("Targets", "Manage your local targets list"),
        PROFILES("Profiles", "Save and load module toggle states"),
        SETTINGS("Settings", "Customize the ClickGUI appearance");

        private final String label;
        private final String title;
        private final String subtitle;

        UtilityPanel(String title, String subtitle) {
            this.label = title;
            this.title = title;
            this.subtitle = subtitle;
        }
    }

    private static final class CategoryWindow {
        private final String name;
        private final String icon;
        private int x;
        private int y;
        private boolean expanded = true;
        private boolean pinned;
        private boolean positioned;
        private int scrollOffset;

        private CategoryWindow(String name, String icon) {
            this.name = name;
            this.icon = icon;
        }
    }
}
