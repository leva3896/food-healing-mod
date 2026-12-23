package com.leva.foodhealing.client;

import com.leva.foodhealing.CrossbowSetting;
import com.leva.foodhealing.CrossbowSettings;
import com.leva.foodhealing.FoodHealingBaseStatIds;
import com.leva.foodhealing.FoodHealingBaseStats;
import com.leva.foodhealing.FoodHealingSkillIds;
import com.leva.foodhealing.FoodHealingSkills;
import com.leva.foodhealing.capability.FoodDiversityProvider;
import com.leva.foodhealing.capability.IShokugiData;
import com.leva.foodhealing.capability.ShokugiProvider;
import com.leva.foodhealing.network.PacketHandler;
import com.leva.foodhealing.network.PurchaseBaseStatPacket;
import com.leva.foodhealing.network.PurchaseSkillPacket;
import com.leva.foodhealing.network.PurchaseMessages;
import com.leva.foodhealing.network.ToggleSkillPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;

public final class FoodHealingScreen extends Screen {
    private static final int ROW_HEIGHT = 25;
    private static final int PURCHASE_BUTTON_WIDTH = 94;
    private static final int TOGGLE_BUTTON_WIDTH = 46;
    private static final int ACTION_GAP = 4;
    private static final List<BaseStatRow> BASE_STATS = List.of(
            new BaseStatRow("base_defense", FoodHealingBaseStatIds.BASE_DEFENSE),
            new BaseStatRow("base_damage_reduction", FoodHealingBaseStatIds.BASE_DAMAGE_REDUCTION_LINEAR),
            new BaseStatRow("high_difficulty_reduction", FoodHealingBaseStatIds.HIGH_DIFFICULTY_REDUCTION_LINEAR),
            new BaseStatRow("base_max_health", FoodHealingBaseStatIds.BASE_MAX_HEALTH),
            new BaseStatRow("recovery_multiplier", FoodHealingBaseStatIds.RECOVERY_MULTIPLIER),
            new BaseStatRow("base_outgoing_damage", FoodHealingBaseStatIds.BASE_OUTGOING_DAMAGE),
            new BaseStatRow("tacz_base_outgoing_damage", FoodHealingBaseStatIds.TACZ_BASE_OUTGOING_DAMAGE));

    private static final List<BaseStatRow> ADVANCED_STATS = com.leva.foodhealing.AdvancedSkills.STATS.stream()
            .filter(com.leva.foodhealing.AdvancedSkills.Stat::available)
            .map(stat -> new BaseStatRow(path(stat.id()), stat.id())).toList();
    private final Screen parent;
    private final List<VisibleRow> visibleRows = new ArrayList<>();
    private ViewMode viewMode = ViewMode.SKILLS;
    private int scrollOffset;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int lastStateHash;

    public FoodHealingScreen(Screen parent) {
        super(Component.translatable("gui.foodhealing.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(640, Math.max(300, width - 24));
        panelHeight = Math.min(360, Math.max(210, height - 24));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        rebuildControls();
    }

    @Override
    public void tick() {
        super.tick();
        int stateHash = currentStateHash();
        if (stateHash != lastStateHash) {
            rebuildControls();
        }
    }

    private void rebuildControls() {
        clearWidgets();
        visibleRows.clear();

        int tabWidth = Math.min(96, (panelWidth - 32) / 3);
        addRenderableWidget(Button.builder(Component.translatable("gui.foodhealing.skills"), button -> {
            viewMode = ViewMode.SKILLS;
            scrollOffset = 0;
            rebuildControls();
        }).bounds(panelX + 12, panelY + 30, tabWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.foodhealing.status"), button -> {
            viewMode = ViewMode.STATUS;
            scrollOffset = 0;
            rebuildControls();
        }).bounds(panelX + 16 + tabWidth, panelY + 30, tabWidth, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.foodhealing.settings"), button -> {
            viewMode = ViewMode.SETTINGS;
            scrollOffset = 0;
            rebuildControls();
        }).bounds(panelX + 20 + 2 * tabWidth, panelY + 30, tabWidth, 20).build());
        addRenderableWidget(Button.builder(Component.literal("X"), button -> onClose())
                .bounds(panelX + panelWidth - 32, panelY + 8, 20, 20).build());

        int advancedWidth = Math.min(154, (panelWidth - 28) / 2);
        advancedTab(ViewMode.ADVANCED_STATS, "gui.foodhealing.advanced.stats", panelX + 12, advancedWidth);
        advancedTab(ViewMode.ADVANCED_SKILLS, "gui.foodhealing.advanced.skills", panelX + 16 + advancedWidth, advancedWidth);
        if (viewMode == ViewMode.SKILLS) {
            addRenderableWidget(Button.builder(Component.translatable("gui.foodhealing.crossbow.heading"), button -> {
                viewMode = ViewMode.CROSSBOW_SETTINGS;
                scrollOffset = 0;
                rebuildControls();
            }).bounds(panelX + 12, panelY + 92, 184, 20).build());
        }
        if (viewMode == ViewMode.SETTINGS) addHudControls();
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null) {
            minecraft.player.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> {
                if (advanced() && !FoodHealingSkills.advancedUnlocked(data)) return;
                if (viewMode == ViewMode.SKILLS || viewMode == ViewMode.ADVANCED_SKILLS) {
                    addSkillControls(data);
                } else if (viewMode == ViewMode.CROSSBOW_SETTINGS) {
                    addCrossbowControls(data);
                } else if (viewMode == ViewMode.SETTINGS) {
                    addDodgeControl(data);
                } else if (viewMode == ViewMode.STATUS || viewMode == ViewMode.ADVANCED_STATS) {
                    addBaseStatControls(data);
                }
            });
        }
        lastStateHash = currentStateHash();
    }

    private void advancedTab(ViewMode mode, String key, int x, int width) {
        addRenderableWidget(Button.builder(Component.translatable(key), button -> {
            viewMode = mode;
            scrollOffset = 0;
            rebuildControls();
        }).bounds(x, panelY + 52, width, 20).build());
    }

    private boolean advanced() {
        return viewMode == ViewMode.ADVANCED_STATS || viewMode == ViewMode.ADVANCED_SKILLS;
    }

    private void addHudControls() {
        for (int index = 0; index < 2; index++) {
            boolean health = index == 1;
            boolean selected = health ? com.leva.foodhealing.FoodHealingClientConfig.showHealth()
                    : com.leva.foodhealing.FoodHealingClientConfig.showSkillPoints();
            int y = rowsTop() + index * ROW_HEIGHT;
            int x = panelX + panelWidth - 16 - TOGGLE_BUTTON_WIDTH;
            Component label = Component.translatable(health ? "gui.foodhealing.hud.health" : "gui.foodhealing.hud.sp");
            Component detail = Component.translatable(health && ClientHudSettings.overflowingBars()
                    ? "gui.foodhealing.hud.overflowing" : "gui.foodhealing.hud.local");
            addRenderableWidget(Button.builder(onOff(selected), button -> {
                if (health) com.leva.foodhealing.FoodHealingClientConfig.toggleHealth();
                else com.leva.foodhealing.FoodHealingClientConfig.toggleSkillPoints();
                rebuildControls();
            }).bounds(x, y + 2, TOGGLE_BUTTON_WIDTH, 20).tooltip(Tooltip.create(detail)).build());
            visibleRows.add(new VisibleRow(y, x, label, List.of(label, detail,
                    Component.translatable("gui.foodhealing.hud.keys")), detail));
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void addDodgeControl(IShokugiData data) {
        int y = rowsTop() + 2 * ROW_HEIGHT;
        int x = panelX + panelWidth - 16 - TOGGLE_BUTTON_WIDTH;
        Component label = Component.translatable("gui.foodhealing.dodge.action");
        Component detail = Component.translatable("gui.foodhealing.dodge.preference");
        boolean enabled = data.isDodgeEnabled();
        addRenderableWidget(Button.builder(onOff(enabled), button ->
                PacketHandler.INSTANCE.sendToServer(new com.leva.foodhealing.network.DodgeSettingPacket(!enabled)))
                .bounds(x, y + 2, TOGGLE_BUTTON_WIDTH, 20).tooltip(Tooltip.create(detail)).build());
        visibleRows.add(new VisibleRow(y, x, label, List.of(label), detail));
    }

    private void addSkillControls(IShokugiData data) {
        List<FoodHealingSkills.SkillDefinition> definitions = FoodHealingSkills.orderedDefinitions().stream()
                .filter(def -> FoodHealingSkills.advancedFood(def.id()) == (viewMode == ViewMode.ADVANCED_SKILLS)).toList();
        int visibleCount = visibleRowCount();
        int maxOffset = Math.max(0, definitions.size() - visibleCount);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxOffset));
        int end = Math.min(definitions.size(), scrollOffset + visibleCount);

        for (int index = scrollOffset; index < end; index++) {
            FoodHealingSkills.SkillDefinition definition = definitions.get(index);
            int rowY = rowsTop() + (index - scrollOffset) * ROW_HEIGHT;
            String skillId = definition.id();
            int purchasedLevel = data.getSkillLevel(skillId);
            int effectiveLevel = FoodHealingSkills.getEffectiveLevel(data, skillId);
            boolean disabled = data.isSkillDisabled(skillId);

            SkillRowControls.State controls = SkillRowControls.forLevels(
                    purchasedLevel, effectiveLevel, definition.maxLevel());
            int actionRight = panelX + panelWidth - 16;
            int actionLeft = actionRight;

            if (controls.toggleVisible()) {
                int toggleX = actionRight - TOGGLE_BUTTON_WIDTH;
                Button toggle = Button.builder(Component.literal(disabled ? "OFF" : "ON"), button ->
                                PacketHandler.INSTANCE.sendToServer(new ToggleSkillPacket(skillId, !disabled)))
                        .bounds(toggleX, rowY + 2, TOGGLE_BUTTON_WIDTH, 20)
                        .tooltip(Tooltip.create(Component.translatable("gui.foodhealing.toggle")))
                        .build();
                addRenderableWidget(toggle);
                actionLeft = toggleX;
            }
            if (controls.purchaseVisible()) {
                long cost = definition.levelCosts()[purchasedLevel];
                int purchaseRight = controls.toggleVisible()
                        ? actionLeft - ACTION_GAP
                        : actionRight;
                int purchaseX = purchaseRight - PURCHASE_BUTTON_WIDTH;
                Button purchase = Button.builder(
                                Component.translatable("gui.foodhealing.purchase_next_level", cost), button ->
                                PacketHandler.INSTANCE.sendToServer(new PurchaseSkillPacket(skillId, purchasedLevel)))
                        .bounds(purchaseX, rowY + 2, PURCHASE_BUTTON_WIDTH, 20)
                        .tooltip(Tooltip.create(skillPurchaseTooltip(data, definition)))
                        .build();
                purchase.active = canAttemptSkillPurchase(data, definition);
                addRenderableWidget(purchase);
                actionLeft = purchaseX;
            }

            visibleRows.add(new VisibleRow(rowY, actionLeft,
                    FoodHealingSkillIds.FAST_EATING.equals(skillId) && purchasedLevel == 2
                            ? Component.translatable("gui.foodhealing.fast_eating_ii") : skillName(skillId),
                    skillTooltip(definition),
                    skillStateText(data, definition, purchasedLevel, effectiveLevel)));
        }
    }

    private void addCrossbowControls(IShokugiData data) {
        var state = CrossbowSettingsView.state(data);
        CrossbowSetting[] settings = CrossbowSetting.values();
        int rowCount = settings.length + 1;
        scrollOffset = Math.max(0, Math.min(scrollOffset, Math.max(0, rowCount - visibleRowCount())));
        int end = Math.min(rowCount, scrollOffset + visibleRowCount());
        for (int index = scrollOffset; index < end; index++) {
            int rowY = rowsTop() + (index - scrollOffset) * ROW_HEIGHT;
            int actionLeft = panelX + panelWidth - 16 - TOGGLE_BUTTON_WIDTH;
            CrossbowSetting setting = index == 0 ? null : settings[index - 1];
            boolean selected = setting == null ? state.masterEnabled() : data.getCrossbowPreference(setting);
            Component label = Component.translatable(setting == null ? "gui.foodhealing.crossbow.master" : setting.labelKey());
            Component detail = setting == null
                    ? Component.translatable(state.owned() ? "gui.foodhealing.crossbow.owned" : "gui.foodhealing.unacquired")
                    : Component.translatable("gui.foodhealing.crossbow.values", onOff(selected), onOff(CrossbowSettings.effective(data, setting)));
            Button toggle = Button.builder(onOff(selected), button -> {
                Object request = setting == null ? CrossbowSettingsView.masterRequest(data)
                        : CrossbowSettingsView.preferenceRequest(data, setting);
                if (request != null) PacketHandler.INSTANCE.sendToServer(request);
            }).bounds(actionLeft, rowY + 2, TOGGLE_BUTTON_WIDTH, 20)
                    .tooltip(Tooltip.create(Component.translatable(state.reasonKey()))).build();
            toggle.active = state.editable();
            addRenderableWidget(toggle);
            visibleRows.add(new VisibleRow(rowY, actionLeft, label,
                    List.of(label, detail, Component.translatable(state.reasonKey()),
                            Component.translatable("gui.foodhealing.crossbow.not_implemented")), detail));
        }
    }

    private static Component onOff(boolean enabled) {
        return Component.translatable(enabled ? "gui.foodhealing.crossbow.on" : "gui.foodhealing.crossbow.off");
    }

    private void addBaseStatControls(IShokugiData data) {
        int visibleCount = visibleRowCount();
        List<BaseStatRow> stats = viewMode == ViewMode.ADVANCED_STATS ? ADVANCED_STATS : BASE_STATS;
        int maxOffset = Math.max(0, stats.size() - visibleCount);
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxOffset));
        int end = Math.min(stats.size(), scrollOffset + visibleCount);

        for (int index = scrollOffset; index < end; index++) {
            BaseStatRow row = stats.get(index);
            int rowY = rowsTop() + (index - scrollOffset) * ROW_HEIGHT;
            visibleRows.add(new VisibleRow(rowY, panelX + panelWidth - 102,
                    Component.translatable("stat.foodhealing." + row.translationPath()),
                    List.of(Component.translatable("stat.foodhealing." + row.translationPath() + ".desc")),
                    viewMode == ViewMode.ADVANCED_STATS
                            ? Component.translatable("gui.foodhealing.advanced.level", data.getBaseStatPoints(row.statId()),
                                    statStatus(data, row.statId()))
                            : baseStatValue(data, row.statId())));

            long cost = FoodHealingBaseStats.cost(row.statId(), FoodHealingBaseStats.purchaseCount(data, row.statId()));
            Button purchase = Button.builder(Component.literal("+ " + cost + " SP"), button ->
                            PacketHandler.INSTANCE.sendToServer(new PurchaseBaseStatPacket(
                                    row.statId(), FoodHealingBaseStats.purchaseCount(data, row.statId()))))
                    .bounds(panelX + panelWidth - 102, rowY + 2, 86, 20)
                    .tooltip(Tooltip.create(baseStatPurchaseTooltip(row.statId())))
                    .build();
            purchase.active = data.getUnspentSkillPoints() >= cost && data.getSpentSkillPoints() <= Long.MAX_VALUE - cost
                    && FoodHealingBaseStats.purchaseCount(data, row.statId()) < Long.MAX_VALUE && isBaseStatAvailable(row.statId());
            addRenderableWidget(purchase);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + panelHeight, 0xE6101418);
        graphics.fill(panelX, panelY, panelX + panelWidth, panelY + 3, 0xFF52B788);
        graphics.drawString(font, title, panelX + 12, panelY + 11, 0xFFF4F7F5, false);

        renderSummary(graphics);
        for (int i = 0; i < visibleRows.size(); i++) {
            VisibleRow row = visibleRows.get(i);
            int background = i % 2 == 0 ? 0x55303A3D : 0x55232B2E;
            graphics.fill(panelX + 12, row.y(), panelX + panelWidth - 12, row.y() + 23, background);
            if (advanced() || viewMode == ViewMode.CROSSBOW_SETTINGS || viewMode == ViewMode.SETTINGS) graphics.enableScissor(
                    panelX + 19, row.y(), row.actionLeft() - ACTION_GAP, row.y() + 23);
            graphics.drawString(font, row.title(), panelX + 19, row.y() + 4, 0xFFF2F4F3, false);
            graphics.drawString(font, row.state(), panelX + 19, row.y() + 14, 0xFF9FD8C2, false);
            if (advanced() || viewMode == ViewMode.CROSSBOW_SETTINGS || viewMode == ViewMode.SETTINGS) graphics.disableScissor();
        }
        super.render(graphics, mouseX, mouseY, partialTick);

        for (VisibleRow row : visibleRows) {
            if (mouseX >= panelX + 12 && mouseX < row.actionLeft() - ACTION_GAP
                    && mouseY >= row.y() && mouseY < row.y() + 23) {
                var details = new java.util.ArrayList<>(row.tooltip());
                details.add(row.state());
                graphics.renderComponentTooltip(font, details, mouseX, mouseY);
                break;
            }
        }
    }

    private void renderSummary(GuiGraphics graphics) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return;
        }
        minecraft.player.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data -> {
            Component progression = Component.translatable("gui.foodhealing.progression",
                    data.getLevel(), data.getEatCount(), ClientFoodHealingState.getLevelUpRequirement(),
                    data.getUnspentSkillPoints(), data.getSpentSkillPoints());
            graphics.drawString(font, net.minecraft.locale.Language.getInstance().getVisualOrder(font.substrByWidth(progression, panelWidth - 24)), panelX + 12, panelY + 78, 0xFFD8E2DC, false);
            if (viewMode == ViewMode.CROSSBOW_SETTINGS) {
                graphics.drawString(font, Component.translatable("gui.foodhealing.crossbow.heading"), panelX + 12, panelY + 92, 0xFFF4F7F5, false);
                drawCrossbowSummary(graphics, Component.translatable("gui.foodhealing.crossbow.not_implemented"), 103);

            } else if (viewMode == ViewMode.SETTINGS) {
                drawCrossbowSummary(graphics, Component.translatable("gui.foodhealing.hud.keys"), 95);
            } else if (advanced() && !FoodHealingSkills.advancedUnlocked(data)) {
                int y = panelY + 94;
                for (var line : font.split(Component.translatable(data.advancedMigrationReady()
                        ? "gui.foodhealing.advanced.requires" : "gui.foodhealing.advanced.migration"), panelWidth - 24)) {
                    graphics.drawString(font, line, panelX + 12, y, 0xFFFFD166, false);
                    y += font.lineHeight + 1;
                }
            } else if (data.isLegacyMigrationPending()) {
                graphics.drawString(font, Component.translatable("gui.foodhealing.legacy_pending")
                        .withStyle(ChatFormatting.YELLOW), panelX + 12,
                        panelY + (viewMode == ViewMode.SKILLS ? 116 : 110), 0xFFFFD166, false);
            }
        });

        if (viewMode == ViewMode.STATUS) {
            minecraft.player.getCapability(FoodDiversityProvider.FOOD_DIVERSITY).ifPresent(data -> {
                Component diversity = Component.translatable("gui.foodhealing.diversity",
                        data.getUniqueFoodCount(), data.getAllEatenFoods().size(), data.getMaxHealthBonus());
                graphics.drawString(font, diversity, panelX + 12, panelY + 92, 0xFFB7E4C7, false);
            });
            minecraft.player.getCapability(ShokugiProvider.SHOKUGI_CAPA).ifPresent(data ->
                    graphics.drawString(font, rootStatus(data), panelX + 12, panelY + 103,
                            0xFFFFD166, false));
        }
    }

    private void drawCrossbowSummary(GuiGraphics graphics, Component text, int y) {
        graphics.drawString(font, net.minecraft.locale.Language.getInstance().getVisualOrder(font.substrByWidth(text, panelWidth - 24)), panelX + 12, panelY + y, 0xFFFFD166, false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        int direction = delta > 0.0D ? -1 : delta < 0.0D ? 1 : 0;
        if (direction != 0) {
            scrollOffset += direction;
            rebuildControls();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    private int rowsTop() {
        var player = Minecraft.getInstance().player;
        boolean pending = viewMode == ViewMode.SKILLS && player != null
                && player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                .map(IShokugiData::isLegacyMigrationPending).orElse(false);
        return panelY + (pending ? 132 : 118);
    }

    private int visibleRowCount() {
        return Math.max(1, (panelHeight - (rowsTop() - panelY) - 12) / ROW_HEIGHT);
    }

    private int currentStateHash() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            return 0;
        }
        int shokugiHash = minecraft.player.getCapability(ShokugiProvider.SHOKUGI_CAPA)
                .map(data -> data.serializeNBT().hashCode()).orElse(0);
        int diversityHash = minecraft.player.getCapability(FoodDiversityProvider.FOOD_DIVERSITY)
                .map(data -> data.getAllEatenFoods().hashCode() * 31 + data.getMaxHealthBonus()).orElse(0);
        return shokugiHash * 31 + diversityHash;
    }

    private static boolean canAttemptSkillPurchase(IShokugiData data,
                                                    FoodHealingSkills.SkillDefinition definition) {
        return FoodHealingSkills.purchaseStatus(data, definition.id(), data.getSkillLevel(definition.id()))
                == FoodHealingSkills.PurchaseResult.SUCCESS;
    }

    private static Component skillPurchaseTooltip(IShokugiData data,
                                                   FoodHealingSkills.SkillDefinition definition) {
        FoodHealingSkills.PurchaseResult status = FoodHealingSkills.purchaseStatus(
                data, definition.id(), data.getSkillLevel(definition.id()));
        return Component.translatable(status == FoodHealingSkills.PurchaseResult.SUCCESS
                ? "gui.foodhealing.purchase_skill" : status.messageKey());
    }

    private static Component statStatus(IShokugiData data, String id) {
        long cost = FoodHealingBaseStats.cost(id, FoodHealingBaseStats.purchaseCount(data, id));
        if (data.getBaseStatPoints(id) == Long.MAX_VALUE || data.getSpentSkillPoints() > Long.MAX_VALUE - cost)
            return Component.translatable("message.foodhealing.stat.limit");
        return Component.translatable(data.getUnspentSkillPoints() >= cost
                ? "gui.foodhealing.advanced.available" : "message.foodhealing.insufficient_sp");
    }

    private static boolean isBaseStatAvailable(String statId) {
        return FoodHealingBaseStats.isAvailable(statId);
    }

    private static Component baseStatPurchaseTooltip(String statId) {
        if (!isBaseStatAvailable(statId)) {
            return PurchaseMessages.stat(FoodHealingBaseStats.PurchaseResult.OPTIONAL_MOD_MISSING, statId);
        }
        return Component.translatable("gui.foodhealing.purchase_stat");
    }

    private static Component skillName(String skillId) {
        return Component.translatable("skill.foodhealing." + path(skillId) + ".name");
    }

    private static List<Component> skillTooltip(FoodHealingSkills.SkillDefinition definition) {
        List<Component> tooltip = new ArrayList<>();
        tooltip.add(Component.translatable("skill.foodhealing." + path(definition.id()) + ".description"));
        for (FoodHealingSkills.SkillRequirement requirement : definition.requirements()) {
            tooltip.add(Component.translatable("gui.foodhealing.prerequisite",
                    skillName(requirement.skillId()), requirement.level()));
        }
        if (FoodHealingSkills.needsAdvancedUnlock(definition.id())) {
            tooltip.add(Component.translatable("gui.foodhealing.advanced.conditions"));
        } else if (definition.openPrerequisites()) {
            tooltip.add(Component.translatable("gui.foodhealing.prerequisite.open")
                    .withStyle(ChatFormatting.YELLOW));
        } else if (definition.requirements().isEmpty()) {
            tooltip.add(Component.translatable("gui.foodhealing.prerequisite.none")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        return List.copyOf(tooltip);
    }

    private static Component rootStatus(IShokugiData data) {
        Minecraft minecraft = Minecraft.getInstance();
        long now = minecraft.level == null ? 0L : minecraft.level.getGameTime();
        long activeTicks = Math.max(0L, data.getRootActiveUntil() - now);
        if (activeTicks > 0L) {
            return Component.translatable("gui.foodhealing.root.active",
                    secondsCeil(activeTicks), data.getRootReservedNutrition());
        }
        long cooldownTicks = Math.max(0L, data.getRootCooldownUntil() - now);
        if (cooldownTicks > 0L) {
            return Component.translatable("gui.foodhealing.root.cooldown", secondsCeil(cooldownTicks));
        }
        long accumulationTicks = Math.max(0L, data.getRootAccumulationDeadline() - now);
        return Component.translatable("gui.foodhealing.root.accumulation",
                data.getRootAccumulatedNutrition(), secondsCeil(accumulationTicks));
    }

    private static long secondsCeil(long ticks) {
        return ticks / 20L + (ticks % 20L == 0L ? 0L : 1L);
    }

    private static Component skillStateText(IShokugiData data, FoodHealingSkills.SkillDefinition definition,
                                            int purchasedLevel, int effectiveLevel) {
        if (FoodHealingSkills.needsAdvancedUnlock(definition.id()) && purchasedLevel < definition.maxLevel()) {
            var status = FoodHealingSkills.purchaseStatus(data, definition.id(), purchasedLevel);
            return Component.translatable("gui.foodhealing.advanced.finite_level", purchasedLevel, definition.maxLevel(), Component.translatable(
                    status == FoodHealingSkills.PurchaseResult.SUCCESS ? "gui.foodhealing.advanced.available" : status.messageKey()));
        }
        if (purchasedLevel > 0) {
            return Component.translatable("gui.foodhealing.skill_level", purchasedLevel, definition.maxLevel());
        }
        if (effectiveLevel > 0) {
            return Component.translatable("gui.foodhealing.legacy_skill", effectiveLevel);
        }
        return Component.translatable("gui.foodhealing.unacquired");
    }

    private static Component baseStatValue(IShokugiData data, String statId) {
        if (statId.equals(FoodHealingBaseStatIds.BASE_DAMAGE_REDUCTION_LINEAR)) {
            return Component.translatable("gui.foodhealing.reduction_value",
                    data.getBaseStatPoints(statId),
                    data.getBaseStatPoints(FoodHealingBaseStatIds.BASE_DAMAGE_REDUCTION_TRANSCENDENCE));
        }
        if (statId.equals(FoodHealingBaseStatIds.HIGH_DIFFICULTY_REDUCTION_LINEAR)) {
            return Component.translatable("gui.foodhealing.reduction_value",
                    data.getBaseStatPoints(statId),
                    data.getBaseStatPoints(FoodHealingBaseStatIds.HIGH_DIFFICULTY_REDUCTION_TRANSCENDENCE));
        }
        return Component.translatable("gui.foodhealing.points_value", data.getBaseStatPoints(statId));
    }

    private static String path(String resourceId) {
        ResourceLocation id = ResourceLocation.tryParse(resourceId);
        return id == null ? "unknown" : id.getPath();
    }

    private enum ViewMode {
        SKILLS,
        STATUS,
        SETTINGS,
        ADVANCED_STATS, ADVANCED_SKILLS, CROSSBOW_SETTINGS
    }

    private record VisibleRow(int y, int actionLeft, Component title, List<Component> tooltip, Component state) {
    }

    private record BaseStatRow(String translationPath, String statId) {
    }
}
