package com.teamwizardry.refraction.client.gui.book;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.api.recipe.AssemblyBehaviors;
import com.teamwizardry.refraction.api.recipe.AssemblyRecipe;
import com.teamwizardry.refraction.api.recipe.ColorConsumingBehavior;
import com.teamwizardry.refraction.api.recipe.IAssemblyBehavior;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * The in-game guide book ("Information Tablet").
 *
 * <p>Rendered as a two-page holographic tech panel (drawn procedurally — no book texture).
 * Every state (categories, chapter lists, chapter content) is flowed into fixed-height pages and
 * shown as a spread of two pages at once; the mouse wheel, arrow keys and the ◀/▶ controls flip
 * spreads, so nothing can run off the page. Long chapter titles are ellipsized to the page width.</p>
 */
@OnlyIn(Dist.CLIENT)
public class GuideBookScreen extends Screen {

    // Sized so the longest bold chapter title ("Laser / Electric Laser", ~165px with the bullet)
    // fits a page without ellipsizing, while the casing still fits a 427x240 screen (854x480 @ GUI 2).
    private static final int BG_WIDTH = 400;
    private static final int BG_HEIGHT = 230;
    private static final int PAGE_WIDTH = 178;
    private static final int PAGE_HEIGHT = 174;
    private static final int PAGE_TOP = 28;
    private static final int PAGE_LEFT = 16;

    // Dark "hard-light console" palette.
    private static final int COLOR_CASING = 0xFF12161C;
    private static final int COLOR_CASING_EDGE = 0x8830C8E8;
    private static final int COLOR_PAGE_BG = 0xFF1A222B;
    private static final int COLOR_PAGE_EDGE = 0x4430C8E8;
    private static final int COLOR_TEXT = 0xFFD9E6F2;
    private static final int COLOR_LINK = 0xFF53D7FF;
    private static final int COLOR_LINK_HOVER = 0xFFFFDB6E;
    private static final int COLOR_SUBTLE = 0xFF8399AB;
    private static final int COLOR_RULE = 0x6653D7FF;
    private static final int COLOR_HOVER_FILL = 0x2230C8E8;
    private static final int COLOR_RECIPE_FILL = 0x2230C8E8;
    private static final int COLOR_PICTURE_EDGE = 0xFF2C3B49;

    private static List<CategoryInfo> categories;
    private static Map<String, EntryInfo> entries;
    private static final Map<String, int[]> PNG_SIZES = new HashMap<>();

    private State state = State.CATEGORIES;
    private int selectedCategory = -1;
    @Nullable
    private String selectedEntryId;
    /** Index of the visible spread (pair of pages); the left page is {@code spread * 2}. */
    private int spread;

    /** Current state's content flowed into fixed-height pages. */
    private final List<List<PageBlock>> pages = new ArrayList<>();
    /** Clickable regions, rebuilt every frame while drawing. */
    private final List<LinkRow> links = new ArrayList<>();

    public GuideBookScreen() {
        super(Component.translatable("refraction.book.name"));
        if (categories == null) loadData();
    }

    @Override
    protected void init() {
        super.init();
        rebuildPages();
    }

    // ─── Data model ───────────────────────────────────────────────────────────

    private record CategoryInfo(String title, String description, List<String> entryIds) {
    }

    private record EntryInfo(String title, String description, List<ContentPart> content) {
    }

    private enum ContentType {TEXT, TEXTMODULAR, RECIPE, PICTURE}

    private record ContentPart(ContentType type, String langKey, String extra1, String subtext) {
        static ContentPart text(String langKey) {
            return new ContentPart(ContentType.TEXT, langKey, null, null);
        }

        static ContentPart textModular(String langKey) {
            return new ContentPart(ContentType.TEXTMODULAR, langKey, null, null);
        }

        static ContentPart recipe(String recipeId, String subtext) {
            return new ContentPart(ContentType.RECIPE, null, recipeId, subtext);
        }

        static ContentPart picture(String texturePath, String subtext) {
            return new ContentPart(ContentType.PICTURE, null, texturePath, subtext);
        }
    }

    // ─── Page layout blocks ───────────────────────────────────────────────────

    private interface PageBlock {
        int height();

        void draw(GuiGraphics graphics, Font font, int x, int y);
    }

    private record TextLine(Component line) implements PageBlock {
        public int height() {
            return 9;
        }

        public void draw(GuiGraphics graphics, Font font, int x, int y) {
            graphics.drawString(font, line, x, y, COLOR_TEXT, false);
        }
    }

    private record Heading(Component line) implements PageBlock {
        public int height() {
            return 11;
        }

        public void draw(GuiGraphics graphics, Font font, int x, int y) {
            graphics.drawString(font, line, x + (PAGE_WIDTH - font.width(line)) / 2, y, COLOR_TEXT, false);
        }
    }

    private record Spacer(int height) implements PageBlock {
        public void draw(GuiGraphics graphics, Font font, int x, int y) {
        }
    }

    private record Rule() implements PageBlock {
        public int height() {
            return 5;
        }

        public void draw(GuiGraphics graphics, Font font, int x, int y) {
            graphics.fill(x + 4, y + 2, x + PAGE_WIDTH - 4, y + 3, COLOR_RULE);
        }
    }

    private record Picture(ResourceLocation texture, int texW, int texH, int drawW, int drawH,
                           @Nullable String subtext) implements PageBlock {
        public int height() {
            return drawH + (subtext != null && !subtext.isEmpty() ? 11 : 0) + 4;
        }

        public void draw(GuiGraphics graphics, Font font, int x, int y) {
            int ix = x + (PAGE_WIDTH - drawW) / 2;
            graphics.fill(ix - 1, y - 1, ix + drawW + 1, y + drawH + 1, COLOR_PICTURE_EDGE);
            graphics.blit(texture, ix, y, drawW, drawH, 0f, 0f, texW, texH, texW, texH);
            if (subtext != null && !subtext.isEmpty()) {
                Component cap = Component.literal(subtext).withStyle(s -> s.withItalic(true));
                int w = font.width(cap);
                graphics.drawString(font, cap, x + (PAGE_WIDTH - w) / 2, y + drawH + 3, COLOR_SUBTLE, false);
            }
        }
    }

    private record RecipeLine(ItemStack result, Component label) implements PageBlock {
        public int height() {
            return 20;
        }

        public void draw(GuiGraphics graphics, Font font, int x, int y) {
            graphics.fill(x, y, x + PAGE_WIDTH, y + 18, COLOR_RECIPE_FILL);
            if (!result.isEmpty()) graphics.renderItem(result, x + 1, y + 1);
            graphics.drawString(font, label, x + 20, y + 5, COLOR_TEXT, false);
        }
    }

    /** A clickable navigation row; registers its on-screen rect while drawing. */
    private final class LinkBlock implements PageBlock {
        final Component label;
        final Runnable onClick;

        LinkBlock(Component label, Runnable onClick) {
            this.label = label;
            this.onClick = onClick;
        }

        public int height() {
            return 13;
        }

        public void draw(GuiGraphics graphics, Font font, int x, int y) {
            LinkRow row = new LinkRow(x, y, PAGE_WIDTH, 12, onClick);
            links.add(row);
            boolean hover = row.hover(lastMouseX, lastMouseY);
            if (hover)
                graphics.fill(x - 2, y - 2, x + PAGE_WIDTH + 2, y + 10, COLOR_HOVER_FILL);
            String text = (hover ? "▸ " : "• ") + label.getString();
            graphics.drawString(font, ellipsize(font, text, PAGE_WIDTH - 2), x, y,
                    hover ? COLOR_LINK_HOVER : COLOR_LINK, false);
        }
    }

    /** A clickable screen region (built from LinkBlocks and the fixed chrome controls). */
    private static final class LinkRow {
        final int x, y, w, h;
        final Runnable onClick;

        LinkRow(int x, int y, int w, int h, Runnable onClick) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
            this.onClick = onClick;
        }

        boolean hover(double mx, double my) {
            return mx >= x && mx < x + w && my >= y && my < y + h;
        }
    }

    // ─── Data loading ─────────────────────────────────────────────────────────

    private static void loadData() {
        categories = new ArrayList<>();
        entries = new LinkedHashMap<>();

        JsonObject bookJson = loadJson(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "book/book.json"));
        if (bookJson == null) return;

        JsonArray cats = bookJson.getAsJsonArray("categories");
        if (cats == null) return;

        for (JsonElement catEl : cats) {
            JsonObject catObj = catEl.getAsJsonObject();
            String title = catObj.get("title").getAsString();
            String desc = getString(catObj, "description");
            List<String> entryIds = new ArrayList<>();
            JsonArray entriesArr = catObj.getAsJsonArray("entries");
            if (entriesArr != null) {
                for (JsonElement e : entriesArr) {
                    entryIds.add(e.getAsString());
                }
            }
            categories.add(new CategoryInfo(title, desc, entryIds));

            for (String entryRef : entryIds) {
                if (entries.containsKey(entryRef)) continue;
                ResourceLocation entryLoc = ResourceLocation.parse(entryRef);
                String path = "book/" + entryLoc.getPath() + ".json";
                JsonObject entryJson = loadJson(ResourceLocation.fromNamespaceAndPath(entryLoc.getNamespace(), path));
                if (entryJson == null) continue;

                String eTitle = getString(entryJson, "title");
                String eDesc = getString(entryJson, "description");
                List<ContentPart> content = new ArrayList<>();

                JsonArray contentArr = entryJson.getAsJsonArray("content");
                if (contentArr != null) {
                    for (JsonElement c : contentArr) {
                        if (c.isJsonPrimitive()) {
                            content.add(ContentPart.text(c.getAsString()));
                        } else if (c.isJsonObject()) {
                            JsonObject obj = c.getAsJsonObject();
                            String type = obj.get("type").getAsString();
                            switch (type) {
                                case "textmodular" -> content.add(ContentPart.textModular(obj.get("text").getAsString()));
                                case "recipe" -> content.add(ContentPart.recipe(
                                        obj.get("recipe").getAsString(),
                                        getString(obj, "subtext")));
                                case "picture" -> content.add(ContentPart.picture(
                                        obj.get("picture").getAsString(),
                                        getString(obj, "subtext")));
                            }
                        }
                    }
                }
                entries.put(entryRef, new EntryInfo(eTitle, eDesc, content));
            }
        }
    }

    @Nullable
    private static JsonObject loadJson(ResourceLocation loc) {
        try {
            Optional<Resource> opt = Minecraft.getInstance().getResourceManager().getResource(loc);
            if (opt.isEmpty()) return null;
            try (InputStream is = opt.get().open();
                 BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                return new Gson().fromJson(reader, JsonObject.class);
            }
        } catch (IOException e) {
            return null;
        }
    }

    private static String getString(JsonObject obj, String key) {
        JsonElement el = obj.get(key);
        return el != null && el.isJsonPrimitive() ? el.getAsString() : "";
    }

    /**
     * Reads a PNG's width/height straight from its IHDR chunk so pictures can be laid out at the
     * correct aspect ratio without decoding the image.
     */
    private static int[] pngSize(ResourceLocation file) {
        return PNG_SIZES.computeIfAbsent(file.toString(), k -> {
            try {
                Optional<Resource> opt = Minecraft.getInstance().getResourceManager().getResource(file);
                if (opt.isPresent()) {
                    try (InputStream is = opt.get().open()) {
                        byte[] header = is.readNBytes(24);
                        if (header.length == 24) {
                            int w = ((header[16] & 0xFF) << 24) | ((header[17] & 0xFF) << 16) | ((header[18] & 0xFF) << 8) | (header[19] & 0xFF);
                            int h = ((header[20] & 0xFF) << 24) | ((header[21] & 0xFF) << 16) | ((header[22] & 0xFF) << 8) | (header[23] & 0xFF);
                            return new int[]{w, h};
                        }
                    }
                }
            } catch (IOException ignored) {
            }
            return new int[]{128, 128};
        });
    }

    // ─── Navigation ───────────────────────────────────────────────────────────

    private void showCategories() {
        state = State.CATEGORIES;
        selectedCategory = -1;
        selectedEntryId = null;
        spread = 0;
        rebuildPages();
    }

    private void showEntries(int catIndex) {
        state = State.ENTRIES;
        selectedCategory = catIndex;
        selectedEntryId = null;
        spread = 0;
        rebuildPages();
    }

    private void showContent(String entryId) {
        state = State.CONTENT;
        selectedEntryId = entryId;
        spread = 0;
        rebuildPages();
    }

    // ─── Page building ────────────────────────────────────────────────────────

    /** Builds the current state's block list and flows it into {@link #pages}. */
    private void rebuildPages() {
        List<PageBlock> blocks = new ArrayList<>();
        switch (state) {
            case CATEGORIES -> {
                blocks.add(new Heading(Component.translatable("refraction.book.name").plainCopy().withStyle(s -> s.withBold(true))));
                blocks.add(new Rule());
                blocks.add(new Spacer(4));
                for (int i = 0; i < categories.size(); i++) {
                    int idx = i;
                    CategoryInfo cat = categories.get(i);
                    blocks.add(new LinkBlock(Component.translatable(cat.title), () -> showEntries(idx)));
                }
            }
            case ENTRIES -> {
                if (selectedCategory < 0 || selectedCategory >= categories.size()) {
                    showCategories();
                    return;
                }
                CategoryInfo cat = categories.get(selectedCategory);
                blocks.add(new Heading(Component.translatable(cat.title).plainCopy().withStyle(s -> s.withBold(true))));
                blocks.add(new Rule());
                blocks.add(new Spacer(4));
                for (String entryId : cat.entryIds) {
                    EntryInfo entry = entries.get(entryId);
                    if (entry == null) continue;
                    String eid = entryId;
                    blocks.add(new LinkBlock(Component.translatable(entry.title).plainCopy(), () -> showContent(eid)));
                }
            }
            case CONTENT -> {
                EntryInfo entry = selectedEntryId != null ? entries.get(selectedEntryId) : null;
                if (entry == null) break;

                Component title = Component.translatable(entry.title).plainCopy().withStyle(s -> s.withBold(true));
                for (Component line : wrapText(title.getString())) blocks.add(new TextLine(line));
                blocks.add(new Rule());
                blocks.add(new Spacer(2));

                for (ContentPart part : entry.content) {
                    switch (part.type) {
                        case TEXT -> {
                            String translated = Component.translatable(part.langKey).getString();
                            for (Component line : wrapText(translated)) blocks.add(new TextLine(line));
                            blocks.add(new Spacer(4));
                        }
                        case TEXTMODULAR -> {
                            String processed = processTextModular(Component.translatable(part.langKey).getString());
                            for (Component line : wrapText(processed)) blocks.add(new TextLine(line));
                            blocks.add(new Spacer(4));
                        }
                        case RECIPE -> {
                            ItemStack result = resolveRecipeResult(part.extra1);
                            String name = part.subtext != null && !part.subtext.isEmpty() ? part.subtext
                                    : (!result.isEmpty() ? result.getHoverName().getString() : part.extra1);
                            blocks.add(new RecipeLine(result, Component.literal(name)));
                            blocks.add(new Spacer(3));
                        }
                        case PICTURE -> {
                            // "refraction:textures/gui/tabletimages/foo.png"
                            ResourceLocation tex = ResourceLocation.parse(part.extra1);
                            int[] size = pngSize(tex);
                            int drawW = Math.min(PAGE_WIDTH - 4, size[0]);
                            int drawH = Math.max(1, size[1] * drawW / Math.max(1, size[0]));
                            // Never let a picture exceed one page (keep room for the caption).
                            int maxH = PAGE_HEIGHT - 20;
                            if (drawH > maxH) {
                                drawW = Math.max(1, drawW * maxH / drawH);
                                drawH = maxH;
                            }
                            blocks.add(new Picture(tex, size[0], size[1], drawW, drawH, part.subtext));
                            blocks.add(new Spacer(3));
                        }
                    }
                }
            }
        }

        pages.clear();
        List<PageBlock> page = new ArrayList<>();
        int used = 0;
        for (PageBlock block : blocks) {
            int h = block.height();
            if (used > 0 && used + h > PAGE_HEIGHT) {
                pages.add(page);
                page = new ArrayList<>();
                used = 0;
            }
            page.add(block);
            used += h;
        }
        if (!page.isEmpty()) pages.add(page);
        if (pages.isEmpty()) pages.add(new ArrayList<>());
        spread = Math.min(spread, maxSpread());
    }

    private int maxSpread() {
        return Math.max(0, (pages.size() - 1) / 2);
    }

    /** Looks up an assembly behavior or vanilla recipe id and returns its result item for display. */
    private ItemStack resolveRecipeResult(@Nullable String recipeId) {
        if (recipeId == null) return ItemStack.EMPTY;
        IAssemblyBehavior behavior = AssemblyBehaviors.getBehaviors().get(recipeId);
        if (behavior instanceof AssemblyRecipe recipe) return recipe.getResult();
        if (behavior instanceof ColorConsumingBehavior recipe) return recipe.getResult();
        if (minecraft != null && minecraft.level != null) {
            Optional<? extends net.minecraft.world.item.crafting.RecipeHolder<?>> vanilla = minecraft.level.getRecipeManager().byKey(ResourceLocation.parse(recipeId));
            if (vanilla.isPresent()) return vanilla.get().value().getResultItem(minecraft.level.registryAccess());
        }
        return ItemStack.EMPTY;
    }

    private List<Component> wrapText(String text) {
        text = text.replace("<br>", "\n").replace("<br/>", "\n")
                // Dark-blue legacy codes are unreadable on the dark console; brighten them.
                .replace("§1", "§b");
        List<Component> out = new ArrayList<>();
        font.getSplitter().splitLines(text, PAGE_WIDTH, Style.EMPTY)
                .forEach(t -> out.add(Component.literal(t.getString())));
        return out;
    }

    private static String processTextModular(String text) {
        String playerName = Minecraft.getInstance().player != null
                ? Minecraft.getInstance().player.getDisplayName().getString() : "Player";
        return text.replace("[player]", playerName);
    }

    private static String ellipsize(Font font, String text, int maxWidth) {
        if (font.width(text) <= maxWidth) return text;
        String out = text;
        while (!out.isEmpty() && font.width(out + "…") > maxWidth)
            out = out.substring(0, out.length() - 1);
        return out + "…";
    }

    // ─── Rendering ────────────────────────────────────────────────────────────

    private int lastMouseX, lastMouseY;

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        lastMouseX = mouseX;
        lastMouseY = mouseY;
        renderBackground(graphics, 0, 0, 0);

        int bx = (width - BG_WIDTH) / 2;
        int by = (height - BG_HEIGHT) / 2;
        drawTechBackground(graphics, bx, by);

        links.clear();

        // Back link (top-left of the casing).
        if (state != State.CATEGORIES) {
            Component label = Component.literal("« ").append(Component.translatable("gui.back"));
            LinkRow back = new LinkRow(bx + PAGE_LEFT, by + 12, font.width(label) + 4, 10, () -> {
                if (state == State.CONTENT && selectedCategory >= 0) showEntries(selectedCategory);
                else showCategories();
            });
            links.add(back);
            graphics.drawString(font, label, back.x, back.y,
                    back.hover(mouseX, mouseY) ? COLOR_LINK_HOVER : COLOR_SUBTLE, false);
        }

        // The two visible pages of the current spread.
        for (int side = 0; side < 2; side++) {
            int pageIndex = spread * 2 + side;
            int px = bx + (side == 0 ? PAGE_LEFT : BG_WIDTH - PAGE_LEFT - PAGE_WIDTH);
            int py = by + PAGE_TOP;
            if (pageIndex >= pages.size()) continue;

            graphics.enableScissor(px - 2, py - 2, px + PAGE_WIDTH + 2, py + PAGE_HEIGHT + 2);
            int y = py;
            for (PageBlock block : pages.get(pageIndex)) {
                block.draw(graphics, font, px, y);
                y += block.height();
            }
            graphics.disableScissor();

            // Page number under each page.
            String num = String.valueOf(pageIndex + 1);
            graphics.drawString(font, num, px + (PAGE_WIDTH - font.width(num)) / 2,
                    py + PAGE_HEIGHT + 6, COLOR_SUBTLE, false);
        }

        // Spread flip controls.
        if (maxSpread() > 0) {
            int controlsY = by + PAGE_TOP + PAGE_HEIGHT + 6;
            if (spread > 0) {
                LinkRow prev = new LinkRow(bx + BG_WIDTH / 2 - 24, controlsY, 12, 10, () -> flip(-1));
                links.add(prev);
                graphics.drawString(font, "◀", prev.x, prev.y,
                        prev.hover(mouseX, mouseY) ? COLOR_LINK_HOVER : COLOR_LINK, false);
            }
            if (spread < maxSpread()) {
                LinkRow next = new LinkRow(bx + BG_WIDTH / 2 + 14, controlsY, 12, 10, () -> flip(1));
                links.add(next);
                graphics.drawString(font, "▶", next.x, next.y,
                        next.hover(mouseX, mouseY) ? COLOR_LINK_HOVER : COLOR_LINK, false);
            }
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** Procedural "hard-light console" chrome: dark casing, glowing edges, two page panels. */
    private void drawTechBackground(GuiGraphics graphics, int bx, int by) {
        // Casing with a subtle cyan outline and corner ticks.
        graphics.fill(bx - 4, by - 4, bx + BG_WIDTH + 4, by + BG_HEIGHT + 4, COLOR_CASING);
        graphics.fill(bx - 4, by - 4, bx + BG_WIDTH + 4, by - 3, COLOR_CASING_EDGE);
        graphics.fill(bx - 4, by + BG_HEIGHT + 3, bx + BG_WIDTH + 4, by + BG_HEIGHT + 4, COLOR_CASING_EDGE);
        graphics.fill(bx - 4, by - 4, bx - 3, by + BG_HEIGHT + 4, COLOR_CASING_EDGE);
        graphics.fill(bx + BG_WIDTH + 3, by - 4, bx + BG_WIDTH + 4, by + BG_HEIGHT + 4, COLOR_CASING_EDGE);
        for (int[] c : new int[][]{{bx - 4, by - 4}, {bx + BG_WIDTH - 4, by - 4},
                {bx - 4, by + BG_HEIGHT - 4}, {bx + BG_WIDTH - 4, by + BG_HEIGHT - 4}}) {
            graphics.fill(c[0], c[1], c[0] + 8, c[1] + 8, COLOR_CASING_EDGE);
            graphics.fill(c[0] + 1, c[1] + 1, c[0] + 7, c[1] + 7, COLOR_CASING);
        }

        // Header strip.
        graphics.fill(bx + PAGE_LEFT, by + 24, bx + BG_WIDTH - PAGE_LEFT, by + 25, COLOR_CASING_EDGE);

        // Page panels + central hinge.
        for (int side = 0; side < 2; side++) {
            int px = bx + (side == 0 ? PAGE_LEFT : BG_WIDTH - PAGE_LEFT - PAGE_WIDTH);
            int py = by + PAGE_TOP;
            graphics.fill(px - 4, py - 4, px + PAGE_WIDTH + 4, py + PAGE_HEIGHT + 4, COLOR_PAGE_BG);
            graphics.fill(px - 4, py - 4, px + PAGE_WIDTH + 4, py - 3, COLOR_PAGE_EDGE);
            graphics.fill(px - 4, py + PAGE_HEIGHT + 3, px + PAGE_WIDTH + 4, py + PAGE_HEIGHT + 4, COLOR_PAGE_EDGE);
            graphics.fill(px - 4, py - 4, px - 3, py + PAGE_HEIGHT + 4, COLOR_PAGE_EDGE);
            graphics.fill(px + PAGE_WIDTH + 3, py - 4, px + PAGE_WIDTH + 4, py + PAGE_HEIGHT + 4, COLOR_PAGE_EDGE);
        }
        graphics.fill(bx + BG_WIDTH / 2, by + PAGE_TOP - 4, bx + BG_WIDTH / 2 + 1,
                by + PAGE_TOP + PAGE_HEIGHT + 4, COLOR_CASING_EDGE);
    }

    private void flip(int dir) {
        spread = Math.max(0, Math.min(maxSpread(), spread + dir));
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            for (LinkRow link : new ArrayList<>(links)) {
                if (link.hover(mouseX, mouseY)) {
                    Minecraft.getInstance().getSoundManager().play(
                            net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(
                                    net.minecraft.sounds.SoundEvents.BOOK_PAGE_TURN, 1.0F));
                    link.onClick.run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		double delta = scrollY;
        flip(delta < 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        switch (keyCode) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP -> {
                flip(-1);
                return true;
            }
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_PAGE_DOWN -> {
                flip(1);
                return true;
            }
            case GLFW.GLFW_KEY_ESCAPE -> {
                if (state == State.CONTENT) {
                    if (selectedCategory >= 0) showEntries(selectedCategory);
                    else showCategories();
                    return true;
                }
                if (state == State.ENTRIES) {
                    showCategories();
                    return true;
                }
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private enum State {CATEGORIES, ENTRIES, CONTENT}
}
