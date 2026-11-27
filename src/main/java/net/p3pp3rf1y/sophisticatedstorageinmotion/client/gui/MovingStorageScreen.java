package net.p3pp3rf1y.sophisticatedstorageinmotion.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.entity.player.Inventory;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointRole;
import net.p3pp3rf1y.sophisticatedcore.util.NoopStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.client.gui.StorageTranslationHelper;
import net.p3pp3rf1y.sophisticatedstorageinmotion.common.gui.MovingStorageContainerMenu;

import java.util.Optional;

public class MovingStorageScreen extends StorageScreenBase<MovingStorageContainerMenu<?>> {
	public static final int HORSE_VIEW_PADDING = HorseInventoryPanel.VIEW_PADDING;
	public static final int HORSE_VIEW_SIZE = HorseInventoryPanel.VIEW_SIZE;
	public static final int HORSE_WIDGET_WIDTH = HorseInventoryPanel.WIDTH;

	public static MovingStorageScreen constructScreen(MovingStorageContainerMenu<?> screenContainer, Inventory inv, Component title) {
		return new MovingStorageScreen(screenContainer, inv, title);
	}

	protected MovingStorageScreen(MovingStorageContainerMenu menu, Inventory playerInventory, Component title) {
		super(menu, playerInventory, title);
	}

	@Override
	public Optional<LinkedStorageEndpointRole> getLinkedStorageEndpointRole() {
		if (getMenu().getStorageWrapper() == NoopStorageWrapper.INSTANCE) {
			return Optional.empty();
		}
		return getMenu().getStorageEntity().flatMap(entity -> StorageBlockEntity.getLinkedStorageEndpointRole(entity.getStorageItem()));
	}

	@Override
	protected String getStorageSettingsTabTooltip() {
		return StorageTranslationHelper.INSTANCE.translGui("settings.tooltip");
	}

	@Override
	protected void updateExtraSlotsPositions() {
		super.updateExtraSlotsPositions();

		getMenu().getStorageEntity().ifPresent(entity -> {
			if (entity instanceof AbstractChestedHorse) {
				HorseInventoryPanel.updateSlotPositions(getMenu().getExtraSlots(), inventoryLabelX, inventoryLabelY);
			}
		});
	}

	@Override
	protected void extractBg(GuiGraphicsExtractor guiGraphics, float partialTicks, int mouseX, int mouseY) {
		super.extractBg(guiGraphics, partialTicks, mouseX, mouseY);
		getMenu().getStorageEntity().ifPresent(entity -> {
			if (entity instanceof AbstractChestedHorse horse) {
				HorseInventoryPanel.render(guiGraphics, horse, getHorseControlRectangle(), mouseX, mouseY);
			}
		});
	}

	public Rect2i getHorseControlRectangle() {
		return HorseInventoryPanel.getRectangle(getLeftX(), getTopY(), inventoryLabelX, inventoryLabelY);
	}

	public Optional<Rect2i> getHorseControlExclusionArea() {
		return getMenu().getStorageEntity().filter(AbstractChestedHorse.class::isInstance).map(entity -> getHorseControlRectangle());
	}

	@Override
	protected void renderDebugExclusionAreas(GuiGraphicsExtractor graphics) {
		super.renderDebugExclusionAreas(graphics);
		if (GuiHelper.DEBUG_RENDER_EXCLUSION_AREAS) {
			getHorseControlExclusionArea().ifPresent(area -> GuiHelper.renderDebugExclusionArea(graphics, area, 0xFF00FFFF));
		}
	}
}
