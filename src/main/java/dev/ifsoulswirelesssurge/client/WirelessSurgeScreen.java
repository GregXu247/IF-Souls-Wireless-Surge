package dev.ifsoulswirelesssurge.client;

import dev.ifsoulswirelesssurge.IFSoulsWirelessSurge;
import dev.ifsoulswirelesssurge.linker.SoulLinkerItem;
import dev.ifsoulswirelesssurge.menu.WirelessSurgeMenu;
import dev.ifsoulswirelesssurge.surge.BoundFace;
import dev.ifsoulswirelesssurge.surge.WirelessSurgeBlockEntity;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;

/** Surge slot, capacity, and the list of bound faces (hover a line for coordinates and status). */
public class WirelessSurgeScreen extends AbstractContainerScreen<WirelessSurgeMenu> {
    private static final String KEY = "gui." + IFSoulsWirelessSurge.MOD_ID + ".";
    private static final String MSG = "message." + IFSoulsWirelessSurge.MOD_ID + ".";
    private static final int LIST_X = 7;
    private static final int LIST_Y = 42;
    private static final int LIST_W = 162;
    private static final int LINE_H = 11;
    private static final int LINES = 5;
    private static final int LIST_H = LINES * LINE_H + 4;

    private int scroll;

    public WirelessSurgeScreen(WirelessSurgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = WirelessSurgeMenu.INVENTORY_Y + 82;
        inventoryLabelY = WirelessSurgeMenu.INVENTORY_Y - 11;
    }

    private List<WirelessSurgeBlockEntity.Binding> bindings() {
        WirelessSurgeBlockEntity surge = minecraft == null || minecraft.player == null ? null : menu.surge(minecraft.player);
        return surge == null ? List.of() : surge.bindings();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        int line = hoveredLine(mouseX, mouseY);
        List<WirelessSurgeBlockEntity.Binding> bindings = bindings();
        if (line >= 0 && line < bindings.size()) {
            WirelessSurgeBlockEntity.Binding binding = bindings.get(line);
            BoundFace face = binding.face();
            graphics.renderComponentTooltip(font, List.of(
                    blockName(face).copy().withStyle(ChatFormatting.WHITE),
                    SoulLinkerItem.pos(face.pos()).withStyle(ChatFormatting.GRAY),
                    Component.translatable(MSG + "dir." + face.face().getSerializedName()).withStyle(ChatFormatting.GRAY),
                    Component.translatable(KEY + "status." + binding.status().name().toLowerCase())
                            .withStyle(style -> style.withColor(SurgeColors.of(binding.status())))), mouseX, mouseY);
        }
    }

    private int hoveredLine(int mouseX, int mouseY) {
        int x = mouseX - leftPos - LIST_X;
        int y = mouseY - topPos - LIST_Y - 2;
        if (x < 0 || x >= LIST_W || y < 0 || y >= LINES * LINE_H) {
            return -1;
        }
        return scroll + y / LINE_H;
    }

    private Component blockName(BoundFace face) {
        Level level = minecraft == null ? null : minecraft.level;
        if (level == null || !level.isLoaded(face.pos())) {
            return Component.translatable(KEY + "unloaded");
        }
        return level.getBlockState(face.pos()).getBlock().getName();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = leftPos;
        int y = topPos;
        panel(graphics, x, y, imageWidth, imageHeight);
        slot(graphics, x + WirelessSurgeMenu.SURGE_SLOT_X - 1, y + WirelessSurgeMenu.SURGE_SLOT_Y - 1);
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                slot(graphics, x + 7 + col * 18, y + WirelessSurgeMenu.INVENTORY_Y - 1 + row * 18);
            }
        }
        for (int col = 0; col < 9; col++) {
            slot(graphics, x + 7 + col * 18, y + WirelessSurgeMenu.INVENTORY_Y + 57);
        }
        // binding list well
        graphics.fill(x + LIST_X, y + LIST_Y, x + LIST_X + LIST_W, y + LIST_Y + LIST_H, 0xFF373737);
        graphics.fill(x + LIST_X + 1, y + LIST_Y + 1, x + LIST_X + LIST_W, y + LIST_Y + LIST_H, 0xFFFFFFFF);
        graphics.fill(x + LIST_X + 1, y + LIST_Y + 1, x + LIST_X + LIST_W - 1, y + LIST_Y + LIST_H - 1, 0xFF1C1526);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        List<WirelessSurgeBlockEntity.Binding> bindings = bindings();
        WirelessSurgeBlockEntity surge = minecraft == null || minecraft.player == null ? null : menu.surge(minecraft.player);
        int capacity = surge == null ? 0 : surge.surgeCount();
        int textX = WirelessSurgeMenu.SURGE_SLOT_X + 22;
        graphics.drawString(font, Component.translatable(KEY + "surges", capacity), textX, 20, 0x404040, false);
        graphics.drawString(font, Component.translatable(KEY + "bound", bindings.size(), capacity), textX, 30, 0x404040, false);

        scroll = Mth.clamp(scroll, 0, Math.max(0, bindings.size() - LINES));
        if (bindings.isEmpty()) {
            Component hint = Component.translatable(KEY + "empty");
            graphics.drawString(font, hint, LIST_X + (LIST_W - font.width(hint)) / 2, LIST_Y + LIST_H / 2 - 4, 0x8A7A9C, false);
            return;
        }
        for (int i = 0; i < LINES && scroll + i < bindings.size(); i++) {
            WirelessSurgeBlockEntity.Binding binding = bindings.get(scroll + i);
            int lineY = LIST_Y + 3 + i * LINE_H;
            int colour = SurgeColors.of(binding.status());
            graphics.fill(LIST_X + 4, lineY + 1, LIST_X + 10, lineY + 7, 0xFF000000 | colour);
            Component dir = Component.translatable(MSG + "dir." + binding.face().face().getSerializedName());
            int dirWidth = font.width(dir);
            String index = (scroll + i + 1) + ". ";
            String name = font.plainSubstrByWidth(index + blockName(binding.face()).getString(), LIST_W - 22 - dirWidth);
            graphics.drawString(font, name, LIST_X + 14, lineY, 0xE6E0F0, false);
            graphics.drawString(font, dir, LIST_X + LIST_W - 4 - dirWidth, lineY, 0xB9A6D6, false);
        }
        if (bindings.size() > LINES) {
            String more = (scroll + 1) + "-" + Math.min(bindings.size(), scroll + LINES) + "/" + bindings.size();
            graphics.drawString(font, more, imageWidth - 8 - font.width(more), inventoryLabelY, 0x404040, false);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollY) {
        if (hoveredLine((int) mouseX, (int) mouseY) >= 0 || isHoveringList(mouseX, mouseY)) {
            scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, Math.max(0, bindings().size() - LINES));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollY);
    }

    private boolean isHoveringList(double mouseX, double mouseY) {
        return isHovering(LIST_X, LIST_Y, LIST_W, LIST_H, mouseX, mouseY);
    }

    /** Vanilla-style raised grey panel. */
    private static void panel(GuiGraphics graphics, int x, int y, int w, int h) {
        graphics.fill(x + 1, y, x + w - 1, y + h, 0xFF000000);
        graphics.fill(x, y + 1, x + w, y + h - 1, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFFFFFFF);
        graphics.fill(x + 2, y + 2, x + w - 1, y + h - 1, 0xFF555555);
        graphics.fill(x + 2, y + 2, x + w - 2, y + h - 2, 0xFFC6C6C6);
    }

    /** Vanilla-style sunken 18x18 slot. */
    private static void slot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + 18, y + 18, 0xFF373737);
        graphics.fill(x + 1, y + 1, x + 18, y + 18, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
    }
}
