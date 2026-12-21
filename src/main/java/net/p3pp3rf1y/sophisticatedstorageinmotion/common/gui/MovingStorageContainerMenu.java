package net.p3pp3rf1y.sophisticatedstorageinmotion.common.gui;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.common.gui.ISyncedContainer;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SophisticatedMenuProvider;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SortBy;
import net.p3pp3rf1y.sophisticatedcore.common.gui.StorageContainerMenuBase;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.*;
import net.p3pp3rf1y.sophisticatedcore.settings.itemdisplay.ItemDisplaySettingsCategory;
import net.p3pp3rf1y.sophisticatedcore.util.NoopStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageLinkedStorageHostWrapper;
import net.p3pp3rf1y.sophisticatedstorage.client.gui.StorageTranslationHelper;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.IMovingStorageEntity;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.MovingStorageData;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModEntities;
import net.p3pp3rf1y.sophisticatedstorageinmotion.network.MovingStorageSettingsPayload;
import org.jspecify.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

public class MovingStorageContainerMenu<T extends Entity & IMovingStorageEntity> extends StorageContainerMenuBase<IStorageWrapper> implements ISyncedContainer {
	protected final WeakReference<T> storageEntity;
	private final ItemStackIdentity openedIdentity;
	private final IStorageWrapper openedWrapper;

	private ContainerContents.@Nullable SettingsData lastSettingsData = null;

	public MovingStorageContainerMenu(int containerId, Player player, int entityId) {
		this(ModEntities.MOVING_STORAGE_CONTAINER_TYPE.get(), containerId, player, entityId);
	}

	public MovingStorageContainerMenu(MenuType<?> menuType, int containerId, Player player, int entityId) {
		super(menuType, containerId, player, getWrapper(player.level(), entityId), NoopStorageWrapper.INSTANCE, -1, false,
				instantiateExtraSlots(player.level(), entityId));
		if (!(player.level().getEntity(entityId) instanceof IMovingStorageEntity movingStorageEntity)) {
			throw new IllegalArgumentException("Incorrect entity with id " + entityId + " expected to find IMovingStorageEntity");
		}
		storageEntity = new WeakReference<>((T) movingStorageEntity);
		openedIdentity = ItemStackIdentity.of(movingStorageEntity);
		openedWrapper = storageWrapper;
		movingStorageEntity.getStorageHolder().startOpen(player, storageEntity.get());
	}

	private static List<Slot> instantiateExtraSlots(Level level, int entityId) {
		if (!(level.getEntity(entityId) instanceof IMovingStorageEntity movingStorage)) {
			return Collections.emptyList();
		}

		return movingStorage.instantiateExtraSlots();
	}

	public Optional<T> getStorageEntity() {
		return Optional.ofNullable(storageEntity.get());
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		getStorageEntity().ifPresent(storageEntity -> storageEntity.getStorageHolder().stopOpen(player, storageEntity));
	}

	private static IStorageWrapper getWrapper(Level level, int entityId) {
		if (!(level.getEntity(entityId) instanceof IMovingStorageEntity movingStorage)) {
			return NoopStorageWrapper.INSTANCE;
		}

		return movingStorage.getStorageHolder().getStorageWrapper();
	}

	public static MovingStorageContainerMenu<?> fromBuffer(int windowId, Inventory playerInventory, FriendlyByteBuf buffer) {
		return new MovingStorageContainerMenu<>(windowId, playerInventory.player, readMenuData(buffer, playerInventory.player));
	}

	public static void writeMenuData(FriendlyByteBuf buffer, Player player, int entityId) {
		buffer.writeInt(entityId);
		if (!(player.level() instanceof ServerLevel serverLevel) || !(player.level().getEntity(entityId) instanceof IMovingStorageEntity movingStorage)) {
			buffer.writeBoolean(false);
			return;
		}
		LinkedStorageEndpointData endpoint = movingStorage.getStorageItem().get(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT);
		if (endpoint == null || !LinkedStorageGroupsSavedData.get(serverLevel).manager().isEndpointMember(endpoint.groupId(), endpoint.endpointId())) {
			buffer.writeBoolean(false);
			return;
		}
		LinkedStorageGroupManager manager = LinkedStorageGroupsSavedData.get(serverLevel).manager();
		Optional<IStorageWrapper> host = manager.resolveVirtualHost(endpoint, false).filter(IStorageWrapper.class::isInstance).map(IStorageWrapper.class::cast);
		if (host.isEmpty()) {
			buffer.writeBoolean(false);
			return;
		}
		buffer.writeBoolean(true);
		buffer.writeUUID(endpoint.groupId());
		buffer.writeVarLong(manager.getRevision(endpoint.groupId()));
		ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.encode(buffer,
				((ILinkedStorageVirtualHost) host.get()).getLinkedStorageDisplayName().orElse(movingStorage.getStorageItem().getHoverName()));
		buffer.writeNbt((CompoundTag) ContainerContents.CODEC.encodeStart(player.registryAccess().createSerializationContext(NbtOps.INSTANCE),
				manager.resolveContents(endpoint.groupId()).orElseThrow().getContents(endpoint.groupId())).getOrThrow());
		buffer.writeVarInt(host.get().getInventoryHandler().size());
		buffer.writeVarInt(host.get().getUpgradeHandler().size());
		buffer.writeVarInt(host.get().getColumnsTaken());
		buffer.writeEnum(host.get().getSortBy());
		buffer.writeIdentifier(manager.getHostDescriptor(endpoint.groupId()).orElseThrow().factoryId());
		buffer.writeNbt(((ILinkedStorageVirtualHost) host.get()).getVirtualCarrierSnapshot().orElseThrow());
	}

	public static int readMenuData(FriendlyByteBuf buffer, Player player) {
		int entityId = buffer.readInt();
		if (!buffer.readBoolean())
			return entityId;
		java.util.UUID groupId = buffer.readUUID();
		long revision = buffer.readVarLong();
		Component groupName = ComponentSerialization.TRUSTED_CONTEXT_FREE_STREAM_CODEC.decode(buffer);
		CompoundTag contentsTag = buffer.readNbt();
		if (contentsTag == null)
			return entityId;
		ContainerContents contents = ContainerContents.CODEC.parse(player.registryAccess().createSerializationContext(NbtOps.INSTANCE), contentsTag)
				.getOrThrow();
		int inventorySlots = buffer.readVarInt();
		int upgradeSlots = buffer.readVarInt();
		int columnsTaken = buffer.readVarInt();
		SortBy sortBy = buffer.readEnum(SortBy.class);
		Identifier factoryId = buffer.readIdentifier();
		var virtualCarrier = buffer.readNbt();
		if (virtualCarrier == null)
			return entityId;
		ClientLinkedStorageContents.updateContents(groupId, revision, contents, groupName, inventorySlots, upgradeSlots, columnsTaken, sortBy);
		CompoundTag descriptor = new CompoundTag();
		descriptor.putString(LinkedStorageHostDescriptor.FACTORY_ID_TAG, factoryId.toString());
		descriptor.put(LinkedStorageHostDescriptor.VIRTUAL_CARRIER_TAG, virtualCarrier.copy());
		ClientLinkedStorageContents.updateHostDescriptor(groupId, descriptor);
		CompoundTag profiledCarrier = factoryId.equals(StorageLinkedStorageHostWrapper.FACTORY_ID)
				? StorageLinkedStorageHostWrapper.applyClientSnapshotProfile(virtualCarrier, groupName, inventorySlots, upgradeSlots)
				: virtualCarrier;
		if (player.level().getEntity(entityId) instanceof IMovingStorageEntity movingStorage
				&& movingStorage.getStorageItem().get(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT) instanceof LinkedStorageEndpointData endpoint
				&& groupId.equals(endpoint.groupId())) {
			ClientLinkedStorageContents.getContents(groupId).ifPresent(linkedContents -> movingStorage.getStorageHolder().bindClientLinkedStorage(
					(IStorageWrapper) LinkedStorageHostFactories.get(factoryId).orElseThrow().create(linkedContents, profiledCarrier)));
			ClientLinkedStorageContents.removeUpdatedGroup(groupId);
		}
		return entityId;
	}

	private record ItemStackIdentity(LinkedStorageEndpointData endpoint, Object item) {
		private static ItemStackIdentity of(IMovingStorageEntity entity) {
			return new ItemStackIdentity(entity.getStorageItem().get(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT), entity.getStorageItem().getItem());
		}
	}

	@Override
	public Optional<BlockPos> getBlockPosition() {
		return Optional.empty();
	}

	@Override
	public Optional<Entity> getEntity() {
		return getStorageEntity().map(e -> e);
	}

	@Override
	public Optional<java.util.UUID> getLinkedStorageGroupId() {
		return Optional.ofNullable(openedIdentity.endpoint()).map(LinkedStorageEndpointData::groupId);
	}

	@Override
	protected void onUpgradeChanged() {
		if (player.level().isClientSide()) {
			return;
		}
		storageWrapper.getSettingsHandler().getTypeCategory(ItemDisplaySettingsCategory.class).itemsChanged();
	}

	@Override
	public void openSettings() {
		if (isClientSide()) {
			sendToServer(data -> data.putString(ACTION_TAG, "openSettings"));
			return;
		}
		getStorageEntity()
				.ifPresent(entity -> player.openMenu(new SophisticatedMenuProvider((w, p, pl) -> instantiateSettingsContainerMenu(w, pl, entity.getId()),
						Component.translatable(StorageTranslationHelper.INSTANCE.translGui("settings.title")), false,
						buffer -> writeMenuData(buffer, player, entity.getId()))));
	}

	protected MovingStorageSettingsContainerMenu instantiateSettingsContainerMenu(int windowId, Player player, int entityId) {
		return new MovingStorageSettingsContainerMenu(windowId, player, entityId);
	}

	@Override
	protected boolean storageItemHasChanged() {
		return false; // the stack is only used for internal tracking in moving entities so it can't be swapped away by a player
	}

	@Override
	public boolean detectSettingsChangeAndReload() {
		if (openedIdentity.endpoint() != null && player.level().isClientSide()) {
			boolean snapshotChanged = ClientLinkedStorageContents.removeUpdatedGroup(openedIdentity.endpoint().groupId());
			boolean settingsChanged = ClientLinkedStorageContents.removeUpdatedSettings(openedIdentity.endpoint().groupId());
			return (snapshotChanged || settingsChanged) && ClientLinkedStorageContents.getContents(openedIdentity.endpoint().groupId()).map(contents -> {
				if (snapshotChanged)
					getStorageEntity().ifPresent(entity -> entity.getStorageHolder().refreshClientLinkedStorage());
				storageWrapper.getSettingsHandler().reloadFrom(contents.getContents(openedIdentity.endpoint().groupId()).settings());
				if (snapshotChanged) {
					storageWrapper.getUpgradeHandler().refreshUpgradeWrappers();
					refreshUpgradeControls();
				}
				return true;
			}).orElse(false);
		}
		if (player.level().isClientSide()) {
			return storageWrapper.getContentsUuid().map(uuid -> {
				MovingStorageData storage = MovingStorageData.get();
				if (storage.removeUpdatedStorageSettingsFlag(uuid)) {
					storageWrapper.getSettingsHandler().reloadFrom(storage.getContents(uuid).settings());
					return true;
				}
				return false;
			}).orElse(false);
		}
		return false;
	}

	@Override
	public boolean stillValid(Player player) {
		return getStorageEntity().map(se -> se.isAlive() && player.isWithinEntityInteractionRange(se, 4.0F) && !se.getStorageHolder().isPacked()
				&& openedIdentity.equals(ItemStackIdentity.of(se)) && openedWrapper == se.getStorageHolder().getStorageWrapper()
				&& (openedIdentity.endpoint() == null || openedWrapper != NoopStorageWrapper.INSTANCE
						&& (player.level().isClientSide() || player.level() instanceof ServerLevel serverLevel && LinkedStorageGroupsSavedData.get(serverLevel)
								.manager().isEndpointMember(openedIdentity.endpoint().groupId(), openedIdentity.endpoint().endpointId()))))
				.orElse(false);
	}

	@Override
	protected void sendStorageSettingsToClient() {
		if (player.level().isClientSide()) {
			return;
		}

		if (lastSettingsData == null || !lastSettingsData.equals(storageWrapper.getSettingsHandler().getSettingsData())) {
			lastSettingsData = storageWrapper.getSettingsHandler().getSettingsData().copy();

			if (openedIdentity.endpoint() != null) {
				if (player instanceof ServerPlayer serverPlayer && stillValid(player)) {
					PacketDistributor.sendToPlayer(serverPlayer, new LinkedStorageSettingsPayload(openedIdentity.endpoint().groupId(), lastSettingsData));
				}
				return;
			}
			storageWrapper.getContentsUuid().ifPresent(uuid -> {
				ContainerContents.SettingsData settingsData = storageWrapper.getSettingsHandler().getSettingsData();
				if (player instanceof ServerPlayer serverPlayer) {
					PacketDistributor.sendToPlayer(serverPlayer, new MovingStorageSettingsPayload(uuid, settingsData));
				}
			});
		}
	}

	public float getSlotFillPercentage(int slot) {
		IMovingStorageEntity entity = storageEntity.get();
		if (entity == null) {
			return 0;
		}
		List<Float> slotFillRatios = entity.getStorageHolder().getStorageWrapper().getRenderDataHandler().getDisplayData().slotFillRatios();
		return slot > -1 && slot < slotFillRatios.size() ? slotFillRatios.get(slot) : 0;
	}
}
