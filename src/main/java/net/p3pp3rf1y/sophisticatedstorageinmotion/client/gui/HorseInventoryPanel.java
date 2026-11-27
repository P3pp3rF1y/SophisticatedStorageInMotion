package net.p3pp3rf1y.sophisticatedstorageinmotion.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.inventory.Slot;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;

import java.util.List;

final class HorseInventoryPanel {
	static final int VIEW_PADDING = 7;
	static final int VIEW_SIZE = 52;
	static final int WIDTH = VIEW_SIZE + VIEW_PADDING * 2 + 4 + 18;
	static final int HEIGHT = VIEW_SIZE + VIEW_PADDING * 2;
	private static final Identifier SADDLE_SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot/saddle");
	private static final Identifier LLAMA_ARMOR_SLOT_SPRITE = Identifier.withDefaultNamespace("container/slot/llama_armor");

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

	static void render(GuiGraphicsExtractor graphics, AbstractChestedHorse horse, Rect2i rectangle, int mouseX, int mouseY) {
		int x = rectangle.getX();
		int y = rectangle.getY();
		int slotX = x + VIEW_PADDING;
		int slotY = y + HEIGHT - VIEW_PADDING - 18;
		GuiHelper.renderControlBackground(graphics, x, y, WIDTH, HEIGHT, 128, 0, 128, 256);
		if (horse.canUseSlot(EquipmentSlot.SADDLE) && horse.is(EntityTypeTags.CAN_EQUIP_SADDLE)) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, SADDLE_SLOT_SPRITE, slotX, slotY, 18, 18);
		}
		if (horse.canUseSlot(EquipmentSlot.BODY) && horse instanceof Llama) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, LLAMA_ARMOR_SLOT_SPRITE, slotX, slotY, 18, 18);
		}
		int entityViewX = x + WIDTH - VIEW_PADDING - VIEW_SIZE;
		int entityViewY = y + VIEW_PADDING;
		graphics.fill(entityViewX, entityViewY, entityViewX + VIEW_SIZE, entityViewY + VIEW_SIZE, 0xFF_000000);
		InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, entityViewX, entityViewY, entityViewX + VIEW_SIZE, entityViewY + VIEW_SIZE, 17, 0.25F,
				mouseX, mouseY, horse);
	}
}
