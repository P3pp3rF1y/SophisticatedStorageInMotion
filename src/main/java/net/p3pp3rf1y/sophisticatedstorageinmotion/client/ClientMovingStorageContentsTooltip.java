package net.p3pp3rf1y.sophisticatedstorageinmotion.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.client.render.ClientStorageContentsTooltipBase;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.network.ItemStackReference;
import net.p3pp3rf1y.sophisticatedcore.util.SimpleItemContent;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.MovingStorageData;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModDataComponents;
import net.p3pp3rf1y.sophisticatedstorageinmotion.item.MovingStorageItem;
import net.p3pp3rf1y.sophisticatedstorageinmotion.network.RequestMovingStorageInventoryContentsPayload;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.UUID;

import static net.p3pp3rf1y.sophisticatedstorage.init.ModDataComponents.LOCKED;

public class ClientMovingStorageContentsTooltip extends ClientStorageContentsTooltipBase {
	private final ItemStack movingStorage;
	@Nullable
	private static PreviewSnapshot activeSnapshot;
	@Nullable
	private PreviewSnapshot snapshot;

	public static void clearPreview() {
		activeSnapshot = null;
		refreshContents();
	}

	public static void onWorldLoad(LevelEvent.Load event) {
		if (!event.getLevel().isClientSide()) {
			return;
		}
		clearPreview();
		lastRequestTime = 0;
	}

	@Override
	public void extractImage(Font font, int leftX, int topY, int width, int height, GuiGraphicsExtractor guiGraphics) {
		extractTooltip(font, leftX, topY, guiGraphics);
	}

	public ClientMovingStorageContentsTooltip(MovingStorageItem.MovingStorageContentsTooltip tooltip) {
		movingStorage = tooltip.getMovingStorage();
	}

	@Override
	protected IStorageWrapper getTooltipStorageWrapper() {
		if (activeSnapshot == null || !activeSnapshot.matches(movingStorage)) {
			activeSnapshot = new PreviewSnapshot(new WeakReference<>(Minecraft.getInstance().level),
					movingStorage.getOrDefault(ModDataComponents.STORAGE_ITEM, SimpleItemContent.EMPTY), movingStorage.getOrDefault(LOCKED, false),
					MovingStorageData.get(), getContentsRevision(movingStorage), MovingStorageItem.createPreview(movingStorage));
			refreshContents();
		}
		snapshot = activeSnapshot;
		return snapshot.wrapper;
	}

	@Override
	protected boolean isTooltipStorageWrapperStale() {
		return snapshot == null || snapshot != activeSnapshot || !snapshot.matches(movingStorage);
	}

	private static long getContentsRevision(ItemStack movingStorage) {
		SimpleItemContent inner = movingStorage.getOrDefault(ModDataComponents.STORAGE_ITEM, SimpleItemContent.EMPTY);
		UUID uuid = inner.get(ModCoreDataComponents.STORAGE_UUID);
		return uuid == null ? 0 : MovingStorageData.get().getContentsRevision(uuid);
	}

	private record PreviewSnapshot(WeakReference<ClientLevel> level, SimpleItemContent storageItem, boolean locked, MovingStorageData storageData,
			long revision, IStorageWrapper wrapper) {
		private boolean matches(ItemStack movingStorage) {
			return level.get() == Minecraft.getInstance().level && storageData == MovingStorageData.get() && revision == getContentsRevision(movingStorage)
					&& storageItem == movingStorage.getOrDefault(ModDataComponents.STORAGE_ITEM, SimpleItemContent.EMPTY)
					&& locked == movingStorage.getOrDefault(LOCKED, false);
		}
	}

	@Override
	protected void sendInventorySyncRequest(UUID uuid) {
		if (Minecraft.getInstance().player != null) {
			ItemStackReference.find(Minecraft.getInstance().player, movingStorage)
					.ifPresent(reference -> ClientPacketDistributor.sendToServer(new RequestMovingStorageInventoryContentsPayload(uuid, reference)));
		}
	}
}
