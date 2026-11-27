package net.p3pp3rf1y.sophisticatedstorageinmotion.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointRole;
import net.p3pp3rf1y.sophisticatedcore.util.NoopStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.client.gui.TankScreen;
import net.p3pp3rf1y.sophisticatedstorageinmotion.common.gui.MovingTankEntityContainerMenu;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.IMovingStorageEntity;

import java.util.List;
import java.util.Optional;

public class MovingTankScreen extends TankScreen<MovingTankEntityContainerMenu> {
	public MovingTankScreen(MovingTankEntityContainerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Override
	protected void updateExtraSlotsPositions() {
		super.updateExtraSlotsPositions();
		getMenu().getEntity().filter(AbstractChestedHorse.class::isInstance).ifPresent(entity -> {
			List<Slot> slots = getMenu().getExtraSlots();
			HorseInventoryPanel.updateSlotPositions(slots.subList(4, slots.size()), inventoryLabelX, inventoryLabelY);
		});
	}

	@Override
	protected void extractBg(GuiGraphicsExtractor graphics, float partialTicks, int mouseX, int mouseY) {
		super.extractBg(graphics, partialTicks, mouseX, mouseY);
		getMenu().getEntity().filter(AbstractChestedHorse.class::isInstance).map(AbstractChestedHorse.class::cast)
				.ifPresent(horse -> HorseInventoryPanel.render(graphics, horse, getHorseControlRectangle(), mouseX, mouseY));
	}

	public Rect2i getHorseControlRectangle() {
		return HorseInventoryPanel.getRectangle(getLeftX(), getTopY(), inventoryLabelX, inventoryLabelY);
	}

	public Optional<Rect2i> getHorseControlExclusionArea() {
		return getMenu().getEntity().filter(AbstractChestedHorse.class::isInstance).map(entity -> getHorseControlRectangle());
	}

	@Override
	protected void renderDebugExclusionAreas(GuiGraphicsExtractor graphics) {
		super.renderDebugExclusionAreas(graphics);
		if (GuiHelper.DEBUG_RENDER_EXCLUSION_AREAS) {
			getHorseControlExclusionArea().ifPresent(area -> GuiHelper.renderDebugExclusionArea(graphics, area, 0xFF00FFFF));
		}
	}

	@Override
	public Optional<LinkedStorageEndpointRole> getLinkedStorageEndpointRole() {
		if (getMenu().getStorageWrapper() == NoopStorageWrapper.INSTANCE) {
			return Optional.empty();
		}
		return getMenu().getEntity().flatMap(entity -> StorageBlockEntity.getLinkedStorageEndpointRole(((IMovingStorageEntity) entity).getStorageItem()));
	}
}
