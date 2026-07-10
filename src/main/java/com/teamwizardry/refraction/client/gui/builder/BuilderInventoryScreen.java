package com.teamwizardry.refraction.client.gui.builder;

import com.teamwizardry.refraction.common.container.BuilderMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * Procedural "hard-light console" chest screen for {@link BuilderMenu} (same palette as the guide
 * book). Drawn instead of a texture because the grid is 3, 6 or 7 rows / 9 or 12 columns wide
 * depending on the builder bank's size.
 */
@OnlyIn(Dist.CLIENT)
public class BuilderInventoryScreen extends AbstractContainerScreen<BuilderMenu> {

	private static final int COLOR_CASING = 0xFF12161C;
	private static final int COLOR_CASING_EDGE = 0x8830C8E8;
	private static final int COLOR_SLOT_BG = 0xFF1A222B;
	private static final int COLOR_SLOT_EDGE = 0x4430C8E8;
	private static final int COLOR_TEXT = 0xFFD9E6F2;

	public BuilderInventoryScreen(BuilderMenu menu, Inventory playerInv, Component title) {
		super(menu, playerInv, title);
		imageWidth = menu.imageWidth();
		imageHeight = menu.imageHeight();
		inventoryLabelX = (imageWidth - 162) / 2 + 1;
		inventoryLabelY = menu.inventoryY() - 11;
	}

	@Override
	public void render(@javax.annotation.Nonnull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
		renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(@javax.annotation.Nonnull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
		int bx = leftPos, by = topPos;
		graphics.fill(bx, by, bx + imageWidth, by + imageHeight, COLOR_CASING);
		graphics.fill(bx, by, bx + imageWidth, by + 1, COLOR_CASING_EDGE);
		graphics.fill(bx, by + imageHeight - 1, bx + imageWidth, by + imageHeight, COLOR_CASING_EDGE);
		graphics.fill(bx, by, bx + 1, by + imageHeight, COLOR_CASING_EDGE);
		graphics.fill(bx + imageWidth - 1, by, bx + imageWidth, by + imageHeight, COLOR_CASING_EDGE);

		for (Slot slot : menu.slots) {
			int sx = bx + slot.x - 1, sy = by + slot.y - 1;
			graphics.fill(sx, sy, sx + 18, sy + 18, COLOR_SLOT_EDGE);
			graphics.fill(sx + 1, sy + 1, sx + 17, sy + 17, COLOR_SLOT_BG);
		}
	}

	@Override
	protected void renderLabels(@javax.annotation.Nonnull GuiGraphics graphics, int mouseX, int mouseY) {
		graphics.drawString(font, title, titleLabelX, titleLabelY, COLOR_TEXT, false);
		graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, COLOR_TEXT, false);
	}
}
