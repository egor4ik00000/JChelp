package com.jcworld.rules;

import com.google.gson.Gson;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RulesScreen extends Screen {
    private record Rule(String id, String cat, String text, String penalty) {}

    private static final String[] TABS = {"Все", "Общие", "Общение", "Игра", "Донатеры"};
    private static final List<Rule> RULES = load();

    private final List<Rule> shown = new ArrayList<>();
    private TextFieldWidget search;
    private String tab = "Все";
    private String query = "";
    private double scroll;
    private int contentHeight;
    private int left, top, panelW, bottom;

    public RulesScreen() {
        super(Text.literal("Правила JCworld"));
    }

    private static List<Rule> load() {
        try (Reader reader = new InputStreamReader(
                RulesScreen.class.getResourceAsStream("/assets/jcrules/rules.json"), StandardCharsets.UTF_8)) {
            return List.of(new Gson().fromJson(reader, Rule[].class));
        } catch (Exception e) {
            return List.of(new Rule("!", "Общие", "Не удалось загрузить rules.json", "-"));
        }
    }

    @Override
    protected void init() {
        panelW = Math.min(width - 20, 460);
        left = (width - panelW) / 2;
        top = 70;
        bottom = height - 10;

        int tabW = panelW / TABS.length;
        for (int i = 0; i < TABS.length; i++) {
            String name = TABS[i];
            addDrawableChild(ButtonWidget.builder(Text.literal(name), b -> {
                tab = name;
                scroll = 0;
                filter();
            }).dimensions(left + i * tabW, 22, tabW - 2, 20).build());
        }

        search = new TextFieldWidget(textRenderer, left, 46, panelW - 2, 18, Text.literal("Поиск"));
        search.setPlaceholder(Text.literal("Поиск: номер, слово или наказание"));
        search.setText(query);
        search.setChangedListener(s -> {
            query = s;
            scroll = 0;
            filter();
        });
        addDrawableChild(search);
        filter();
    }

    private void filter() {
        shown.clear();
        String q = query.toLowerCase(Locale.ROOT).trim();
        for (Rule r : RULES) {
            if (!tab.equals("Все") && !tab.equals(r.cat())) continue;
            String all = (r.id() + " " + r.text() + " " + r.penalty()).toLowerCase(Locale.ROOT);
            if (all.contains(q)) shown.add(r);
        }
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFD75E);
        context.fill(left, top, left + panelW, bottom, 0xC0101018);
        context.enableScissor(left, top, left + panelW, bottom);

        int y = top + 4 - (int) scroll;
        int textW = panelW - 58;
        for (Rule r : shown) {
            List<OrderedText> text = textRenderer.wrapLines(Text.literal(r.text()), textW);
            List<OrderedText> penalty = textRenderer.wrapLines(Text.literal(r.penalty()), textW);
            int h = (text.size() + penalty.size()) * 10 + 10;

            context.fill(left + 4, y, left + panelW - 6, y + h - 2, 0x60303048);
            context.drawTextWithShadow(textRenderer, r.id(), left + 10, y + 4, 0xFF5EC8FF);

            int lineY = y + 4;
            for (OrderedText line : text) {
                context.drawTextWithShadow(textRenderer, line, left + 48, lineY, 0xFFFFFFFF);
                lineY += 10;
            }
            int color = r.penalty().startsWith("Бан") ? 0xFFFF6B6B
                    : r.penalty().startsWith("Мут") ? 0xFFFFC04D : 0xFFA0A0A0;
            for (OrderedText line : penalty) {
                context.drawTextWithShadow(textRenderer, line, left + 48, lineY, color);
                lineY += 10;
            }
            y += h;
        }
        contentHeight = y + (int) scroll - top;

        if (shown.isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, "Ничего не найдено", width / 2, top + 10, 0xFFA0A0A0);
        }
        context.disableScissor();

        int max = maxScroll();
        if (max > 0) {
            int view = bottom - top;
            int bar = Math.max(20, view * view / contentHeight);
            int barY = top + (int) ((view - bar) * scroll / max);
            context.fill(left + panelW - 4, barY, left + panelW - 1, barY + bar, 0xFFB0B0B0);
        }
    }

    private int maxScroll() {
        return Math.max(0, contentHeight - (bottom - top));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - vertical * 24));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!search.isFocused() && JcRulesClient.openKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
