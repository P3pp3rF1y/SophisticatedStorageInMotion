package net.p3pp3rf1y.sophisticatedstorageinmotion.item;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.SlotAccess;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerEquipment;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.config.ConfigTracker;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.p3pp3rf1y.sophisticatedcore.api.IStashStorageItem.StashResult;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.inventory.ContainerContents;
import net.p3pp3rf1y.sophisticatedcore.inventory.ITrackedContentsItemResourceHandler;
import net.p3pp3rf1y.sophisticatedcore.linkedstorage.LinkedStorageEndpointData;
import net.p3pp3rf1y.sophisticatedcore.settings.memory.MemorySettingsCategory;
import net.p3pp3rf1y.sophisticatedcore.settings.memory.MemorySettingsCategoryData;
import net.p3pp3rf1y.sophisticatedstorage.Config;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;
import net.p3pp3rf1y.sophisticatedstorage.entity.MovingStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageLinkedStorageResolver;
import net.p3pp3rf1y.sophisticatedstorageinmotion.client.ClientMovingStorageContentsTooltip;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.MovingStorageData;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModItems;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static net.p3pp3rf1y.sophisticatedstorage.init.ModDataComponents.LOCKED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MovingStorageStashPreviewTest {
	private static final int CACHE_CAPACITY = 256;

	@Nullable
	private static ConfigTracker configs;

	@BeforeAll
	static void initializeStorageFixture() {
		if (!Config.SERVER_SPEC.isLoaded()) {
			configs = new ConfigTracker();
			configs.registerConfig(ModConfig.Type.SYNCED, Config.SERVER_SPEC, ModList.get().getModContainerById(SophisticatedStorage.MOD_ID).orElseThrow());
			configs.loadDefaultSyncedConfigs();
		}
		for (Item item : List.of(ModItems.STORAGE_MINECART.get(), ModItems.STORAGE_BOAT.get(), ModBlocks.SHULKER_BOX_ITEM.get(), Items.STONE, Items.DIRT)) {
			if (!item.builtInRegistryHolder().areComponentsBound()) {
				item.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
			}
		}
		if (!Fluids.WATER.builtInRegistryHolder().areComponentsBound()) {
			Fluids.WATER.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
		}
	}

	@AfterAll
	static void unloadFixtureConfig() {
		if (configs != null) {
			configs.unloadConfigs(ModConfig.Type.SYNCED);
		}
	}

	@ParameterizedTest
	@EnumSource(Carrier.class)
	void getItemStashableReusesOneDetachedSnapshotForRepeatedCandidates(Carrier type) {
		try (Fixture fixture = new Fixture()) {
			MovingStorageItem carrier = type.item();
			ContainerContents contents = spy(contentsWithStone(63));
			fixture.data.setContents(fixture.uuid, contents);
			ItemStack storage = packedStorage(carrier, fixture.uuid);
			ItemStack before = storage.copy();
			ItemStack candidate = stack(Items.STONE);

			List<StashResult> results = List.of(carrier.getItemStashable(RegistryAccess.EMPTY, storage, candidate),
					carrier.getItemStashable(RegistryAccess.EMPTY, storage, candidate));

			assertEquals(Collections.nCopies(2, StashResult.MATCH_AND_SPACE), results);
			verify(contents, times(1)).copy();
			assertEquals(63, contents.inventory().stacks().getFirst().getCount());
			assertEquals(before.getComponentsPatch(), storage.getComponentsPatch());
			assertEquals(before.getCount(), storage.getCount());
		}
	}

	@Test
	void getItemStashableReusesSnapshotsWhenCarriersAreInterleaved() {
		try (Fixture fixture = new Fixture()) {
			ContainerContents contents = spy(contentsWithStone(63));
			fixture.data.setContentsClient(fixture.uuid, contents);
			ItemStack minecart = packedStorage(ModItems.STORAGE_MINECART.get(), fixture.uuid);
			ItemStack boat = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			ItemStack candidate = stack(Items.STONE);
			List<StashResult> results = new ArrayList<>();

			for (int frame = 0; frame < 3; frame++) {
				results.add(ModItems.STORAGE_MINECART.get().getItemStashable(RegistryAccess.EMPTY, minecart, candidate));
				results.add(ModItems.STORAGE_BOAT.get().getItemStashable(RegistryAccess.EMPTY, boat, candidate));
			}

			assertEquals(Collections.nCopies(6, StashResult.MATCH_AND_SPACE), results);
			verify(contents, times(2)).copy();
			assertEquals(63, contents.inventory().stacks().getFirst().getCount());
		}
	}

	@ParameterizedTest
	@EnumSource(CandidateChange.class)
	void getItemStashableSeparatesCandidateKeys(CandidateChange change) {
		try (ProbeCacheFixture fixture = new ProbeCacheFixture(1)) {
			ItemStack storage = fixture.storages.getFirst();
			ItemStack one = stack(Items.STONE);
			ItemStack different = change.apply(one.copy());
			fixture.previews.when(() -> MovingStorageItem.getItemStashable(fixture.wrapper, different)).thenReturn(StashResult.MATCH_AND_SPACE);
			MovingStorageItemClient.getItemStashable(storage, one);

			StashResult result = MovingStorageItemClient.getItemStashable(storage, different);

			assertEquals(StashResult.MATCH_AND_SPACE, result);
			fixture.previews.verify(() -> MovingStorageItem.createPreview(storage), times(1));
			fixture.previews.verify(() -> MovingStorageItem.getItemStashable(fixture.wrapper, one), times(1));
			fixture.previews.verify(() -> MovingStorageItem.getItemStashable(fixture.wrapper, different), times(1));
		}
	}

	@Test
	void getItemStashableReusesACachedCandidateAfterTheLimitIsExceeded() {
		try (ProbeCacheFixture fixture = new ProbeCacheFixture(1)) {
			ItemStack storage = fixture.storages.getFirst();
			List<ItemStack> candidates = namedCandidates(CACHE_CAPACITY + 1);
			for (ItemStack candidate : candidates) {
				MovingStorageItemClient.getItemStashable(storage, candidate);
			}

			StashResult result = MovingStorageItemClient.getItemStashable(storage, candidates.getFirst());

			assertEquals(StashResult.SPACE, result);
			fixture.previews.verify(() -> MovingStorageItem.createPreview(storage), times(1));
			fixture.previews.verify(() -> MovingStorageItem.getItemStashable(fixture.wrapper, candidates.getFirst()), times(1));
		}
	}

	@ParameterizedTest
	@EnumSource(Carrier.class)
	void getItemStashableRejectsAnUnmatchedItemWhenAllSlotsAreOccupied(Carrier type) {
		try (Fixture fixture = new Fixture()) {
			ContainerContents contents = contentsWithStone(63);
			fixture.data.setContentsClient(fixture.uuid, contents);
			MovingStorageItem carrier = type.item();
			ItemStack storage = packedStorage(carrier, fixture.uuid);

			StashResult result = carrier.getItemStashable(RegistryAccess.EMPTY, storage, stack(Items.DIRT));

			assertEquals(StashResult.NO_SPACE, result);
			assertEquals(63, contents.inventory().stacks().getFirst().getCount());
		}
	}

	@Test
	void getItemStashableDoesNotCacheCandidatesBeyondTheLimit() {
		try (ProbeCacheFixture fixture = new ProbeCacheFixture(1)) {
			ItemStack storage = fixture.storages.getFirst();
			List<ItemStack> candidates = namedCandidates(CACHE_CAPACITY + 1);
			for (ItemStack candidate : candidates.subList(0, CACHE_CAPACITY)) {
				MovingStorageItemClient.getItemStashable(storage, candidate);
			}
			ItemStack overflow = candidates.getLast();

			List<StashResult> results = List.of(MovingStorageItemClient.getItemStashable(storage, overflow),
					MovingStorageItemClient.getItemStashable(storage, overflow));

			assertEquals(Collections.nCopies(2, StashResult.SPACE), results);
			fixture.previews.verify(() -> MovingStorageItem.createPreview(storage), times(1));
			fixture.previews.verify(() -> MovingStorageItem.getItemStashable(fixture.wrapper, overflow), times(2));
		}
	}

	@Test
	void getItemStashableReusesACachedCarrierAfterTheLimitIsExceeded() {
		try (ProbeCacheFixture fixture = new ProbeCacheFixture(CACHE_CAPACITY + 1)) {
			ItemStack candidate = stack(Items.STONE);
			for (ItemStack storage : fixture.storages) {
				MovingStorageItemClient.getItemStashable(storage, candidate);
			}
			ItemStack first = fixture.storages.getFirst();

			StashResult result = MovingStorageItemClient.getItemStashable(first, candidate);

			assertEquals(StashResult.SPACE, result);
			fixture.previews.verify(() -> MovingStorageItem.createPreview(first), times(1));
			fixture.previews.verify(() -> MovingStorageItem.getItemStashable(fixture.wrapper, candidate), times(CACHE_CAPACITY + 1));
		}
	}

	@Test
	void getItemStashableDoesNotCacheCarriersBeyondTheLimit() {
		try (ProbeCacheFixture fixture = new ProbeCacheFixture(CACHE_CAPACITY + 1)) {
			ItemStack candidate = stack(Items.STONE);
			for (ItemStack storage : fixture.storages.subList(0, CACHE_CAPACITY)) {
				MovingStorageItemClient.getItemStashable(storage, candidate);
			}
			ItemStack overflow = fixture.storages.getLast();

			List<StashResult> results = List.of(MovingStorageItemClient.getItemStashable(overflow, candidate),
					MovingStorageItemClient.getItemStashable(overflow, candidate));

			assertEquals(Collections.nCopies(2, StashResult.SPACE), results);
			fixture.previews.verify(() -> MovingStorageItem.createPreview(overflow), times(2));
			fixture.previews.verify(() -> MovingStorageItem.getItemStashable(fixture.wrapper, candidate), times(CACHE_CAPACITY + 2));
		}
	}

	@Test
	void getItemStashableKeepsSnapshotWhenAnotherStorageReceivesChangedContents() {
		try (Fixture fixture = new Fixture()) {
			ContainerContents contents = spy(contentsWithStone(63));
			fixture.data.setContentsClient(fixture.uuid, contents);
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			ItemStack candidate = stack(Items.STONE);
			UUID other = UUID.randomUUID();
			MovingStorageItemClient.getItemStashable(storage, candidate);
			try {
				fixture.data.setContentsClient(other, contentsWithStone(64));

				StashResult result = MovingStorageItemClient.getItemStashable(storage, candidate);

				assertEquals(StashResult.MATCH_AND_SPACE, result);
				verify(contents, times(1)).copy();
			} finally {
				fixture.data.removeStorageContents(other);
			}
		}
	}

	@ParameterizedTest(name = "{0} accepted")
	@ValueSource(ints = {0, 1})
	void overrideStackedOnOtherReturnsItemsNotAcceptedByCanonicalLinkedHost(int accepted) {
		try (LinkedHostFixture fixture = new LinkedHostFixture(Carrier.BOAT)) {
			Slot slot = new Slot(new SimpleContainer(1), 0, 0, 0, Slot.Section.CONTAINER);
			slot.set(stack(Items.STONE, 2));
			when(fixture.inventory.insert(any(ItemResource.class), eq(2), any())).thenReturn(2, accepted);
			long revision = fixture.context.data.getContentsRevision();

			boolean handled = fixture.carrier.overrideStackedOnOther(fixture.storage, slot, ClickAction.SECONDARY, fixture.player);

			assertTrue(handled);
			assertEquals(2 - accepted, slot.getItem().getCount());
			verify(fixture.inventory, times(2)).insert(any(ItemResource.class), eq(2), any());
			assertTrue(fixture.context.data.findContents(fixture.context.uuid).isEmpty());
			assertEquals(revision, fixture.context.data.getContentsRevision());
		}
	}

	@ParameterizedTest(name = "{0} accepted")
	@ValueSource(ints = {0, 1})
	void overrideStackedOnOtherReturnsLinkedHostRemainderToInventoryWhenSourceRejectsReinsertion(int accepted) {
		try (LinkedHostFixture fixture = new LinkedHostFixture(Carrier.BOAT)) {
			Inventory playerInventory = new Inventory(fixture.player, new PlayerEquipment(fixture.player));
			when(fixture.player.getInventory()).thenReturn(playerInventory);
			ItemStack source = stack(Items.STONE, 2);
			source.set(DataComponents.CUSTOM_NAME, Component.literal("Returned from linked stash"));
			playerInventory.setItem(0, source.copyWithCount(5));
			Slot slot = new Slot(new SimpleContainer(1), 0, 0, 0, Slot.Section.CONTAINER) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return false;
				}
			};
			slot.set(source.copy());
			when(fixture.inventory.insert(any(ItemResource.class), eq(2), any())).thenReturn(2, accepted);
			long revision = fixture.context.data.getContentsRevision();

			boolean handled = fixture.carrier.overrideStackedOnOther(fixture.storage, slot, ClickAction.SECONDARY, fixture.player);

			assertTrue(handled);
			assertTrue(slot.getItem().isEmpty());
			assertEquals(7 - accepted, playerInventory.getItem(0).getCount());
			assertEquals(source.getComponentsPatch(), playerInventory.getItem(0).getComponentsPatch());
			assertTrue(playerInventory.getNonEquipmentItems().stream().skip(1).allMatch(ItemStack::isEmpty));
			verify(fixture.inventory, times(2)).insert(any(ItemResource.class), eq(2), any());
			assertTrue(fixture.context.data.findContents(fixture.context.uuid).isEmpty());
			assertEquals(revision, fixture.context.data.getContentsRevision());
		}
	}

	@ParameterizedTest
	@EnumSource(HostState.class)
	void overrideStackedOnOtherDoesNotTakeItemsWhenCanonicalLinkedHostRejectsThem(HostState state) {
		try (LinkedHostFixture fixture = new LinkedHostFixture(Carrier.MINECART)) {
			Slot slot = new Slot(new SimpleContainer(1), 0, 0, 0, Slot.Section.CONTAINER);
			slot.set(stack(Items.STONE, 2));
			fixture.resolver.when(() -> StorageLinkedStorageResolver.resolveServerCanonicalHost(any(ItemStack.class)))
					.thenReturn(state == HostState.FULL ? Optional.of(fixture.host) : Optional.empty());

			boolean handled = fixture.carrier.overrideStackedOnOther(fixture.storage, slot, ClickAction.SECONDARY, fixture.player);

			assertFalse(handled);
			assertEquals(2, slot.getItem().getCount());
			assertTrue(fixture.context.data.findContents(fixture.context.uuid).isEmpty());
		}
	}

	@Test
	void overrideStackedOnOtherSkipsLinkedClientPredictionWithoutInvalidatingTooltip() {
		try (Fixture fixture = new Fixture(); MockedStatic<StorageLinkedStorageResolver> resolver = mockStatic(StorageLinkedStorageResolver.class)) {
			MovingStorageItem carrier = ModItems.STORAGE_BOAT.get();
			ItemStack storage = packedStorage(carrier, fixture.uuid);
			TestTooltip tooltip = new TestTooltip(storage);
			tooltip.wrapper();
			ItemStack linked = linkedStorage(carrier, fixture.uuid);
			Player player = mock(Player.class);
			when(player.level()).thenReturn(fixture.level);
			when(fixture.level.isClientSide()).thenReturn(true);
			Slot slot = new Slot(new SimpleContainer(1), 0, 0, 0, Slot.Section.CONTAINER);
			slot.set(stack(Items.STONE, 2));

			boolean handled = carrier.overrideStackedOnOther(linked, slot, ClickAction.SECONDARY, player);

			assertFalse(handled);
			assertEquals(2, slot.getItem().getCount());
			assertFalse(tooltip.stale());
			resolver.verifyNoInteractions();
		}
	}

	@Test
	void overrideOtherStackedOnMeCommitsItemsToClientContents() {
		try (ClientStashFixture fixture = new ClientStashFixture()) {
			MovingStorageItem.getMovingStorageWrapper(fixture.storage).getInventoryHandler();

			boolean handled = fixture.carrier.overrideOtherStackedOnMe(fixture.storage, fixture.candidate, fixture.slot, ClickAction.SECONDARY, fixture.player,
					fixture.carriedAccess);

			assertTrue(handled);
			assertEquals(64, fixture.context.data.findContents(fixture.context.uuid).orElseThrow().inventory().stacks().getFirst().getCount());
		}
	}

	@Test
	void getItemStashableRechecksCapacityAfterAClientCommit() {
		try (ClientStashFixture fixture = new ClientStashFixture()) {
			MovingStorageItem.getMovingStorageWrapper(fixture.storage).getInventoryHandler();
			fixture.carrier.getItemStashable(RegistryAccess.EMPTY, fixture.storage, fixture.candidate);
			fixture.carrier.overrideOtherStackedOnMe(fixture.storage, fixture.candidate, fixture.slot, ClickAction.SECONDARY, fixture.player,
					fixture.carriedAccess);

			StashResult result = fixture.carrier.getItemStashable(RegistryAccess.EMPTY, fixture.storage, fixture.candidate);

			assertEquals(StashResult.NO_SPACE, result);
		}
	}

	@Test
	void overrideOtherStackedOnMeInvalidatesTheTooltipWithoutResettingItsRequestTime() {
		try (ClientStashFixture fixture = new ClientStashFixture()) {
			MovingStorageItem.getMovingStorageWrapper(fixture.storage).getInventoryHandler();
			fixture.tooltip.wrapper();
			fixture.tooltip.requestTime(100L);

			boolean handled = fixture.carrier.overrideOtherStackedOnMe(fixture.storage, fixture.candidate, fixture.slot, ClickAction.SECONDARY, fixture.player,
					fixture.carriedAccess);

			assertTrue(handled);
			assertTrue(fixture.tooltip.stale());
			assertEquals(100L, fixture.tooltip.requestTime());
		}
	}

	@Test
	void getTooltipStorageWrapperShowsClientCommittedContents() {
		try (ClientStashFixture fixture = new ClientStashFixture()) {
			MovingStorageItem.getMovingStorageWrapper(fixture.storage).getInventoryHandler();
			IStorageWrapper original = fixture.tooltip.wrapper();
			fixture.carrier.overrideOtherStackedOnMe(fixture.storage, fixture.candidate, fixture.slot, ClickAction.SECONDARY, fixture.player,
					fixture.carriedAccess);

			IStorageWrapper refreshed = fixture.tooltip.wrapper();

			assertNotSame(original, refreshed);
			assertEquals(64, refreshed.getInventoryHandler().getStackInSlot(0).getCount());
			assertEquals(63, original.getInventoryHandler().getStackInSlot(0).getCount());
		}
	}

	@Test
	void overrideStackedOnOtherDoesNotPublishContentsWhenNothingCanBeTaken() {
		try (Fixture fixture = new Fixture()) {
			MovingStorageItem carrier = ModItems.STORAGE_BOAT.get();
			ItemStack storage = packedStorage(carrier, fixture.uuid);
			ItemStack inner = MovingStorageItem.getStorageItem(storage);
			inner.remove(ModCoreDataComponents.STORAGE_UUID);
			MovingStorageItem.setStorageItem(storage, inner);
			ItemStack before = storage.copy();
			Player player = mock(Player.class);
			when(player.level()).thenReturn(fixture.level);
			Slot slot = mock(Slot.class);
			when(slot.mayPickup(player)).thenReturn(true);
			when(slot.getItem()).thenReturn(stack(Items.STONE));
			when(slot.safeTake(1, 1, player)).thenReturn(ItemStack.EMPTY);
			long revision = fixture.data.getContentsRevision();

			carrier.overrideStackedOnOther(storage, slot, ClickAction.SECONDARY, player);

			assertEquals(before.getComponentsPatch(), storage.getComponentsPatch());
			assertNull(MovingStorageItem.getStorageItem(storage).get(ModCoreDataComponents.STORAGE_UUID));
			assertEquals(revision, fixture.data.getContentsRevision());
			assertTrue(fixture.data.findContents(fixture.uuid).isEmpty());
		}
	}

	@Test
	void stashDoesNotPublishContentsWhenNoItemsAreInserted() {
		try (Fixture fixture = new Fixture()) {
			MovingStorageItem carrier = ModItems.STORAGE_BOAT.get();
			ItemStack storage = packedStorage(carrier, fixture.uuid);
			ItemStack inner = MovingStorageItem.getStorageItem(storage);
			inner.remove(ModCoreDataComponents.STORAGE_UUID);
			MovingStorageItem.setStorageItem(storage, inner);
			ItemStack before = storage.copy();
			long revision = fixture.data.getContentsRevision();

			int inserted;
			try (Transaction tx = Transaction.openRoot()) {
				inserted = carrier.stash(storage, ItemResource.of(stack(ModBlocks.SHULKER_BOX_ITEM.get())), 1, tx);
				tx.commit();
			}

			assertEquals(0, inserted);
			assertEquals(before.getComponentsPatch(), storage.getComponentsPatch());
			assertNull(MovingStorageItem.getStorageItem(storage).get(ModCoreDataComponents.STORAGE_UUID));
			assertEquals(revision, fixture.data.getContentsRevision());
		}
	}

	@Test
	void stashDoesNotPublishContentsWhenPositiveInsertionIntoUnsyncedUuidIsRejected() {
		try (Fixture fixture = new Fixture()) {
			MovingStorageItem carrier = ModItems.STORAGE_BOAT.get();
			ItemStack storage = packedStorage(carrier, fixture.uuid);
			ItemStack before = storage.copy();
			long revision = fixture.data.getContentsRevision();

			int inserted;
			try (Transaction tx = Transaction.openRoot()) {
				inserted = carrier.stash(storage, ItemResource.of(stack(ModBlocks.SHULKER_BOX_ITEM.get())), 1, tx);
				tx.commit();
			}

			assertEquals(0, inserted);
			assertEquals(before.getComponentsPatch(), storage.getComponentsPatch());
			assertTrue(fixture.data.findContents(fixture.uuid).isEmpty());
			assertEquals(revision, fixture.data.getContentsRevision());
		}
	}

	@Test
	void setContentsClientLeavesTheRevisionUnchangedForIdenticalContents() {
		try (Fixture fixture = new Fixture()) {
			ContainerContents contents = contentsWithStone(63);
			fixture.data.setContentsClient(fixture.uuid, contents);
			long revision = fixture.data.getContentsRevision();
			ContainerContents reply = contents.copy();

			boolean changed = fixture.data.setContentsClient(fixture.uuid, reply);

			assertFalse(changed);
			assertEquals(revision, fixture.data.getContentsRevision());
		}
	}

	@Test
	void getTooltipStorageWrapperReusesTheSnapshotAfterAnIdenticalReply() {
		try (Fixture fixture = new Fixture()) {
			ContainerContents contents = contentsWithStone(63);
			fixture.data.setContentsClient(fixture.uuid, contents);
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			TestTooltip tooltip = new TestTooltip(storage);
			IStorageWrapper original = tooltip.wrapper();
			fixture.data.setContentsClient(fixture.uuid, contents.copy());

			IStorageWrapper refreshed = new TestTooltip(storage).wrapper();

			assertSame(original, refreshed);
			assertFalse(tooltip.stale());
		}
	}

	@Test
	void getTooltipStorageWrapperReusesTheSnapshotWhenAnotherStorageChanges() {
		try (Fixture fixture = new Fixture()) {
			fixture.data.setContentsClient(fixture.uuid, contentsWithStone(63));
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			TestTooltip tooltip = new TestTooltip(storage);
			IStorageWrapper snapshot = tooltip.wrapper();
			UUID other = UUID.randomUUID();
			try {
				fixture.data.setContentsClient(other, contentsWithStone(64));

				IStorageWrapper refreshed = new TestTooltip(storage).wrapper();

				assertSame(snapshot, refreshed);
				assertFalse(tooltip.stale());
			} finally {
				fixture.data.removeStorageContents(other);
			}
		}
	}

	@Test
	void setContentsClientSkipsIndexedStackComparisonForSharedSettingsOnlyContents() {
		try (Fixture fixture = new Fixture()) {
			NonNullList<ItemStack> inventorySource = NonNullList.withSize(1, stack(Items.STONE, 63));
			NonNullList<ItemStack> upgradeSource = NonNullList.withSize(1, ItemStack.EMPTY);
			NonNullList<ItemStack> inventory = spy(inventorySource);
			NonNullList<ItemStack> upgrades = spy(upgradeSource);
			when(inventory.stream()).thenAnswer(invocation -> inventorySource.stream());
			when(upgrades.stream()).thenAnswer(invocation -> upgradeSource.stream());
			ContainerContents contents = new ContainerContents(new ContainerContents.InventoryData(inventory), new ContainerContents.PartitionerData(),
					new ContainerContents.UpgradeData(upgrades), new ContainerContents.SettingsData(), new ContainerContents.TankData());
			fixture.data.setContentsClient(fixture.uuid, contents);
			ContainerContents.SettingsData settings = new ContainerContents.SettingsData();
			MemorySettingsCategoryData memory = new MemorySettingsCategoryData();
			memory.slotFilterItems().put(0, Items.STONE);
			settings.categories().put(MemorySettingsCategory.NAME, memory);
			long revision = fixture.data.getContentsRevision(fixture.uuid);
			ContainerContents update = new ContainerContents(contents.inventory(), contents.partitioner(), contents.upgrades(), settings, contents.tank());
			clearInvocations(inventory, upgrades);

			boolean changed = fixture.data.setContentsClient(fixture.uuid, update);

			assertTrue(changed);
			assertTrue(fixture.data.getContentsRevision(fixture.uuid) > revision);
			assertEquals(settings, fixture.data.findContents(fixture.uuid).orElseThrow().settings());
			assertEquals(63, fixture.data.findContents(fixture.uuid).orElseThrow().inventory().stacks().getFirst().getCount());
			verify(inventory, never()).size();
			verify(inventory, never()).get(anyInt());
			verify(upgrades, never()).size();
			verify(upgrades, never()).get(anyInt());
		}
	}

	@ParameterizedTest
	@EnumSource(ContentChange.class)
	void setContentsClientDetectsChangesInEachContentSection(ContentChange change) {
		try (Fixture fixture = new Fixture()) {
			fixture.data.setContents(fixture.uuid, contentsWithStone(63));
			ContainerContents changed = fixture.data.findContents(fixture.uuid).orElseThrow().copy();
			change.accept(changed);
			long revision = fixture.data.getContentsRevision(fixture.uuid);

			boolean accepted = fixture.data.setContentsClient(fixture.uuid, changed);

			assertTrue(accepted);
			assertTrue(fixture.data.getContentsRevision(fixture.uuid) > revision);
		}
	}

	@Test
	void clearClientContentsRemovesPreviousConnectionContentsAndSettingsFlags() {
		try (Fixture fixture = new Fixture()) {
			fixture.data.setContentsClient(fixture.uuid, contentsWithStone(64));
			long previousRevision = fixture.data.getContentsRevision();

			MovingStorageData.clearClientContents();

			assertTrue(fixture.data.getContentsRevision() > previousRevision);
			assertTrue(fixture.data.findContents(fixture.uuid).isEmpty());
			assertFalse(fixture.data.removeUpdatedStorageSettingsFlag(fixture.uuid));
		}
	}

	@Test
	void getItemStashableDoesNotReusePreviousConnectionCapacity() {
		try (Fixture fixture = new Fixture()) {
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			ItemStack candidate = stack(Items.STONE);
			fixture.data.setContentsClient(fixture.uuid, contentsWithStone(64));
			MovingStorageItemClient.getItemStashable(storage, candidate);
			MovingStorageData.clearClientContents();
			fixture.minecraft.level = mock(ClientLevel.class);
			when(fixture.minecraft.level.getGameTime()).thenReturn(1L);

			StashResult result = MovingStorageItemClient.getItemStashable(storage, candidate);

			assertEquals(StashResult.SPACE, result);
			assertTrue(fixture.data.findContents(fixture.uuid).isEmpty());
		}
	}

	@Test
	void getTooltipStorageWrapperDoesNotInsertUnknownContents() {
		try (Fixture fixture = new Fixture()) {
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			ItemStack before = storage.copy();
			TestTooltip tooltip = new TestTooltip(storage);
			long revision = fixture.data.getContentsRevision();

			tooltip.wrapper().getInventoryHandler();

			assertTrue(fixture.data.findContents(fixture.uuid).isEmpty());
			assertEquals(revision, fixture.data.getContentsRevision());
			assertEquals(before.getComponentsPatch(), storage.getComponentsPatch());
			assertFalse(tooltip.stale());
		}
	}

	@Test
	void setContentsClientMarksAnExistingTooltipSnapshotStale() {
		try (Fixture fixture = new Fixture()) {
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			fixture.data.setContentsClient(fixture.uuid, contentsWithStone(63));
			TestTooltip tooltip = new TestTooltip(storage);
			IStorageWrapper original = tooltip.wrapper();

			fixture.data.setContentsClient(fixture.uuid, contentsWithStone(64));

			assertTrue(tooltip.stale());
			assertEquals(63, original.getInventoryHandler().getStackInSlot(0).getCount());
		}
	}

	@Test
	void getTooltipStorageWrapperReacquiresChangedContentsAndClearsStaleness() {
		try (Fixture fixture = new Fixture()) {
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			fixture.data.setContentsClient(fixture.uuid, contentsWithStone(63));
			TestTooltip tooltip = new TestTooltip(storage);
			IStorageWrapper original = tooltip.wrapper();
			fixture.data.setContentsClient(fixture.uuid, contentsWithStone(64));

			IStorageWrapper refreshed = tooltip.wrapper();

			assertNotSame(original, refreshed);
			assertEquals(64, refreshed.getInventoryHandler().getStackInSlot(0).getCount());
			assertEquals(63, original.getInventoryHandler().getStackInSlot(0).getCount());
			assertFalse(tooltip.stale());
		}
	}

	@Test
	void createPreviewIsolatesDeliberateLocalChangesFromSavedContents() {
		try (Fixture fixture = new Fixture()) {
			ContainerContents source = contentsWithStone(63);
			fixture.data.setContentsClient(fixture.uuid, source);
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			IStorageWrapper preview = MovingStorageItem.createPreview(storage);

			preview.getInventoryHandler().setStackInSlot(0, ItemStack.EMPTY);

			assertTrue(preview.getInventoryHandler().getStackInSlot(0).isEmpty());
			assertEquals(63, source.inventory().stacks().getFirst().getCount());
		}
	}

	@ParameterizedTest
	@ValueSource(longs = {1, 2, 4})
	void getTooltipStorageWrapperReusesTheSnapshotAtTheCurrentOrLaterTick(long tick) {
		try (Fixture fixture = new Fixture()) {
			ContainerContents contents = spy(contentsWithStone(63));
			fixture.data.setContents(fixture.uuid, contents);
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			IStorageWrapper first = new TestTooltip(storage).wrapper();
			when(fixture.level.getGameTime()).thenReturn(tick);

			IStorageWrapper refreshed = new TestTooltip(storage).wrapper();

			assertSame(first, refreshed);
			verify(contents, times(1)).copy();
			assertEquals(63, contents.inventory().stacks().getFirst().getCount());
		}
	}

	@Test
	void getItemStashableDoesNotResetTooltipSyncTimerDuringSimulatedProbes() {
		try (Fixture fixture = new Fixture()) {
			ContainerContents contents = spy(contentsWithStone(63));
			fixture.data.setContents(fixture.uuid, contents);
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			TestTooltip tooltip = new TestTooltip(storage);
			long previousRequestTime = tooltip.requestTime();
			try {
				tooltip.requestTime(100L);
				long revision = fixture.data.getContentsRevision();
				ItemStack candidate = stack(Items.STONE);

				StashResult result = ModItems.STORAGE_BOAT.get().getItemStashable(RegistryAccess.EMPTY, storage, candidate);

				assertEquals(StashResult.MATCH_AND_SPACE, result);
				assertEquals(100L, tooltip.requestTime());
				assertEquals(revision, fixture.data.getContentsRevision());
				assertEquals(63, contents.inventory().stacks().getFirst().getCount());
				verify(contents, times(1)).copy();
			} finally {
				tooltip.requestTime(previousRequestTime);
			}
		}
	}

	@Test
	void getItemStashableInvalidatesAfterContentsUpdates() {
		try (Fixture fixture = new Fixture()) {
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			ItemStack candidate = stack(Items.STONE);
			fixture.data.setContentsClient(fixture.uuid, contentsWithStone(64));
			MovingStorageItemClient.getItemStashable(storage, candidate);
			fixture.data.setContentsClient(fixture.uuid, contentsWithStone(63));

			StashResult result = MovingStorageItemClient.getItemStashable(storage, candidate);

			assertEquals(StashResult.MATCH_AND_SPACE, result);
		}
	}

	@Test
	void getItemStashableInvalidatesAfterMemorySettingsUpdates() {
		try (Fixture fixture = new Fixture()) {
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			ItemStack candidate = stack(Items.STONE);
			ContainerContents contents = new ContainerContents();
			fixture.data.setContentsClient(fixture.uuid, contents);
			MovingStorageItemClient.getItemStashable(storage, candidate);
			ContainerContents updatedContents = contents.copy();
			MemorySettingsCategoryData memory = new MemorySettingsCategoryData();
			memory.slotFilterItems().put(0, Items.STONE);
			updatedContents.settings().categories().put(MemorySettingsCategory.NAME, memory);
			fixture.data.setContentsClient(fixture.uuid, updatedContents);

			StashResult result = MovingStorageItemClient.getItemStashable(storage, candidate);

			assertEquals(StashResult.MATCH_AND_SPACE, result);
		}
	}

	@ParameterizedTest
	@EnumSource(CarriedItemChange.class)
	void getItemStashableInvalidatesAfterCarriedItemChanges(CarriedItemChange change) {
		try (Fixture fixture = new Fixture()) {
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			ItemStack candidate = stack(Items.STONE);
			ContainerContents contents = spy(contentsWithStone(63));
			fixture.data.setContents(fixture.uuid, contents);
			MovingStorageItemClient.getItemStashable(storage, candidate);
			change.apply(storage);

			StashResult result = MovingStorageItemClient.getItemStashable(storage, candidate);

			assertEquals(StashResult.MATCH_AND_SPACE, result);
			verify(contents, times(2)).copy();
			assertEquals(63, contents.inventory().stacks().getFirst().getCount());
		}
	}

	@Test
	void getItemStashableInvalidatesOnTickChanges() {
		try (Fixture fixture = new Fixture()) {
			ContainerContents contents = spy(contentsWithStone(63));
			fixture.data.setContentsClient(fixture.uuid, contents);
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			ItemStack candidate = stack(Items.STONE);
			MovingStorageItemClient.getItemStashable(storage, candidate);
			when(fixture.level.getGameTime()).thenReturn(2L);

			StashResult result = MovingStorageItemClient.getItemStashable(storage, candidate);

			assertEquals(StashResult.MATCH_AND_SPACE, result);
			verify(contents, times(2)).copy();
		}
	}

	@Test
	void getItemStashableInvalidatesOnWorldChanges() {
		try (Fixture fixture = new Fixture()) {
			ContainerContents contents = spy(contentsWithStone(63));
			fixture.data.setContentsClient(fixture.uuid, contents);
			ItemStack storage = packedStorage(ModItems.STORAGE_BOAT.get(), fixture.uuid);
			ItemStack candidate = stack(Items.STONE);
			MovingStorageItemClient.getItemStashable(storage, candidate);
			fixture.minecraft.level = mock(ClientLevel.class);
			when(fixture.minecraft.level.getGameTime()).thenReturn(1L);

			StashResult result = MovingStorageItemClient.getItemStashable(storage, candidate);

			assertEquals(StashResult.MATCH_AND_SPACE, result);
			verify(contents, times(2)).copy();
		}
	}

	@ParameterizedTest
	@MethodSource("missingStorageIdentities")
	void getItemStashableDoesNotCreateContentsForUnknownUuidOrMissingUuid(StorageIdentity params) {
		try (Fixture fixture = new Fixture()) {
			MovingStorageItem carrier = params.carrier().item();
			ItemStack storage = packedStorage(carrier, fixture.uuid);
			if (params.missingUuid()) {
				ItemStack inner = MovingStorageItem.getStorageItem(storage);
				inner.remove(ModCoreDataComponents.STORAGE_UUID);
				MovingStorageItem.setStorageItem(storage, inner);
			}
			ItemStack before = storage.copy();
			long revision = fixture.data.getContentsRevision();

			StashResult result = carrier.getItemStashable(RegistryAccess.EMPTY, storage, stack(Items.STONE));

			assertEquals(StashResult.SPACE, result);
			assertTrue(fixture.data.findContents(fixture.uuid).isEmpty());
			assertEquals(revision, fixture.data.getContentsRevision());
			assertEquals(before.getComponentsPatch(), storage.getComponentsPatch());
		}
	}

	private static Stream<StorageIdentity> missingStorageIdentities() {
		return Stream.of(Carrier.values()).flatMap(carrier -> Stream.of(new StorageIdentity(carrier, false), new StorageIdentity(carrier, true)));
	}

	private record StorageIdentity(Carrier carrier, boolean missingUuid) {
		@Override
		public String toString() {
			return carrier + (missingUuid ? " / missing UUID" : " / unknown UUID");
		}
	}

	private enum Carrier {
		MINECART, BOAT;

		private MovingStorageItem item() {
			return this == MINECART ? ModItems.STORAGE_MINECART.get() : ModItems.STORAGE_BOAT.get();
		}
	}

	private enum HostState {
		MISSING, FULL
	}

	private enum CandidateChange {
		COUNT, COMPONENTS;

		private ItemStack apply(ItemStack stack) {
			if (this == COUNT) {
				stack.setCount(2);
			} else {
				stack.set(DataComponents.CUSTOM_NAME, Component.literal("Named stone"));
			}
			return stack;
		}
	}

	private enum CarriedItemChange {
		LOCK, INNER_COMPONENTS;

		private void apply(ItemStack storage) {
			if (this == LOCK) {
				storage.set(LOCKED, true);
			} else {
				ItemStack inner = MovingStorageItem.getStorageItem(storage);
				inner.set(DataComponents.CUSTOM_NAME, Component.literal("Changed storage"));
				MovingStorageItem.setStorageItem(storage, inner);
			}
		}
	}

	private enum ContentChange {
		INVENTORY_COUNT, INVENTORY_COMPONENTS, UPGRADES, PARTITIONER, TANK_FLUID, TANK_CONTAINER;

		private void accept(ContainerContents contents) {
			switch (this) {
				case INVENTORY_COUNT -> contents.inventory().stacks().getFirst().setCount(62);
				case INVENTORY_COMPONENTS -> contents.inventory().stacks().getFirst().set(DataComponents.CUSTOM_NAME, Component.literal("Changed"));
				case UPGRADES -> contents.upgrades().stacks().add(stack(Items.STONE));
				case PARTITIONER -> contents.partitioner().setPartBaseIndexesAndNames(new int[]{0, 1}, List.of("default", "default"));
				case TANK_FLUID -> contents.tank().setFluid(new FluidStack(Fluids.WATER, 1000));
				case TANK_CONTAINER -> contents.tank().setContainers(ItemContainerContents.fromItems(List.of(stack(Items.STONE))));
			}
		}
	}

	private static ItemStack packedStorage(MovingStorageItem carrier, UUID uuid) {
		ItemStack inner = stack(ModBlocks.SHULKER_BOX_ITEM.get());
		inner.set(ModCoreDataComponents.STORAGE_UUID, uuid);
		inner.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS, 1);
		inner.set(ModCoreDataComponents.NUMBER_OF_UPGRADE_SLOTS, 0);
		return MovingStorageItem.createWithStorage(new ItemStack(carrier), inner);
	}

	private static ItemStack linkedStorage(MovingStorageItem carrier, UUID uuid) {
		ItemStack storage = packedStorage(carrier, uuid);
		ItemStack inner = MovingStorageItem.getStorageItem(storage);
		inner.set(ModCoreDataComponents.LINKED_STORAGE_ENDPOINT, new LinkedStorageEndpointData(UUID.randomUUID(), UUID.randomUUID()));
		MovingStorageItem.setStorageItem(storage, inner);
		return storage;
	}

	private static List<ItemStack> namedCandidates(int count) {
		List<ItemStack> candidates = new ArrayList<>();
		for (int i = 0; i < count; i++) {
			ItemStack candidate = stack(Items.STONE);
			candidate.set(DataComponents.CUSTOM_NAME, Component.literal("Candidate " + i));
			candidates.add(candidate);
		}
		return candidates;
	}

	private static ContainerContents contentsWithStone(int count) {
		ContainerContents contents = new ContainerContents();
		int slots = StorageBlockItem.getDefaultNumberOfInventorySlots(stack(ModBlocks.SHULKER_BOX_ITEM.get()));
		contents.inventory().resize(slots);
		for (int slot = 0; slot < slots; slot++) {
			contents.inventory().stacks().set(slot, stack(Items.STONE, 64));
		}
		contents.inventory().stacks().set(0, stack(Items.STONE, count));
		return contents;
	}

	private static ItemStack stack(Item item) {
		return stack(item, 1);
	}

	private static ItemStack stack(Item item, int count) {
		ItemStack stack = new ItemStack(item, count);
		stack.set(DataComponents.MAX_STACK_SIZE, 64);
		return stack;
	}

	private static class ProbeCacheFixture implements AutoCloseable {
		private final Fixture context = new Fixture();
		private final MovingStorageWrapper wrapper = mock(MovingStorageWrapper.class);
		private final List<ItemStack> storages = new ArrayList<>();
		private final MockedStatic<MovingStorageItem> previews;

		private ProbeCacheFixture(int storageCount) {
			for (int i = 0; i < storageCount; i++) {
				storages.add(packedStorage(ModItems.STORAGE_BOAT.get(), context.uuid));
			}
			previews = mockStatic(MovingStorageItem.class);
			previews.when(() -> MovingStorageItem.createPreview(any(ItemStack.class))).thenReturn(wrapper);
			previews.when(() -> MovingStorageItem.getItemStashable(eq(wrapper), any(ItemStack.class))).thenReturn(StashResult.SPACE);
		}

		@Override
		public void close() {
			try {
				previews.close();
			} finally {
				context.close();
			}
		}
	}

	private static class ClientStashFixture implements AutoCloseable {
		private final Fixture context = new Fixture();
		private final MovingStorageItem carrier = ModItems.STORAGE_BOAT.get();
		private final ItemStack storage = packedStorage(carrier, context.uuid);
		private final ItemStack candidate = stack(Items.STONE);
		private final Player player = mock(Player.class);
		private final Slot slot = new Slot(new SimpleContainer(1), 0, 0, 0, Slot.Section.CONTAINER);
		private final SlotAccess carriedAccess = mock(SlotAccess.class);
		private final TestTooltip tooltip = new TestTooltip(storage);
		private final long previousRequestTime = tooltip.requestTime();

		private ClientStashFixture() {
			context.data.setContentsClient(context.uuid, contentsWithStone(63));
			when(player.level()).thenReturn(context.level);
			when(context.level.isClientSide()).thenReturn(true);
			slot.set(storage);
		}

		@Override
		public void close() {
			try {
				tooltip.requestTime(previousRequestTime);
			} finally {
				context.close();
			}
		}
	}

	private static class LinkedHostFixture implements AutoCloseable {
		private final Fixture context = new Fixture();
		private final MovingStorageItem carrier;
		private final ItemStack storage;
		private final Player player = mock(Player.class);
		private final IStorageWrapper host = mock(IStorageWrapper.class);
		private final ITrackedContentsItemResourceHandler inventory = mock(ITrackedContentsItemResourceHandler.class);
		private final MockedStatic<StorageLinkedStorageResolver> resolver = mockStatic(StorageLinkedStorageResolver.class);

		private LinkedHostFixture(Carrier type) {
			carrier = type.item();
			storage = linkedStorage(carrier, context.uuid);
			when(player.level()).thenReturn(context.level);
			when(host.getInventoryForUpgradeProcessing()).thenReturn(inventory);
			resolver.when(() -> StorageLinkedStorageResolver.resolveServerCanonicalHost(any(ItemStack.class))).thenReturn(Optional.of(host));
		}

		@Override
		public void close() {
			try {
				resolver.close();
			} finally {
				context.close();
			}
		}
	}

	private static class Fixture implements AutoCloseable {
		private final Minecraft minecraft = mock(Minecraft.class);
		private final ClientLevel level = mock(ClientLevel.class);
		private final MovingStorageData data = MovingStorageData.get();
		private final UUID uuid = UUID.randomUUID();
		private final MockedStatic<Minecraft> singleton = mockStatic(Minecraft.class);
		private final MockedStatic<FMLEnvironment> environment = mockStatic(FMLEnvironment.class);

		private Fixture() {
			minecraft.level = level;
			when(minecraft.isSameThread()).thenReturn(true);
			when(level.getGameTime()).thenReturn(1L);
			singleton.when(Minecraft::getInstance).thenReturn(minecraft);
			environment.when(FMLEnvironment::getDist).thenReturn(Dist.CLIENT);
		}

		@Override
		public void close() {
			try {
				data.removeStorageContents(uuid);
				minecraft.level = null;
				MovingStorageItemClient.invalidateStashPreviews();
				ClientMovingStorageContentsTooltip.clearPreview();
			} finally {
				try {
					environment.close();
				} finally {
					singleton.close();
				}
			}
		}
	}

	private static class TestTooltip extends ClientMovingStorageContentsTooltip {
		private TestTooltip(ItemStack storage) {
			super(new MovingStorageItem.MovingStorageContentsTooltip(storage));
		}

		private IStorageWrapper wrapper() {
			return getTooltipStorageWrapper();
		}

		private boolean stale() {
			return isTooltipStorageWrapperStale();
		}

		private void requestTime(long time) {
			setLastRequestTime(time);
		}

		private long requestTime() {
			return getLastRequestTime();
		}
	}
}
