package dev.hauntclient;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.EnumMap;
import java.util.Map;

public class HauntScreen extends Screen {
    private static final int ORANGE = 0xFF9B42FF;
    private static final int GOLD = 0xFFE0B5FF;
    private static final int PANEL = 0xF00B0715;
    private static final int CARD = 0xFF171124;
    private static final int CARD_HOVER = 0xFF2A1740;
    private static final int MUTED = 0xFFBDA9D5;
    private static final int WHITE = 0xFFF8EEFF;
    private static final int PURPLE = 0xFFB56BFF;

    private HauntModules.Category selected = HauntModules.Category.HUD;
    private String search = "";
    private double scrollOffset = 0;
    private HauntModules.Module bindingModule = null;
    private final Map<HauntModules.Module, int[]> moduleOffsets = new EnumMap<>(HauntModules.Module.class);
    private HauntModules.Module pressedModule = null;
    private double pressMouseX, pressMouseY;
    private int lastDragX, lastDragY;
    private boolean moduleWasDragged = false;

    public HauntScreen() { super(Text.literal("HauntClient")); }

    private String categoryTitle(HauntModules.Category category) {
        return switch (category) {
            case HUD -> "EKRAN";
            case RENDER -> "RENDEROWANIE";
            case PLAYER -> "GRACZ";
            case MOVEMENT -> "RUCH";
            case WORLD -> "ŚWIAT";
            case COMBAT -> "WALKA";
        };
    }

    private List<HauntModules.Module> visibleModules() {
        List<HauntModules.Module> list = new ArrayList<>();
        String query = search.toLowerCase(Locale.ROOT);
        for (HauntModules.Module module : HauntModules.Module.values()) {
            if (module.category != selected) continue;
            if (!query.isEmpty()
                && !module.title.toLowerCase(Locale.ROOT).contains(query)
                && !module.description.toLowerCase(Locale.ROOT).contains(query)) continue;
            list.add(module);
        }
        return list;
    }

    private void drawPumpkin(DrawContext ctx, int x, int y, int scale) {
        int s = scale;
        // Pixel-art pumpkin: warm body, ribs, stem and a tiny carved face.
        ctx.fill(x + 2*s, y, x + 5*s, y + s, 0xFF688D3B);
        ctx.fill(x + s, y + s, x + 6*s, y + 2*s, GOLD);
        ctx.fill(x, y + 2*s, x + 7*s, y + 5*s, ORANGE);
        ctx.fill(x + s, y + 5*s, x + 6*s, y + 6*s, 0xFFE66C1E);
        ctx.fill(x + 2*s, y + 2*s, x + 3*s, y + 5*s, 0xFFFFB044);
        ctx.fill(x + 4*s, y + 2*s, x + 5*s, y + 5*s, 0xFFFFB044);
        ctx.fill(x + 2*s, y + 3*s, x + 3*s, y + 4*s, 0xFF382039);
        ctx.fill(x + 4*s, y + 3*s, x + 5*s, y + 4*s, 0xFF382039);
        ctx.fill(x + 3*s, y + 4*s, x + 4*s, y + 5*s, 0xFF382039);
    }

    // Small-radius rounded surfaces keep the UI soft without relying on texture assets.
    private void rounded(DrawContext ctx, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        int radius = Math.max(1, Math.min(r, Math.min(w, h) / 2));
        ctx.fill(x + radius, y, x + w - radius, y + h, color);
        for (int i = 0; i < radius; i++) {
            int inset = radius - i - 1;
            ctx.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            ctx.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, color);
        }
    }

    private int mix(int from, int to, float amount) {
        float t = Math.max(0.0F, Math.min(1.0F, amount));
        int a = Math.round(((from >>> 24) & 255) * (1 - t) + ((to >>> 24) & 255) * t);
        int r = Math.round(((from >>> 16) & 255) * (1 - t) + ((to >>> 16) & 255) * t);
        int g = Math.round(((from >>> 8) & 255) * (1 - t) + ((to >>> 8) & 255) * t);
        int b = Math.round((from & 255) * (1 - t) + (to & 255) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void drawStar(DrawContext ctx, int x, int y, int color) {
        ctx.fill(x, y, x + 2, y + 2, color);
        ctx.fill(x - 2, y + 1, x + 4, y + 2, color);
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        int w = Math.min(660, width - 20), h = Math.min(390, height - 20);
        int x = (width - w) / 2, y = (height - h) / 2;
        int side = 142;
        rounded(ctx, x - 4, y - 4, w + 8, h + 8, 12, 0xFF38234C);
        rounded(ctx, x, y, w, h, 10, PANEL);
        rounded(ctx, x + 1, y + 1, w - 2, 65, 9, 0xFF21172F);
        rounded(ctx, x + 1, y + 62, w - 2, 3, 1, 0xFFB65D37);
        rounded(ctx, x + 1, y + 66, side, h - 67, 7, 0xFF171323);
        drawPumpkin(ctx, x + 16, y + 16, 4);
        ctx.drawText(textRenderer, "HAUNT CLIENT", x + 62, y + 16, WHITE, true);
        ctx.drawText(textRenderer, "FIOLETOWA EDYCJA  /  1.21.4", x + 63, y + 31, GOLD, false);
        ctx.drawText(textRenderer, "WYGLĄD KLIENTA", x + 63, y + 45, MUTED, false);
        drawStar(ctx, x + w - 105, y + 19, GOLD);
        drawStar(ctx, x + w - 83, y + 39, PURPLE);
        drawPumpkin(ctx, x + w - 48, y + 18, 3);

        ctx.drawText(textRenderer, "HAUNT CLIENT", x + 17, y + 83, GOLD, true);
        int catY = y + 101;
        for (HauntModules.Category category : HauntModules.Category.values()) {
            boolean active = category == selected;
            int top = catY;
            boolean hover = mouseX >= x + 10 && mouseX <= x + side - 10
                && mouseY >= top && mouseY <= top + 20;
            rounded(ctx, x + 9, top, side - 18, 21, 7,
                active ? 0xFF65405B : (hover ? 0xFF352941 : 0xFF211B30));
            if (active) rounded(ctx, x + 12, top + 4, 3, 13, 2, ORANGE);
            ctx.drawText(textRenderer, categoryTitle(category), x + 22, top + 7,
                active ? WHITE : MUTED, active);
            catY += 25;
        }

        int mainX = x + side + 14;
        int mainW = w - side - 28;
        ctx.drawText(textRenderer, selected.name() + " — MODUŁY", mainX, y + 83, WHITE, true);
        ctx.drawText(textRenderer, "Zarządzaj modułami i efektami wizualnymi.", mainX, y + 98, MUTED, false);
        rounded(ctx, mainX, y + 118, mainW, 26, 7, 0xFF100D19);
        rounded(ctx, mainX + 1, y + 119, 3, 24, 2, ORANGE);
        ctx.drawText(textRenderer, search.isEmpty() ? "⌕  SEARCH — MODUŁY..." : "⌕  " + search + "_",
            mainX + 10, y + 127, search.isEmpty() ? MUTED : WHITE, false);
        ctx.drawText(textRenderer, "WPISZ, ABY FILTROWAĆ", mainX + mainW - 94, y + 127, 0xFF766985, false);

        List<HauntModules.Module> modules = visibleModules();
        int cardW = (mainW - 8) / 2;
        int listTop = y + 151;
        int listBottom = y + h - 29;
        int listHeight = Math.max(0, listBottom - listTop);
        int rows = (modules.size() + 1) / 2;
        int contentHeight = Math.max(0, rows * 49 - 7);
        double maxScroll = Math.max(0, contentHeight - listHeight);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));
        ctx.enableScissor(mainX, listTop, mainX + mainW, listBottom);
        for (int i = 0; i < modules.size(); i++) {
            HauntModules.Module module = modules.get(i);
            int col = i % 2, row = i / 2;
            int[] offset = moduleOffsets.getOrDefault(module, new int[] {0, 0});
            int left = mainX + col * (cardW + 8) + offset[0];
            int top = (int)(y + 151 + row * 49 - scrollOffset) + offset[1];
            int right = left + cardW;
            boolean hover = mouseX >= left && mouseX <= right && mouseY >= top && mouseY <= top + 42;
            boolean enabled = HauntModules.isEnabled(module);
            rounded(ctx, left, top, cardW, 43, 8,
                hover ? 0xFF352941 : CARD);
            rounded(ctx, left + 1, top + 5, 3, 33, 2,
                enabled ? ORANGE : 0xFF55465F);
            ctx.drawText(textRenderer, module.title, left + 9, top + 6, WHITE, true);
            String desc = module.description;
            int maxDesc = cardW - 60;
            while (textRenderer.getWidth(desc) > maxDesc && desc.length() > 4)
                desc = desc.substring(0, desc.length() - 4) + "...";
            ctx.drawText(textRenderer, desc, left + 9, top + 20, MUTED, false);
            int bx = right - 36;
            rounded(ctx, bx, top + 12, 27, 16, 8,
                enabled ? 0xFFB65D37 : 0xFF51465A);
            // Rounded toggle thumb, fully contained by its track.
            int thumbLeft = enabled ? bx + 14 : bx + 2;
            rounded(ctx, thumbLeft, top + 14, 11, 12, 6, WHITE);
            // Compact clickable bind field, similar to the keybind capture UI in client menus.
            int bindLeft = left + 8;
            int bindRight = right - 8;
            rounded(ctx, bindLeft, top + 29, bindRight - bindLeft, 11, 5,
                bindingModule == module ? 0xFF57334F : 0xFF15111F);
            rounded(ctx, bindLeft + 1, top + 31, 2, 7, 1,
                bindingModule == module ? GOLD : 0xFF6C587D);
            String bindLabel = bindingModule == module
                ? "OCZEKIWANIE... NACIŚNIJ KLAWISZ"
                : "SKRÓT  [" + HauntClient.getModuleBindName(module) + "]";
            ctx.drawText(textRenderer, bindLabel, bindLeft + 6, top + 31,
                bindingModule == module ? GOLD : 0xFFB7A9C8, false);
        }

        if (modules.isEmpty())
            ctx.drawCenteredTextWithShadow(textRenderer, "NIE ZNALEZIONO MODUŁÓW",
                mainX + mainW / 2, y + 190, MUTED);
        ctx.disableScissor();

        rounded(ctx, x + 1, y + h - 30, w - 2, 29, 7, 0xFF171323);
        drawPumpkin(ctx, x + 14, y + h - 23, 2);
        ctx.drawText(textRenderer, "LEWY: WŁĄCZ/WYŁĄCZ  •  KLIKNIJ POLE SKRÓTU: USTAW KLAWISZ  •  ESC: ZAMKNIJ",
            x + 37, y + h - 19, MUTED, false);
        ctx.drawText(textRenderer, "HAUNTCLIENT  •  FIOLETOWY MOTYW",
            x + w - 204, y + h - 19, 0xFFB77A58, false);
        super.render(ctx, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int w = Math.min(660, width - 20), h = Math.min(390, height - 20);
        int x = (width - w) / 2, y = (height - h) / 2;
        int side = 142;
        if (button == 0) {
            int catY = y + 101;
            for (HauntModules.Category category : HauntModules.Category.values()) {
                if (mx >= x + 10 && mx <= x + side - 10 && my >= catY && my <= catY + 20) {
                    selected = category; scrollOffset = 0; return true;
                }
                catY += 25;
            }
        }
        int mainX = x + side + 14;
        int mainW = w - side - 28;
        List<HauntModules.Module> modules = visibleModules();
        int cardW = (mainW - 8) / 2;
        int listTop = y + 151, listBottom = y + h - 29;
        int rows = (modules.size() + 1) / 2;
        int contentHeight = Math.max(0, rows * 49 - 7);
        int listHeight = Math.max(0, listBottom - listTop);
        scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, contentHeight - listHeight)));
        for (int i = 0; i < modules.size(); i++) {
            HauntModules.Module module = modules.get(i);
            int col = i % 2, row = i / 2;
            int[] offset = moduleOffsets.getOrDefault(module, new int[] {0, 0});
            int left = mainX + col * (cardW + 8) + offset[0];
            int top = (int)(y + 151 + row * 49 - scrollOffset) + offset[1];
            if (my < listTop || my > listBottom || mx < left || mx > left + cardW || my < top || my > top + 42) continue;
            if (button == 2 || (button == 0 && my >= top + 28 && my <= top + 41)) {
                bindingModule = module; return true;
            }
            if (button == 1 && module == HauntModules.Module.XRAY) {
                client.setScreen(new XrayBlockScreen(this)); return true;
            }
            if (button == 1 && module == HauntModules.Module.ITEM_ESP) {
                HauntModules.cycleItemEspColor(); return true;
            }
            if (button == 1 && module == HauntModules.Module.TRACERS) {
                HauntModules.cycleTracerTarget(); return true;
            }
            if (button == 0) {
                pressedModule = module; pressMouseX = mx; pressMouseY = my;
                lastDragX = (int) mx; lastDragY = (int) my; moduleWasDragged = false;
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double deltaX, double deltaY) {
        if (button == 0 && pressedModule != null) {
            if (Math.abs(mouseX - pressMouseX) + Math.abs(mouseY - pressMouseY) > 4) moduleWasDragged = true;
            if (moduleWasDragged) {
                int[] offset = moduleOffsets.computeIfAbsent(pressedModule, key -> new int[] {0, 0});
                offset[0] += (int) mouseX - lastDragX;
                offset[1] += (int) mouseY - lastDragY;
                lastDragX = (int) mouseX; lastDragY = (int) mouseY;
            }
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && pressedModule != null) {
            if (!moduleWasDragged) HauntModules.toggle(pressedModule);
            pressedModule = null; moduleWasDragged = false;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        int w = Math.min(660, width - 20), h = Math.min(390, height - 20);
        int x = (width - w) / 2, y = (height - h) / 2;
        int mainX = x + 142 + 14;
        int mainW = w - 142 - 28;
        int listTop = y + 151;
        int listBottom = y + h - 29;
        if (mouseX >= mainX && mouseX <= mainX + mainW && mouseY >= listTop && mouseY <= listBottom) {
            int rows = (visibleModules().size() + 1) / 2;
            int contentHeight = Math.max(0, rows * 49 - 7);
            int listHeight = Math.max(0, listBottom - listTop);
            double maxScroll = Math.max(0, contentHeight - listHeight);
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - verticalAmount * 42));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (!Character.isISOControl(chr) && search.length() < 24) {
            search += chr;
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // While assigning a bind, capture the next key instead of treating it as search input.
        if (bindingModule != null) {
            if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                bindingModule = null;
                return true;
            }
            HauntClient.setModuleBind(bindingModule, keyCode, scanCode);
            bindingModule = null;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override public boolean shouldPause() { return false; }
}
