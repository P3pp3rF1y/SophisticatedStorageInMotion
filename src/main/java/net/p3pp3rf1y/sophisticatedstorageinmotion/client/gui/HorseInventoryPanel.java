package net.p3pp3rf1y.sophisticatedstorageinmotion.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.horse.AbstractChestedHorse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.minecraft.world.inventory.Slot;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;

import java.util.List;

final class HorseInventoryPanel {
	static final int VIEW_PADDING = 7;
	static final int VIEW_SIZE = 52;
	static final int WIDTH = VIEW_SIZE + VIEW_PADDING * 2 + 4 + 18;
	static final int HEIGHT = VIEW_SIZE + VIEW_PADDING * 2;
	private static final ResourceLocation HORSE_INVENTORY_LOCATION = new ResourceLocation("textures/gui/container/horse.png");

	private HorseInventoryPanel() {
	}

	static void updateSlotPositions(List<Slot> equipmentSlots, int inventoryLabelX, int inventoryLabelY) {
		for (Slot slot : equipmentSlots) {
			if (slot.isActive()) {
				slot.x = inventoryLabelX - 90;
				slot.y = inventoryLabelY + 70;
			}
		}
	}

	static Rect2i getRectangle(int left, int top, int inventoryLabelX, int inventoryLabelY) {
		return new Rect2i(left + inventoryLabelX - WIDTH - 10, top + inventoryLabelY + 28, WIDTH, HEIGHT);
	}

	static void render(GuiGraphics graphics, AbstractChestedHorse horse, Rect2i rectangle, int mouseX, int mouseY) {
		int x = rectangle.getX();
		int y = rectangle.getY();
		int slotX = x + VIEW_PADDING;
		int slotY = y + HEIGHT - VIEW_PADDING - 18;
		GuiHelper.renderControlBackground(graphics, x, y, WIDTH, HEIGHT, 128, 0, 128, 256);
		if (horse.isSaddleable()) {
			graphics.blit(HORSE_INVENTORY_LOCATION, slotX, slotY, 18, 220, 18, 18);
		}
		if (horse.canWearArmor() && horse instanceof Llama) {
			graphics.blit(HORSE_INVENTORY_LOCATION, slotX, slotY, 36, 220, 18, 18);
		}
		int entityViewX = x + WIDTH - VIEW_PADDING - VIEW_SIZE;
		int entityViewY = y + VIEW_PADDING;
		graphics.fill(entityViewX, entityViewY, entityViewX + VIEW_SIZE, entityViewY + VIEW_SIZE, 0xFF_000000);
		InventoryScreen.renderEntityInInventoryFollowsMouse(graphics, entityViewX + VIEW_SIZE / 2, entityViewY + VIEW_SIZE - VIEW_PADDING, 17,
				entityViewX + VIEW_SIZE / 2 - mouseX, entityViewY + VIEW_PADDING - mouseY, horse);
	}
}
