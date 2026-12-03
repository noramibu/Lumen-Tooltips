package me.noramibu.lumentooltips.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import me.noramibu.lumentooltips.config.ConfigOption;
import me.noramibu.lumentooltips.config.LumenConfig;
import me.noramibu.lumentooltips.config.LumenConfigManager;
import me.noramibu.lumentooltips.config.LumenInputBinding;
import me.noramibu.lumentooltips.config.LumenOptionRegistry;
import me.noramibu.lumentooltips.config.OptionControl;
import me.noramibu.lumentooltips.config.SaveMode;
import me.noramibu.lumentooltips.tooltip.preview.LumenTooltipPreview;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector2i;
import org.jspecify.annotations.Nullable;

public final class LumenConfigScreen extends Screen {
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int MUTED_TEXT_COLOR = 0xFFA0A0A0;
    private static final int BUTTON_WIDTH = 200;
    private static final int ICON_OPTION_WIDTH = 240;
    private static final int BUTTON_HEIGHT = 20;
    private static final int COLUMN_GAP = 10;
    private static final int ROW_PITCH = 24;
    private static final int MAX_ROWS = 6;
    private static final int NAVIGATION_WIDTH = 75;
    private static final int ACTION_WIDTH = 96;
    private static final int FOOTER_GAP = 4;
    private static final int PREVIEW_GAP = 8;
    private static final int PREVIEW_MARGIN = 6;
    private static final int RESET_WIDTH = 20;
    private static final String PARTICLE_PREFIX = "modules.particleSafety.";
    private static final String PREVIEW_PREFIX = "modules.preview.";
    private static final List<Category> CATEGORIES = List.of(
            category("controls.", "general", Items.CRAFTING_TABLE),
            new Category("keybinds", "screen.lumen_tooltips.config.controls", Items.TRIPWIRE_HOOK),
            category("modules.itemEditor.", "item_editor", Items.WRITABLE_BOOK),
            category("modules.tooltip.", "tooltip", Items.NAME_TAG),
            category("modules.durability.", "durability", Items.ANVIL),
            category("modules.food.", "food", Items.APPLE),
            category("modules.enchantments.", "enchantments", Items.ENCHANTED_BOOK),
            category("modules.comparison.", "comparison", Items.IRON_CHESTPLATE),
            category("modules.navigation.", "navigation", Items.FILLED_MAP),
            category("modules.extraStatistics.", "extra_statistics", Items.COMPARATOR),
            category("modules.safety.", "safety", Items.SHIELD),
            category(PARTICLE_PREFIX, "particle_safety", Items.BLAZE_POWDER),
            category("modules.statistics.", "statistics", Items.PAPER),
            new Category("modules.tooltipFlags.", "screen.lumen_tooltips.config.tooltip_flags", Items.REDSTONE_TORCH),
            category(PREVIEW_PREFIX, "previews", Items.SPYGLASS));
    private static final List<Category> PARTICLE_CATEGORIES = List.of(
            subCategory(
                    "particle",
                    "general",
                    Items.BLAZE_POWDER,
                    "enabled limitPerPacket limitRate dropOversized maxPerPacket maxPerWindow windowMillis"),
            subCategory(
                    "particle", "guardians", Items.ELDER_GUARDIAN_SPAWN_EGG, "limitElderGuardians maxElderGuardians"),
            subCategory("particle", "explosions", Items.TNT, "limitExplosionEmitters maxExplosionEmitters"),
            subCategory("particle", "gusts", Items.WIND_CHARGE, "limitGustEmitters maxGustEmitters"),
            subCategory("particle", "notifications", Items.PAPER, "showWarnings warningCooldownSeconds"));
    private static final List<Category> PREVIEW_CATEGORIES = List.of(
            subCategory("preview", "general", Items.SPYGLASS, "enabled density accents reducedMotion"),
            subCategory(
                    "preview",
                    "containers",
                    Items.SHULKER_BOX,
                    "openContainers nestedNavigation shulkers containers containerMode mergeContainerStacks containerAlignment showContainerTitle "
                            + "showContainerCounts containerTintPercent bundles enderChest"),
            subCategory("preview", "books", Items.WRITTEN_BOOK, "openBooks books maps"),
            subCategory(
                    "preview",
                    "items",
                    Items.DECORATED_POT,
                    "banners decoratedPots potions paintings playerHeads signs itemDetails fireworks"),
            subCategory(
                    "preview",
                    "entities",
                    Items.CREEPER_SPAWN_EGG,
                    "entities areaEffectClouds displayEntities itemFrames displayYaw displayPitch spawnEggs "
                            + "mobBuckets spawners"));

    private final Screen parent;
    private final List<AbstractWidget> pageWidgets = new ArrayList<>();
    private final List<OptionWidget> optionWidgets = new ArrayList<>();
    private final List<CategoryPlacement> categoryPlacements = new ArrayList<>();
    private String searchText = "";
    private int page;
    private int pageCount = 1;
    private int rowsPerPage = MAX_ROWS;
    private boolean searching;
    private boolean showingCategories = true;
    private boolean showAdvanced;
    private EditBox searchBox;
    private OptionWidget capturingOption;
    private Category selectedCategory;
    private LumenConfig previewSource;
    private ConfigOption previewOption;
    private LumenConfig modifiedPreview;

    public LumenConfigScreen(Screen parent) {
        super(Component.translatable("screen.lumen_tooltips.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int searchWidth = Math.min(BUTTON_WIDTH, this.width - 24);
        int searchY = this.height / 7 + 5;
        int searchX = (this.width - searchWidth) / 2;
        this.searchBox = this.addRenderableWidget(new EditBox(
                this.font,
                searchX,
                searchY,
                searchWidth,
                BUTTON_HEIGHT,
                Component.translatable("screen.lumen_tooltips.config.search")));
        this.searchBox.setMaxLength(80);
        this.searchBox.setHint(Component.translatable("screen.lumen_tooltips.config.search_hint"));
        this.searchBox.setValue(this.searchText);
        this.searchBox.setResponder(value -> {
            this.searchText = value;
            this.page = 0;
            rebuildPage();
        });

        int gridY = searchY + ROW_PITCH;
        this.rowsPerPage = Math.clamp((this.height - gridY - BUTTON_HEIGHT - 8) / ROW_PITCH, 1, MAX_ROWS);
        rebuildPage();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (this.capturingOption != null) {
            if (event.key() == InputConstants.KEY_ESCAPE) {
                stopKeyCapture();
                return true;
            }
            if (event.key() == InputConstants.KEY_BACKSPACE || event.key() == InputConstants.KEY_DELETE) {
                this.capturingOption.setConfigValue(LumenInputBinding.UNBOUND);
            } else if (!LumenInputBinding.isModifier(event)) {
                this.capturingOption.setConfigValue(LumenInputBinding.fromEvent(event));
            } else {
                return true;
            }
            stopKeyCapture();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (this.capturingOption != null && LumenInputBinding.isModifier(event)) {
            this.capturingOption.setConfigValue(LumenInputBinding.fromEvent(event));
            stopKeyCapture();
            return true;
        }
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (this.capturingOption != null) {
            this.capturingOption.setConfigValue(LumenInputBinding.fromEvent(event));
            stopKeyCapture();
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float tickDelta) {
        super.extractRenderState(graphics, mouseX, mouseY, tickDelta);
        Component sectionTitle = this.selectedCategory == null && !this.searching
                ? Component.translatable("screen.lumen_tooltips.config.categories")
                : this.searching
                        ? Component.translatable("screen.lumen_tooltips.config.search")
                        : this.selectedCategory.title();
        Component pageTitle = this.title
                .copy()
                .append(" - ")
                .append(sectionTitle)
                .append(" (" + (this.page + 1) + "/" + this.pageCount + ")");
        graphics.centeredText(this.font, pageTitle, this.width / 2, 12, TEXT_COLOR);
        if (!this.showingCategories && this.optionWidgets.isEmpty()) {
            graphics.centeredText(
                    this.font,
                    Component.translatable("screen.lumen_tooltips.config.no_results"),
                    this.width / 2,
                    this.searchBox.getY() + ROW_PITCH + 8,
                    MUTED_TEXT_COLOR);
        }
        for (CategoryPlacement placement : this.categoryPlacements) {
            graphics.item(placement.category.icon(), placement.x + 3, placement.y + 2, 0);
        }
        for (OptionWidget option : this.optionWidgets) {
            option.drawIcon(graphics);
        }
        for (OptionWidget option : this.optionWidgets) {
            if (option.control.isHovered()) {
                renderPreviewTooltips(graphics, option, mouseX, mouseY);
                break;
            }
        }
    }

    @Override
    public void onClose() {
        if (!this.searchText.isBlank()) {
            this.searchBox.setValue("");
            return;
        }
        if (this.selectedCategory != null) {
            this.selectedCategory = this.selectedCategory.parent();
            this.page = 0;
            rebuildPage();
            return;
        }
        this.minecraft.gui.setScreen(this.parent);
    }

    private void rebuildPage() {
        this.capturingOption = null;
        this.pageWidgets.forEach(this::removeWidget);
        this.pageWidgets.clear();
        this.optionWidgets.clear();
        this.categoryPlacements.clear();
        this.searchBox.setWidth(Math.min(BUTTON_WIDTH, this.width - 24));
        this.searchBox.setX((this.width - this.searchBox.getWidth()) / 2);

        String query = this.searchText.toLowerCase(Locale.ROOT).trim();
        this.searching = !query.isEmpty();
        this.showingCategories = !this.searching
                && (this.selectedCategory == null
                        || !this.selectedCategory.children().isEmpty());
        int gridY = this.searchBox.getY() + ROW_PITCH;

        if (this.showingCategories) {
            List<Category> categories = visibleCategories();
            int pageSize = this.rowsPerPage * 2;
            int optionWidth = Math.clamp((this.width - 24 - COLUMN_GAP) / 2, 90, BUTTON_WIDTH);
            int gridWidth = optionWidth * 2 + COLUMN_GAP;
            int gridX = this.width / 2 - gridWidth / 2;
            this.pageCount = Math.max(1, (categories.size() + pageSize - 1) / pageSize);
            this.page = Math.min(this.page, this.pageCount - 1);
            int firstCategory = this.page * pageSize;
            int categoryCount = Math.min(pageSize, categories.size() - firstCategory);
            for (int index = 0; index < categoryCount; index++) {
                Category category = categories.get(firstCategory + index);
                int x = gridX + (index % 2) * (optionWidth + COLUMN_GAP);
                int y = gridY + (index / 2) * ROW_PITCH;
                addPageWidget(Button.builder(
                                Component.literal("   ").append(category.title()), button -> openCategory(category))
                        .bounds(x, y, optionWidth, BUTTON_HEIGHT)
                        .build());
                this.categoryPlacements.add(new CategoryPlacement(category, x, y));
            }
            addFooter(gridWidth, gridY + this.rowsPerPage * ROW_PITCH);
            return;
        }

        List<ConfigOption> matchingOptions = currentMenuOptions();
        int columns = this.width >= ICON_OPTION_WIDTH * 2 + COLUMN_GAP + 24 ? 2 : 1;
        int pageSize = this.rowsPerPage * columns;
        int optionWidth = columns == 2
                ? Math.min((this.width - 24 - COLUMN_GAP) / 2, ICON_OPTION_WIDTH)
                : Math.min(this.width - 24, BUTTON_WIDTH * 2 + COLUMN_GAP);
        int gridWidth = optionWidth * columns + COLUMN_GAP * (columns - 1);
        int gridX = this.width / 2 - gridWidth / 2;
        this.pageCount = Math.max(1, (matchingOptions.size() + pageSize - 1) / pageSize);
        this.page = Math.min(this.page, this.pageCount - 1);

        int firstOption = this.page * pageSize;
        int optionCount = Math.min(pageSize, matchingOptions.size() - firstOption);
        for (int index = 0; index < optionCount; index++) {
            int x = gridX + (index % columns) * (optionWidth + COLUMN_GAP);
            int y = gridY + (index / columns) * ROW_PITCH;
            OptionWidget optionWidget = new OptionWidget(matchingOptions.get(firstOption + index), x, y, optionWidth);
            this.optionWidgets.add(optionWidget);
            addPageWidget(optionWidget.control);
            addPageWidget(optionWidget.reset);
        }

        addAdvancedToggle();

        addFooter(gridWidth, gridY + this.rowsPerPage * ROW_PITCH);
    }

    private void addFooter(int gridWidth, int y) {
        int navigationWidth = Math.clamp((gridWidth - 2 * ACTION_WIDTH - 3 * FOOTER_GAP) / 2, 30, NAVIGATION_WIDTH);
        int actionWidth = Math.min(ACTION_WIDTH, (gridWidth - 2 * navigationWidth - 3 * FOOTER_GAP) / 2);
        int footerWidth = 2 * navigationWidth + 2 * actionWidth + 3 * FOOTER_GAP;
        int x = this.width / 2 - footerWidth / 2;

        boolean canGoBack = this.page > 0 || (!this.searching && this.selectedCategory != null);
        Button previous = Button.builder(Component.literal("<"), button -> navigateBack())
                .bounds(x, y, navigationWidth, BUTTON_HEIGHT)
                .build();
        previous.active = canGoBack;
        previous.setTooltip(Tooltip.create(
                this.page > 0
                        ? Component.translatable("screen.lumen_tooltips.config.previous")
                        : !this.searching && this.selectedCategory != null
                                ? Component.translatable("screen.lumen_tooltips.config.back_categories")
                                : Component.translatable("screen.lumen_tooltips.config.previous")));
        addPageWidget(previous);
        x += navigationWidth + FOOTER_GAP;

        Button reset = Button.builder(
                        Component.translatable("screen.lumen_tooltips.config.reset_current"),
                        button -> resetCurrentMenu())
                .bounds(x, y, actionWidth, BUTTON_HEIGHT)
                .build();
        reset.active = !this.showingCategories && !this.optionWidgets.isEmpty();
        addPageWidget(reset);
        x += actionWidth + FOOTER_GAP;

        addPageWidget(Button.builder(CommonComponents.GUI_DONE, button -> onClose())
                .bounds(x, y, actionWidth, BUTTON_HEIGHT)
                .build());
        x += actionWidth + FOOTER_GAP;

        Button next = Button.builder(Component.literal(">"), button -> changePage(1))
                .bounds(x, y, navigationWidth, BUTTON_HEIGHT)
                .build();
        next.active = this.page + 1 < this.pageCount;
        next.setTooltip(Tooltip.create(Component.translatable("screen.lumen_tooltips.config.next")));
        addPageWidget(next);
    }

    private void addPageWidget(AbstractWidget widget) {
        this.pageWidgets.add(this.addRenderableWidget(widget));
    }

    private void changePage(int amount) {
        this.page += amount;
        rebuildPage();
    }

    private void navigateBack() {
        if (this.page > 0) {
            changePage(-1);
            return;
        }
        if (!this.searching && this.selectedCategory != null) {
            this.selectedCategory = this.selectedCategory.parent();
            rebuildPage();
        }
    }

    private void openCategory(Category category) {
        this.selectedCategory = category;
        this.showAdvanced = false;
        this.page = 0;
        rebuildPage();
    }

    private void resetCurrentMenu() {
        LumenConfig config = LumenConfigManager.editingCopy();
        List<ConfigOption> options = this.searching
                ? currentMenuOptions()
                : LumenOptionRegistry.options().stream()
                        .filter(option ->
                                this.selectedCategory != null && this.selectedCategory.contains(option.path()))
                        .toList();
        options.forEach(option -> option.setFromString(config, option.defaultValue()));
        LumenConfigManager.apply(config, SaveMode.DISK);
        rebuildPage();
    }

    private List<ConfigOption> currentMenuOptions() {
        String query = this.searchText.toLowerCase(Locale.ROOT).trim();
        LumenConfig current = LumenConfigManager.current();
        return LumenOptionRegistry.options().stream()
                .filter(option -> isCentralControl(option.path()) || LumenOptionRegistry.isVisible(option, current))
                .filter(option -> this.searching
                        ? option.matchesSearch(query)
                        : this.selectedCategory != null && this.selectedCategory.contains(option.path()))
                .filter(option -> this.searching || this.showAdvanced || !isAdvanced(option.path()))
                .toList();
    }

    private List<Category> visibleCategories() {
        return (this.selectedCategory == null ? CATEGORIES : this.selectedCategory.children())
                .stream()
                        .filter(category -> LumenOptionRegistry.options().stream()
                                .anyMatch(option -> category.contains(option.path())))
                        .toList();
    }

    private void addAdvancedToggle() {
        if (this.searching
                || this.selectedCategory == null
                || LumenOptionRegistry.options().stream()
                        .filter(option -> this.selectedCategory.contains(option.path()))
                        .filter(option -> LumenOptionRegistry.isVisible(option, LumenConfigManager.current()))
                        .noneMatch(option -> isAdvanced(option.path()))) {
            return;
        }
        int width = 92;
        this.searchBox.setWidth(Math.min(BUTTON_WIDTH, this.width - width - 28));
        this.searchBox.setX((this.width - this.searchBox.getWidth() - width - 4) / 2);
        int x = this.searchBox.getX() + this.searchBox.getWidth() + 4;
        addPageWidget(Button.builder(
                        Component.translatable(
                                this.showAdvanced
                                        ? "screen.lumen_tooltips.config.advanced.hide"
                                        : "screen.lumen_tooltips.config.advanced.show"),
                        button -> {
                            this.showAdvanced = !this.showAdvanced;
                            this.page = 0;
                            rebuildPage();
                        })
                .bounds(x, this.searchBox.getY(), width, BUTTON_HEIGHT)
                .build());
    }

    private static boolean isAdvanced(String path) {
        return path.startsWith("modules.safety.max")
                || path.equals("modules.tooltip.maxWidth")
                || path.equals("modules.tooltip.scrollStep")
                || path.equals("modules.preview.showContainerTitle")
                || path.equals("modules.preview.showContainerCounts")
                || path.equals("modules.preview.containerTintPercent")
                || path.equals("modules.preview.displayYaw")
                || path.equals("modules.preview.displayPitch");
    }

    private void startKeyCapture(OptionWidget option) {
        if (this.capturingOption != null) {
            this.capturingOption.refreshMessage();
        }
        this.capturingOption = option;
        option.showCaptureMessage();
    }

    private void stopKeyCapture() {
        OptionWidget option = this.capturingOption;
        this.capturingOption = null;
        if (option != null) {
            option.refreshMessage();
            rebuildPage();
        }
    }

    private void renderPreviewTooltips(GuiGraphicsExtractor graphics, OptionWidget option, int mouseX, int mouseY) {
        int lineWidth = Math.clamp((this.width - PREVIEW_MARGIN * 3 - PREVIEW_GAP) / 2, 80, 200);
        LumenConfig currentConfig = LumenConfigManager.current();
        LumenConfig modifiedConfig = modifiedPreview(option.option, currentConfig);
        Component currentPreview = option.option.preview(currentConfig);
        Component modifiedPreview = option.option.preview(modifiedConfig);
        TooltipComponent currentSample = LumenTooltipPreview.configSample(option.option.path(), currentConfig)
                .orElse(null);
        TooltipComponent modifiedSample = LumenTooltipPreview.configSample(option.option.path(), modifiedConfig)
                .orElse(null);
        if (currentPreview == null && modifiedPreview == null && currentSample == null && modifiedSample == null) {
            renderDescriptionTooltip(graphics, option, mouseX, mouseY, lineWidth);
            return;
        }
        boolean currentVisible = currentSample != null
                && (option.option.control() != OptionControl.TOGGLE
                        || Boolean.parseBoolean(option.option.getAsString(currentConfig)));
        boolean modifiedVisible = modifiedSample != null
                && (option.option.control() != OptionControl.TOGGLE
                        || Boolean.parseBoolean(option.option.getAsString(modifiedConfig)));
        List<ClientTooltipComponent> current = previewLines(
                Component.translatable("screen.lumen_tooltips.config.preview.current")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                previewText(currentPreview, currentVisible),
                currentVisible ? ClientTooltipComponent.create(currentSample) : null,
                lineWidth,
                false,
                option.option.description());
        List<ClientTooltipComponent> modified = previewLines(
                Component.translatable("screen.lumen_tooltips.config.preview.modify")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD),
                previewText(modifiedPreview, modifiedVisible),
                modifiedVisible ? ClientTooltipComponent.create(modifiedSample) : null,
                lineWidth,
                true,
                option.option.description());
        int currentWidth = tooltipWidth(current);
        int modifiedWidth = tooltipWidth(modified);
        int currentHeight = tooltipHeight(current);
        int modifiedHeight = tooltipHeight(modified);
        int combinedWidth = currentWidth + PREVIEW_GAP + modifiedWidth;
        int maxHeight = Math.max(currentHeight, modifiedHeight);
        int x = previewX(this.width, option.control.getX(), option.control.getWidth(), combinedWidth);
        boolean corner = x != option.control.getX() + option.control.getWidth() + PREVIEW_GAP
                && x != option.control.getX() - PREVIEW_GAP - combinedWidth;
        int y = previewY(this.height, mouseY, maxHeight, corner);
        int currentX = x;
        int modifiedX = x + currentWidth + PREVIEW_GAP;
        int tooltipY = y;

        graphics.nextStratum();
        renderTooltip(graphics, current, mouseX, mouseY, currentX, tooltipY);
        renderTooltip(graphics, modified, mouseX, mouseY, modifiedX, tooltipY);
    }

    private LumenConfig modifiedPreview(ConfigOption option, LumenConfig current) {
        if (this.previewSource != current || this.previewOption != option || this.modifiedPreview == null) {
            this.previewSource = current;
            this.previewOption = option;
            this.modifiedPreview = LumenConfigManager.editingCopy();
            option.cycle(this.modifiedPreview);
        }
        return this.modifiedPreview;
    }

    private void renderDescriptionTooltip(
            GuiGraphicsExtractor graphics, OptionWidget option, int mouseX, int mouseY, int lineWidth) {
        List<ClientTooltipComponent> lines = previewLines(
                option.option.title().copy().withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                null,
                null,
                lineWidth,
                true,
                option.option.description());
        int width = tooltipWidth(lines);
        int height = tooltipHeight(lines);
        int x = previewX(this.width, option.control.getX(), option.control.getWidth(), width);
        boolean corner = x != option.control.getX() + option.control.getWidth() + PREVIEW_GAP
                && x != option.control.getX() - PREVIEW_GAP - width;
        int y = previewY(this.height, mouseY, height, corner);
        graphics.nextStratum();
        renderTooltip(graphics, lines, mouseX, mouseY, x, y);
    }

    private void renderTooltip(
            GuiGraphicsExtractor graphics, List<ClientTooltipComponent> lines, int mouseX, int mouseY, int x, int y) {
        graphics.tooltip(
                this.font,
                lines,
                mouseX,
                mouseY,
                (screenWidth, screenHeight, anchorX, anchorY, width, height) -> new Vector2i(x, y),
                null,
                true);
    }

    private List<ClientTooltipComponent> previewLines(
            Component heading,
            @Nullable Component preview,
            @Nullable ClientTooltipComponent image,
            int width,
            boolean includeDescription,
            Component description) {
        List<ClientTooltipComponent> components = new ArrayList<>();
        components.add(ClientTooltipComponent.create(heading.getVisualOrderText()));
        if (preview != null) {
            this.font.split(preview, width).stream()
                    .map(ClientTooltipComponent::create)
                    .forEach(components::add);
        }
        if (image != null) {
            components.add(image);
        }
        if (includeDescription) {
            components.add(ClientTooltipComponent.create(Component.empty().getVisualOrderText()));
            this.font.split(description.copy().withStyle(ChatFormatting.GRAY), width).stream()
                    .map(ClientTooltipComponent::create)
                    .forEach(components::add);
        }
        return components;
    }

    private static @Nullable Component previewText(@Nullable Component preview, boolean imageVisible) {
        return preview != null || imageVisible
                ? preview
                : Component.translatable("screen.lumen_tooltips.config.preview.hidden")
                        .withStyle(ChatFormatting.RED);
    }

    private int tooltipWidth(List<ClientTooltipComponent> lines) {
        return lines.stream().mapToInt(line -> line.getWidth(this.font)).max().orElse(0);
    }

    private int tooltipHeight(List<ClientTooltipComponent> lines) {
        return (lines.size() == 1 ? -2 : 0)
                + lines.stream().mapToInt(line -> line.getHeight(this.font)).sum();
    }

    private static int previewX(int screenWidth, int controlX, int controlWidth, int combinedWidth) {
        int right = controlX + controlWidth + PREVIEW_GAP;
        if (right + combinedWidth <= screenWidth - PREVIEW_MARGIN) {
            return right;
        }
        int left = controlX - PREVIEW_GAP - combinedWidth;
        return left >= PREVIEW_MARGIN ? left : Math.max(PREVIEW_MARGIN, screenWidth - PREVIEW_MARGIN - combinedWidth);
    }

    private static int previewY(int screenHeight, int mouseY, int tooltipHeight, boolean corner) {
        return corner
                ? PREVIEW_MARGIN
                : Math.clamp(
                        mouseY - 12,
                        PREVIEW_MARGIN,
                        Math.max(PREVIEW_MARGIN, screenHeight - tooltipHeight - PREVIEW_MARGIN));
    }

    private final class OptionWidget {
        private final ConfigOption option;
        private final AbstractWidget control;
        private final ItemStack icon;
        private final Button reset;

        OptionWidget(ConfigOption option, int x, int y, int width) {
            this.option = option;
            this.control = createControl(x, y, width - RESET_WIDTH - 2);
            this.icon = option.control() == OptionControl.TEXT || option.control() == OptionControl.NUMBER
                    ? ItemStack.EMPTY
                    : optionIcon(option.path());
            this.reset = Button.builder(Component.literal("\u21ba"), button -> reset())
                    .bounds(x + width - RESET_WIDTH, y, RESET_WIDTH, BUTTON_HEIGHT)
                    .tooltip(Tooltip.create(Component.translatable("screen.lumen_tooltips.config.reset_option")))
                    .build();
            refreshMessage();
        }

        void drawIcon(GuiGraphicsExtractor graphics) {
            if (!this.icon.isEmpty()
                    && LumenConfigScreen.this.font.width(this.control.getMessage()) + 40 <= this.control.getWidth()) {
                graphics.item(this.icon, this.control.getX() + 2, this.control.getY() + 2, 0);
            }
        }

        void refreshMessage() {
            if (this.control instanceof NumericSlider slider) {
                slider.refreshFromConfig();
            } else if (this.control instanceof EditBox text) {
                String value = this.option.getAsString(LumenConfigManager.current());
                if (!text.getValue().equals(value)) {
                    text.setValue(value);
                }
            } else {
                this.control.setMessage(controlMessage());
            }
            boolean changed = changed();
            this.reset.active = changed;
            Component conflict = conflictMessage();
            this.control.setTooltip(conflict == null ? null : Tooltip.create(conflict));
        }

        void showCaptureMessage() {
            this.control.setMessage(Component.translatable("screen.lumen_tooltips.config.press_key"));
        }

        void setConfigValue(String value) {
            setConfigValue(value, SaveMode.DISK);
        }

        private void setConfigValue(String value, SaveMode saveMode) {
            LumenConfig config = LumenConfigManager.editingCopy();
            this.option.setFromString(config, value);
            LumenConfigManager.apply(config, saveMode);
            refreshMessage();
        }

        private AbstractWidget createControl(int x, int y, int width) {
            if (this.option.control() == OptionControl.TEXT || this.option.control() == OptionControl.NUMBER) {
                boolean number = this.option.control() == OptionControl.NUMBER;
                EditBox text = number
                        ? new NumericEditBox(x, y, width, this.option.title())
                        : new EditBox(LumenConfigScreen.this.font, x, y, width, BUTTON_HEIGHT, this.option.title());
                text.setMaxLength(
                        number ? Integer.toString(this.option.maxValue()).length() : this.option.maxValue());
                text.setHint(this.option.title().copy().withStyle(ChatFormatting.DARK_GRAY));
                text.setValue(this.option.getAsString(LumenConfigManager.current()));
                text.setResponder(value -> {
                    if (!number || !value.isEmpty()) {
                        setConfigValue(value);
                    }
                });
                return text;
            }
            if (this.option.control() == OptionControl.PERCENT || this.option.control() == OptionControl.INTEGER) {
                return new NumericSlider(x, y, width);
            }
            return Button.builder(this.option.valueComponent(LumenConfigManager.current()), button -> click())
                    .bounds(x, y, width, BUTTON_HEIGHT)
                    .build();
        }

        private void click() {
            if (this.option.control() == OptionControl.KEY_BIND) {
                LumenConfigScreen.this.startKeyCapture(this);
                return;
            }
            LumenConfig config = LumenConfigManager.editingCopy();
            this.option.cycle(config);
            LumenConfigManager.apply(config, SaveMode.DISK);
            LumenConfigScreen.this.rebuildPage();
        }

        private void reset() {
            LumenConfig config = LumenConfigManager.editingCopy();
            this.option.setFromString(config, this.option.defaultValue());
            LumenConfigManager.apply(config, SaveMode.DISK);
            LumenConfigScreen.this.rebuildPage();
        }

        private boolean changed() {
            return !this.option.defaultValue().equals(this.option.getAsString(LumenConfigManager.current()));
        }

        private Component controlMessage() {
            Component message = this.option.valueComponent(LumenConfigManager.current());
            if (changed()) {
                message = message.copy().append(Component.literal(" *").withStyle(ChatFormatting.GOLD));
            }
            return conflictMessage() == null
                    ? message
                    : message.copy().append(Component.literal(" !").withStyle(ChatFormatting.RED));
        }

        private Component conflictMessage() {
            if (this.option.control() != OptionControl.KEY_BIND || isHoldBinding(this.option)) {
                return null;
            }
            LumenConfig config = LumenConfigManager.current();
            if (!LumenOptionRegistry.isVisible(this.option, config)) {
                return null;
            }
            String key = this.option.getAsString(config);
            if (LumenInputBinding.UNBOUND.equals(key)) {
                return null;
            }
            return LumenOptionRegistry.options().stream()
                            .filter(other -> other != this.option && other.control() == OptionControl.KEY_BIND)
                            .filter(other -> LumenOptionRegistry.isVisible(other, config))
                            .filter(other -> !isHoldBinding(other))
                            .anyMatch(other -> key.equals(other.getAsString(config)))
                    ? Component.translatable("screen.lumen_tooltips.config.key_conflict")
                            .withStyle(ChatFormatting.RED)
                    : null;
        }

        private final class NumericSlider extends AbstractSliderButton {
            private boolean dragging;

            NumericSlider(int x, int y, int width) {
                super(
                        x,
                        y,
                        width,
                        BUTTON_HEIGHT,
                        OptionWidget.this.option.valueComponent(LumenConfigManager.current()),
                        sliderValue(OptionWidget.this.option));
            }

            void refreshFromConfig() {
                this.value = sliderValue(OptionWidget.this.option);
                updateMessage();
            }

            @Override
            public void onClick(MouseButtonEvent event, boolean doubleClick) {
                this.dragging = true;
                super.onClick(event, doubleClick);
            }

            @Override
            public void onRelease(MouseButtonEvent event) {
                this.dragging = false;
                LumenConfigManager.save();
                super.onRelease(event);
            }

            @Override
            protected void updateMessage() {
                setMessage(OptionWidget.this.controlMessage());
            }

            @Override
            protected void applyValue() {
                OptionWidget.this.setConfigValue(
                        Integer.toString(sliderConfigValue()), this.dragging ? SaveMode.MEMORY : SaveMode.DISK);
            }

            private int sliderConfigValue() {
                int minValue = OptionWidget.this.option.minValue();
                int maxValue = LumenConfigScreen.this.sliderMaxValue(OptionWidget.this.option);
                int step = Math.max(1, OptionWidget.this.option.step());
                int rawValue = minValue + (int) Math.round(this.value * (maxValue - minValue));
                int steppedValue = minValue + Math.round((rawValue - minValue) / (float) step) * step;
                return Math.clamp(steppedValue, minValue, maxValue);
            }
        }
    }

    private final class NumericEditBox extends EditBox {
        NumericEditBox(int x, int y, int width, Component narration) {
            super(LumenConfigScreen.this.font, x, y, width, BUTTON_HEIGHT, narration);
        }

        @Override
        public void insertText(String input) {
            super.insertText(input.replaceAll("[^0-9]", ""));
        }
    }

    private double sliderValue(ConfigOption option) {
        int minValue = option.minValue();
        int maxValue = sliderMaxValue(option);
        if (maxValue <= minValue) {
            return 0.0;
        }
        int value = Integer.parseInt(option.getAsString(LumenConfigManager.current()));
        int clampedValue = Math.clamp(value, minValue, maxValue);
        return (clampedValue - minValue) / (double) (maxValue - minValue);
    }

    private int sliderMaxValue(ConfigOption option) {
        return "modules.tooltip.maxWidth".equals(option.path())
                ? Math.clamp(
                        Integer.parseInt(option.getAsString(LumenConfigManager.current())),
                        Math.min(this.width * 2, option.maxValue()),
                        option.maxValue())
                : option.maxValue();
    }

    private record Category(
            String prefix, String titleKey, Item item, @Nullable String parentPrefix, Set<String> options) {
        Category(String prefix, String titleKey, Item item) {
            this(prefix, titleKey, item, null, Set.of());
        }

        List<Category> children() {
            return switch (this.prefix) {
                case PARTICLE_PREFIX -> PARTICLE_CATEGORIES;
                case PREVIEW_PREFIX -> PREVIEW_CATEGORIES;
                default -> List.of();
            };
        }

        Category parent() {
            if (this.parentPrefix == null) return null;
            return CATEGORIES.stream()
                    .filter(category -> category.prefix.equals(this.parentPrefix))
                    .findFirst()
                    .orElse(null);
        }

        boolean contains(String path) {
            if (this.parentPrefix != null) {
                return path.startsWith(this.parentPrefix)
                        && this.options.contains(path.substring(this.parentPrefix.length()));
            }
            return isKeybindCenter() ? isCentralControl(path) : !isCentralControl(path) && path.startsWith(this.prefix);
        }

        boolean isKeybindCenter() {
            return "keybinds".equals(this.prefix);
        }

        Component title() {
            return Component.translatable(this.titleKey);
        }

        ItemStack icon() {
            return itemIcon(this.item);
        }
    }

    private static Category category(String prefix, String title, Item item) {
        return new Category(prefix, "screen.lumen_tooltips.config." + title, item);
    }

    private static Category subCategory(String group, String name, Item item, String options) {
        String parentPrefix = "particle".equals(group) ? PARTICLE_PREFIX : PREVIEW_PREFIX;
        return new Category(
                group + ":" + name,
                "screen.lumen_tooltips.config." + group + "_" + name,
                item,
                parentPrefix,
                Set.of(options.split(" ")));
    }

    private static boolean isHoldBinding(ConfigOption option) {
        return switch (option.path()) {
            case "controls.detailsKey", "modules.preview.key", "modules.extraStatistics.key" -> true;
            default -> false;
        };
    }

    private static boolean isCentralControl(String path) {
        return switch (path) {
            case "controls.detailsMode",
                    "controls.detailsKey",
                    "controls.itemEditorKey",
                    "modules.itemEditor.saveKey",
                    "modules.extraStatistics.activation",
                    "modules.extraStatistics.key",
                    "modules.preview.activation",
                    "modules.preview.key",
                    "modules.preview.openKey" -> true;
            default -> false;
        };
    }

    private static ItemStack optionIcon(String path) {
        Item item =
                switch (path) {
                    case "controls.detailsMode", "modules.preview.activation", "modules.extraStatistics.activation" ->
                        Items.CLOCK;
                    case "controls.detailsKey",
                            "controls.itemEditorKey",
                            "modules.itemEditor.saveKey",
                            "modules.preview.key",
                            "modules.preview.openKey",
                            "modules.extraStatistics.key" -> Items.TRIPWIRE_HOOK;
                    case "modules.itemEditor.target",
                            "modules.itemEditor.pageNumber",
                            "modules.itemEditor.pageName",
                            "modules.itemEditor.createPage",
                            "modules.itemEditor.showFeedback" -> Items.WRITABLE_BOOK;
                    case "modules.food.showHunger" -> Items.COOKED_BEEF;
                    case "modules.food.showSaturation" -> Items.GOLDEN_CARROT;
                    case "modules.food.showEffects" -> Items.SUSPICIOUS_STEW;
                    case "modules.navigation.maps", "modules.preview.maps" -> Items.FILLED_MAP;
                    case "modules.navigation.compasses" -> Items.COMPASS;
                    case "modules.extraStatistics.fuelTime" -> Items.COAL;
                    case "modules.extraStatistics.compostChance" -> Items.BONE_MEAL;
                    case "modules.extraStatistics.useSeconds", "modules.extraStatistics.useCooldown" -> Items.CLOCK;
                    case "modules.extraStatistics.enchantability" -> Items.LAPIS_LAZULI;
                    case "modules.extraStatistics.repairCost" -> Items.ANVIL;
                    case "modules.extraStatistics.blockHardness" -> Items.IRON_PICKAXE;
                    case "modules.extraStatistics.blastResistance" -> Items.TNT;
                    case "modules.extraStatistics.enchantmentPower" -> Items.BOOKSHELF;
                    case "modules.extraStatistics.miningLevel" -> Items.DIAMOND_PICKAXE;
                    case "modules.extraStatistics.miningSpeed" -> Items.GOLDEN_PICKAXE;
                    case "modules.extraStatistics.modName" -> Items.NAME_TAG;
                    case "modules.preview.openBooks", "modules.preview.books" -> Items.WRITTEN_BOOK;
                    case "modules.preview.openContainers", "modules.preview.containers" -> Items.CHEST;
                    case "modules.preview.shulkers" -> Items.SHULKER_BOX;
                    case "modules.preview.bundles" -> Items.BUNDLE;
                    case "modules.preview.banners" ->
                        BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("white_banner"));
                    case "modules.preview.decoratedPots" -> Items.DECORATED_POT;
                    case "modules.preview.potions" -> Items.POTION;
                    case "modules.preview.enderChest" -> Items.ENDER_CHEST;
                    case "modules.preview.paintings" -> Items.PAINTING;
                    case "modules.preview.playerHeads" -> Items.PLAYER_HEAD;
                    case "modules.preview.signs" -> Items.OAK_SIGN;
                    case "modules.preview.fireworks" -> Items.FIREWORK_ROCKET;
                    case "modules.preview.spawnEggs", "modules.preview.entities" -> Items.CREEPER_SPAWN_EGG;
                    case "modules.preview.mobBuckets" -> Items.AXOLOTL_BUCKET;
                    case "modules.preview.spawners" -> Items.SPAWNER;
                    default -> null;
                };
        if (item != null) {
            return itemIcon(item);
        }
        return CATEGORIES.stream()
                .filter(category -> category.contains(path))
                .findFirst()
                .map(Category::icon)
                .orElse(ItemStack.EMPTY);
    }

    private static ItemStack itemIcon(Item item) {
        var holder = item.builtInRegistryHolder();
        return holder.areComponentsBound()
                ? new ItemStack(item)
                : new ItemStack(Holder.direct(
                        item,
                        DataComponentMap.builder()
                                .set(DataComponents.ITEM_MODEL, holder.key().identifier())
                                .build()));
    }

    private record CategoryPlacement(Category category, int x, int y) {}
}
