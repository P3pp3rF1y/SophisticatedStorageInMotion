package net.p3pp3rf1y.sophisticatedstorageinmotion.crafting;

import com.electronwill.nightconfig.core.CommentedConfig;
import net.minecraft.SharedConstants;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.server.Bootstrap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.fml.config.IConfigSpec;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.SimpleFluidContent;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedstorage.Config;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorage.init.ModDataComponents;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.EntityStorageHolder;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.StorageMinecart;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModItems;
import net.p3pp3rf1y.sophisticatedstorageinmotion.item.MovingStorageItem;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Constructor;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

class MovingTankCraftingTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Fluids.WATER.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
		for (Item item : List.of(ModBlocks.GOLD_TANK_ITEM.get(), ModItems.STORAGE_BOAT.get(), ModItems.STORAGE_MINECART.get(), Items.OAK_BOAT,
				Items.MINECART)) {
			item.builtInRegistryHolder().bindComponents(DataComponentMap.EMPTY);
		}
	}

	@Test
	void onDestroyStripsOnlyTheUnpackedTankInTheDroppedItem() throws ReflectiveOperationException {
		loadCommonConfigWithoutPackingDrops();
		try {
			ItemStack live = tank(1);
			ItemStack original = live.copy();
			StorageMinecart minecart = minecartWithDropsEnabled(live);
			ServerLevel level = (ServerLevel) minecart.level();
			EntityStorageHolder<StorageMinecart> holder = new EntityStorageHolder<>(minecart);
			ArgumentCaptor<ItemStack> dropContents = ArgumentCaptor.forClass(ItemStack.class);
			ArgumentCaptor<ItemStack> spawned = ArgumentCaptor.forClass(ItemStack.class);

			holder.onDestroy();

			verify(minecart).getDropStack(dropContents.capture());
			verify(minecart).spawnAtLocation(eq(level), spawned.capture());
			ItemStack dropped = MovingStorageItem.getStorageItem(spawned.getValue());

			assertNotSame(live, dropContents.getValue());
			assertTrue(spawned.getValue().is(ModItems.STORAGE_MINECART.get()));
			assertTrue(dropped.is(ModBlocks.GOLD_TANK_ITEM.get()));
			assertTrue(ItemStack.isSameItemSameComponents(dropContents.getValue(), dropped));
			assertEquals(live.get(ModCoreDataComponents.FLUID_CONTENTS), dropped.get(ModCoreDataComponents.FLUID_CONTENTS));
			assertFalse(dropped.has(ModDataComponents.LOCKED));
			assertFalse(dropped.has(ModDataComponents.TANK_FLUID_MEMORY));
			assertTrue(ItemStack.isSameItemSameComponents(original, live));
		} finally {
			Config.COMMON_SPEC.acceptConfig(null);
		}
	}

	private static void loadCommonConfigWithoutPackingDrops() throws ReflectiveOperationException {
		CommentedConfig commonConfig = CommentedConfig.inMemory();
		Config.COMMON_SPEC.correct(commonConfig);
		Constructor<?> constructor = Class.forName("net.neoforged.fml.config.LoadedConfig").getDeclaredConstructor(CommentedConfig.class, Path.class,
				ModConfig.class);
		constructor.setAccessible(true);
		Config.COMMON_SPEC.acceptConfig((IConfigSpec.ILoadedConfig) constructor.newInstance(commonConfig, null, null));
		Config.COMMON.dropPacked.set(false);
	}

	private static StorageMinecart minecartWithDropsEnabled(ItemStack live) {
		StorageMinecart minecart = mock(StorageMinecart.class);
		ServerLevel level = mock(ServerLevel.class);
		GameRules rules = mock(GameRules.class);
		when(minecart.level()).thenReturn(level);
		when(level.getGameRules()).thenReturn(rules);
		when(rules.get(GameRules.ENTITY_DROPS)).thenReturn(true);
		when(minecart.getStorageItem()).thenReturn(live);
		when(minecart.getDropStack(any(ItemStack.class))).thenCallRealMethod();
		return minecart;
	}

	@Test
	void assemblePreservesTankContentsAndIdentityInABoat() {
		ItemStack tank = tank(1);
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingInput input = input(tank, Items.OAK_BOAT);

		ItemStack result = recipe.assemble(input);

		assertTrue(result.is(ModItems.STORAGE_BOAT.get()));
		assertTrue(ItemStack.isSameItemSameComponents(tank, MovingStorageItem.getStorageItem(result)));
	}

	@Test
	void assemblePreservesTankContentsAndIdentityInAMinecart() {
		ItemStack tank = tank(1);
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingInput input = input(tank, Items.MINECART);

		ItemStack result = recipe.assemble(input);

		assertTrue(result.is(ModItems.STORAGE_MINECART.get()));
		assertTrue(ItemStack.isSameItemSameComponents(tank, MovingStorageItem.getStorageItem(result)));
	}

	@Test
	void matchesAcceptsASingleHeightTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingInput input = input(tank(1), Items.OAK_BOAT);

		boolean matches = recipe.matches(input, null);

		assertTrue(matches);
	}

	@Test
	void matchesAcceptsASingleHeightTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingInput input = input(tank(1), Items.MINECART);

		boolean matches = recipe.matches(input, null);

		assertTrue(matches);
	}

	@Test
	void canInstallAcceptsASingleHeightTank() {
		ItemStack tank = tank(1);

		boolean installable = EntityStorageHolder.canInstall(tank);

		assertTrue(installable);
	}

	@Test
	void canInstallRejectsATwoHighTank() {
		ItemStack tank = tank(2);

		boolean installable = EntityStorageHolder.canInstall(tank);

		assertFalse(installable);
	}

	@Test
	void canInstallRejectsAThreeHighTank() {
		ItemStack tank = tank(3);

		boolean installable = EntityStorageHolder.canInstall(tank);

		assertFalse(installable);
	}

	@Test
	void canInstallRejectsAFourHighTank() {
		ItemStack tank = tank(4);

		boolean installable = EntityStorageHolder.canInstall(tank);

		assertFalse(installable);
	}

	@Test
	void canInstallRejectsAFiveHighTank() {
		ItemStack tank = tank(5);

		boolean installable = EntityStorageHolder.canInstall(tank);

		assertFalse(installable);
	}

	@Test
	void matchesRejectsATwoHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingInput input = input(tank(2), Items.OAK_BOAT);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAThreeHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingInput input = input(tank(3), Items.OAK_BOAT);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAFourHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingInput input = input(tank(4), Items.OAK_BOAT);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAFiveHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingInput input = input(tank(5), Items.OAK_BOAT);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsATwoHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingInput input = input(tank(2), Items.MINECART);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAThreeHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingInput input = input(tank(3), Items.MINECART);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAFourHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingInput input = input(tank(4), Items.MINECART);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAFiveHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingInput input = input(tank(5), Items.MINECART);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void assembleRejectsATwoHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingInput input = input(tank(2), Items.OAK_BOAT);

		ItemStack result = recipe.assemble(input);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAThreeHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingInput input = input(tank(3), Items.OAK_BOAT);

		ItemStack result = recipe.assemble(input);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAFourHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingInput input = input(tank(4), Items.OAK_BOAT);

		ItemStack result = recipe.assemble(input);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAFiveHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingInput input = input(tank(5), Items.OAK_BOAT);

		ItemStack result = recipe.assemble(input);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsATwoHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingInput input = input(tank(2), Items.MINECART);

		ItemStack result = recipe.assemble(input);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAThreeHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingInput input = input(tank(3), Items.MINECART);

		ItemStack result = recipe.assemble(input);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAFourHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingInput input = input(tank(4), Items.MINECART);

		ItemStack result = recipe.assemble(input);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAFiveHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingInput input = input(tank(5), Items.MINECART);

		ItemStack result = recipe.assemble(input);

		assertTrue(result.isEmpty());
	}

	private static ItemStack tank(int height) {
		ItemStack tank = new ItemStack(ModBlocks.GOLD_TANK_ITEM.get());
		tank.set(ModDataComponents.TANK_HEIGHT, height);
		tank.set(ModCoreDataComponents.STORAGE_UUID, UUID.randomUUID());
		tank.set(ModCoreDataComponents.FLUID_CONTENTS, SimpleFluidContent.copyOf(new FluidStack(Fluids.WATER, 12_000)));
		tank.set(ModDataComponents.LOCKED, true);
		tank.set(ModDataComponents.TANK_FLUID_MEMORY, SimpleFluidContent.copyOf(new FluidStack(Fluids.WATER, 1)));
		return tank;
	}

	private static CraftingInput input(ItemStack tank, Item vehicle) {
		return CraftingInput.of(2, 1, List.of(tank, new ItemStack(vehicle)));
	}

	private static MovingStorageFromStorageRecipe recipe(MovingStorageItem movingItem, Item vehicle) {
		return new MovingStorageFromStorageRecipe(new ShapelessRecipe(new Recipe.CommonInfo(true),
				new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""), ItemStackTemplate.fromNonEmptyStack(new ItemStack(movingItem)),
				List.of(Ingredient.of(ModBlocks.GOLD_TANK_ITEM.get()), Ingredient.of(vehicle))));
	}
}
