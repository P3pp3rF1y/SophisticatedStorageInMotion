package net.p3pp3rf1y.sophisticatedstorageinmotion.entity;

import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.p3pp3rf1y.sophisticatedcore.util.ValueIOHelper;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;
import net.p3pp3rf1y.sophisticatedstorageinmotion.compat.recipeviewers.common.subtypes.StorageBoatSubtypeInterpreter;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModItems;
import net.p3pp3rf1y.sophisticatedstorageinmotion.item.MovingStorageItem;
import net.p3pp3rf1y.sophisticatedstorageinmotion.item.StorageBoatItem;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class StorageBoatWoodIdentityTest {
	private static final String HULL_WOOD = "example:SignlessHull";
	private static final String STORAGE_WOOD = "example:SignlessStorage";

	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		ModBlocks.CHEST_ITEM.get().builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
		ModItems.STORAGE_BOAT.get().builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
	}

	@Test
	void readAdditionalSaveDataPreservesAnUnknownHullName() {
		RegistryAccess registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
		Level level = mock(Level.class);
		StorageBoat boat = new StorageBoat(level);
		ItemStack nested = WoodStorageBlockItem.setWoodTypeName(new ItemStack(ModBlocks.CHEST_ITEM.get()), STORAGE_WOOD);
		boat.setStorageItem(nested);
		CompoundTag legacy = ValueIOHelper.collectOutputToTag(registries, boat::addAdditionalSaveData);
		legacy.putString("woodType", HULL_WOOD);

		StorageBoat reloaded = new StorageBoat(level);
		reloaded.readAdditionalSaveData(ValueIOHelper.inputFromCompoundTag(registries, legacy));
		assertEquals(HULL_WOOD, reloaded.getWoodTypeName());
		assertEquals(WoodType.OAK, reloaded.getWoodType());
		assertFalse(reloaded.isRaft());
		assertEquals(Optional.of(HULL_WOOD), ValueIOHelper.collectOutputToTag(registries, reloaded::addAdditionalSaveData).getString("woodType"));
	}

	@Test
	void getPickResultKeepsHullAndNestedStorageNames() {
		StorageBoat boat = boatWithUnknownWood();

		ItemStack pick = boat.getPickResult();

		assertEquals(HULL_WOOD, StorageBoatItem.getWoodTypeName(pick));
		assertEquals(Optional.of(STORAGE_WOOD), MovingStorageItem.getStorageItemWoodTypeName(pick));
	}

	@Test
	void getDropStackKeepsHullAndNestedStorageNames() {
		StorageBoat boat = boatWithUnknownWood();

		ItemStack drop = boat.getDropStack(boat.getStorageItem());

		assertEquals(HULL_WOOD, StorageBoatItem.getWoodTypeName(drop));
		assertEquals(Optional.of(STORAGE_WOOD), MovingStorageItem.getStorageItemWoodTypeName(drop));
	}

	@Test
	void getComparableDataDistinguishesDifferentHullNames() {
		ItemStack pick = boatWithUnknownWood().getPickResult();
		StorageBoatSubtypeInterpreter subtypes = new StorageBoatSubtypeInterpreter();

		assertNotEquals(subtypes.getComparableData(pick),
				subtypes.getComparableData(StorageBoatItem.setWoodTypeName(pick.copy(), "example:OtherSignlessHull")));
	}

	@Test
	void setWoodTypeUsesARaftForBamboo() {
		StorageBoat boat = boatWithUnknownWood();

		boat.setWoodType(WoodType.BAMBOO);

		assertTrue(boat.isRaft());
	}

	private static StorageBoat boatWithUnknownWood() {
		StorageBoat boat = new StorageBoat(mock(Level.class));
		boat.setStorageItem(WoodStorageBlockItem.setWoodTypeName(new ItemStack(ModBlocks.CHEST_ITEM.get()), STORAGE_WOOD));
		boat.setWoodTypeName(HULL_WOOD);
		return boat;
	}
}
