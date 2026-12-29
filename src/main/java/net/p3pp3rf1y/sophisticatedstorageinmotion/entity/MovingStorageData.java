package net.p3pp3rf1y.sophisticatedstorageinmotion.entity;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.neoforged.fml.util.thread.SidedThreadGroups;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageSavedData;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedstorage.block.ItemContentsStorage;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageBlockEntity;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.entity.MovingStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorageinmotion.SophisticatedStorageInMotion;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.*;

public class MovingStorageData extends SavedData implements IStorageSavedData {
	private static final String SAVED_DATA_PREFIX = SophisticatedStorageInMotion.MOD_ID + "/";

	private CompoundTag movingStorageContents = new CompoundTag();

	private boolean toRemove = false;
	private static final Map<UUID, MovingStorageData> clientStorageCopy = new HashMap<>(); // TODO maybe change to cache so that deleted ones get removed?
	private final Set<UUID> updatedStorageSettingsFlags = new HashSet<>();

	private MovingStorageData() {
	}

	public static Optional<CompoundTag> findPreviewContents(ServerLevel level, UUID storageId) {
		ServerLevel overworld = level.getServer().getLevel(Level.OVERWORLD);
		MovingStorageData data = overworld.getDataStorage().get(new Factory<>(MovingStorageData::new, MovingStorageData::load), SAVED_DATA_PREFIX + storageId);
		return data == null || data.toRemove ? Optional.empty() : Optional.of(data.getContents());
	}

	public static MovingStorageData get(UUID storageId) {
		if (Thread.currentThread().getThreadGroup() == SidedThreadGroups.SERVER) {
			MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
			if (server != null) {
				ServerLevel overworld = server.getLevel(Level.OVERWORLD);
				// noinspection ConstantConditions - by this time overworld is loaded
				DimensionDataStorage storage = overworld.getDataStorage();
				return storage.computeIfAbsent(new Factory<>(MovingStorageData::new, MovingStorageData::load), SAVED_DATA_PREFIX + storageId);
			}
		}
		return clientStorageCopy.computeIfAbsent(storageId, id -> new MovingStorageData());
	}

	public static MovingStorageData load(CompoundTag nbt, HolderLookup.Provider registries) {
		MovingStorageData storageData = new MovingStorageData();
		storageData.movingStorageContents = nbt;
		return storageData;
	}

	public static void moveToItemStorage(ItemStack storageItem, UUID storageId) {
		MovingStorageData storageData = get(storageId);
		CompoundTag contents = storageData.getContents();
		contents.put(StorageWrapper.RENDER_INFO_TAG, storageItem.getOrDefault(ModCoreDataComponents.RENDER_INFO_TAG, CustomData.EMPTY).copyTag());
		CompoundTag fullContents = new CompoundTag();
		fullContents.put(StorageBlockEntity.STORAGE_WRAPPER_TAG, contents);

		ItemContentsStorage.get().setStorageContents(storageId, fullContents);

		storageData.removeStorageContents();
	}

	@Override
	public CompoundTag save(CompoundTag compound, HolderLookup.Provider registries) {
		if (movingStorageContents != null) {
			return movingStorageContents;
		}
		return new CompoundTag();
	}

	public void removeStorageContents() {
		toRemove = true;
		setDirty();
	}

	@Override
	public void save(File file, HolderLookup.Provider registries) {
		if (toRemove) {
			file.delete();
		} else {
			try {
				Files.createDirectories(file.toPath().getParent());
			} catch (IOException e) {
				SophisticatedStorageInMotion.LOGGER.error("Failed to create directories for moving storage data", e);
			}
			super.save(file, registries);
		}
	}

	public void setContents(UUID storageUuid, CompoundTag contents) {
		for (String key : contents.getAllKeys()) {
			// noinspection ConstantConditions - the key is one of the tag keys so there's no reason it wouldn't exist here
			movingStorageContents.put(key, contents.get(key));

			if (key.equals(MovingStorageWrapper.SETTINGS_TAG)) {
				updatedStorageSettingsFlags.add(storageUuid);
			}
		}
		setDirty();
	}

	public CompoundTag getContents() {
		return movingStorageContents;
	}

	public void setContents(CompoundTag contents) {
		movingStorageContents = contents;
		toRemove = false;
		setDirty();
	}

	@Override
	public void markChanged() {
		setDirty();
	}

	public boolean removeUpdatedStorageSettingsFlag(UUID backpackUuid) {
		return updatedStorageSettingsFlags.remove(backpackUuid);
	}
}
