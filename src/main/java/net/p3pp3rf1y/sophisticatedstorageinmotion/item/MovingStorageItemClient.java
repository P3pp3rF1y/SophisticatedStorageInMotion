package net.p3pp3rf1y.sophisticatedstorageinmotion.item;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.p3pp3rf1y.sophisticatedcore.api.IStashStorageItem.StashResult;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.util.SimpleItemContent;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.entity.MovingStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageItemClient;
import net.p3pp3rf1y.sophisticatedstorage.item.TankBlockItem;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.MovingStorageData;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModDataComponents;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

import static net.p3pp3rf1y.sophisticatedstorage.init.ModDataComponents.LOCKED;

public class MovingStorageItemClient {
	private static final int MAX_CACHED_STORAGE_PREVIEWS = 256;
	private static final int MAX_CACHED_CANDIDATES_PER_PREVIEW = 256;

	@Nullable
	private static PreviewCache previewCache;

	public static void invalidateStashPreviews() {
		previewCache = null;
	}

	static StashResult getItemStashable(ItemStack storageStack, ItemStack stack) {
		Minecraft minecraft = Minecraft.getInstance();
		if (!minecraft.isSameThread()) {
			return MovingStorageItem.getItemStashable(MovingStorageItem.createPreview(storageStack), stack);
		}
		ClientLevel level = minecraft.level;
		if (level == null) {
			invalidateStashPreviews();
			return MovingStorageItem.getItemStashable(MovingStorageItem.createPreview(storageStack), stack);
		}
		MovingStorageData storageData = MovingStorageData.get();
		SimpleItemContent storageItem = storageStack.getOrDefault(ModDataComponents.STORAGE_ITEM, SimpleItemContent.EMPTY);
		boolean locked = storageStack.getOrDefault(LOCKED, false);
		long tick = level.getGameTime();
		UUID uuid = storageItem.get(ModCoreDataComponents.STORAGE_UUID);
		long revision = uuid == null ? 0 : storageData.getContentsRevision(uuid);
		if (previewCache == null || !previewCache.matches(level, tick, storageData)) {
			previewCache = new PreviewCache(new WeakReference<>(level), tick, storageData, new IdentityHashMap<>());
		}
		StashPreview preview = previewCache.previews.get(storageItem);
		if (preview == null || preview.locked != locked || preview.revision != revision) {
			if (preview == null && previewCache.previews.size() >= MAX_CACHED_STORAGE_PREVIEWS) {
				return MovingStorageItem.getItemStashable(MovingStorageItem.createPreview(storageStack), stack);
			}
			preview = new StashPreview(locked, revision, MovingStorageItem.createPreview(storageStack), new HashMap<>());
			previewCache.previews.put(storageItem, preview);
		}
		return preview.getResult(stack);
	}

	private record Candidate(ItemResource resource, int count) {
	}

	private record PreviewCache(WeakReference<ClientLevel> level, long tick, MovingStorageData storageData, Map<SimpleItemContent, StashPreview> previews) {
		private boolean matches(ClientLevel currentLevel, long currentTick, MovingStorageData currentStorageData) {
			return level.get() == currentLevel && tick == currentTick && storageData == currentStorageData;
		}
	}

	private record StashPreview(boolean locked, long revision, MovingStorageWrapper wrapper, Map<Candidate, StashResult> results) {
		private StashResult getResult(ItemStack stack) {
			Candidate candidate = new Candidate(ItemResource.of(stack), stack.getCount());
			StashResult cached = results.get(candidate);
			if (cached != null) {
				return cached;
			}
			if (results.size() >= MAX_CACHED_CANDIDATES_PER_PREVIEW) {
				return MovingStorageItem.getItemStashable(wrapper, stack);
			}
			return results.computeIfAbsent(candidate, ignored -> MovingStorageItem.getItemStashable(wrapper, stack));
		}
	}

	@Nullable
	public static TooltipComponent getTooltipImage(ItemStack stack) {
		ItemStack inner = MovingStorageItem.getStorageItem(stack);
		if (inner.getItem() instanceof TankBlockItem) {
			return inner.getItem().getTooltipImage(inner).orElse(null);
		}
		if (StorageBlockEntity.hasLinkedStorageEndpoint(inner)) {
			return StorageItemClient.getTooltipImage(inner, stack);
		}
		Minecraft mc = Minecraft.getInstance();
		if (Minecraft.getInstance().hasShiftDown() || (mc.player != null && !mc.player.containerMenu.getCarried().isEmpty())) {
			return new MovingStorageItem.MovingStorageContentsTooltip(stack);
		}
		return null;
	}
}
