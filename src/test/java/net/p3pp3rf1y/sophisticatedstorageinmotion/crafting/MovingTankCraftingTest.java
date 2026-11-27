package net.p3pp3rf1y.sophisticatedstorageinmotion.crafting;

import net.minecraft.SharedConstants;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.fluids.FluidStack;
import net.p3pp3rf1y.sophisticatedstorage.block.StorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.block.TankItemContents;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorageinmotion.compat.recipeviewers.common.ForgeTestRegistries;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.EntityStorageHolder;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModItems;
import net.p3pp3rf1y.sophisticatedstorageinmotion.item.MovingStorageItem;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MovingTankCraftingTest {
	@BeforeAll
	static void bootstrap() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		ForgeTestRegistries.installMovingStorage();
	}

	@Test
	void assemblePreservesTankContentsAndIdentityInABoat() {
		ItemStack tank = tank(1);
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingContainer input = input(tank, Items.OAK_BOAT);

		ItemStack result = recipe.assemble(input, null);

		assertTrue(result.is(ModItems.STORAGE_BOAT.get()));
		assertTrue(ItemStack.isSameItemSameTags(tank, MovingStorageItem.getStorageItem(result)));
	}

	@Test
	void assemblePreservesTankContentsAndIdentityInAMinecart() {
		ItemStack tank = tank(1);
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingContainer input = input(tank, Items.MINECART);

		ItemStack result = recipe.assemble(input, null);

		assertTrue(result.is(ModItems.STORAGE_MINECART.get()));
		assertTrue(ItemStack.isSameItemSameTags(tank, MovingStorageItem.getStorageItem(result)));
	}

	@Test
	void matchesAcceptsASingleHeightTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingContainer input = input(tank(1), Items.OAK_BOAT);

		boolean matches = recipe.matches(input, null);

		assertTrue(matches);
	}

	@Test
	void matchesAcceptsASingleHeightTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingContainer input = input(tank(1), Items.MINECART);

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
		CraftingContainer input = input(tank(2), Items.OAK_BOAT);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAThreeHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingContainer input = input(tank(3), Items.OAK_BOAT);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAFourHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingContainer input = input(tank(4), Items.OAK_BOAT);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAFiveHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingContainer input = input(tank(5), Items.OAK_BOAT);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsATwoHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingContainer input = input(tank(2), Items.MINECART);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAThreeHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingContainer input = input(tank(3), Items.MINECART);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAFourHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingContainer input = input(tank(4), Items.MINECART);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void matchesRejectsAFiveHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingContainer input = input(tank(5), Items.MINECART);

		boolean matches = recipe.matches(input, null);

		assertFalse(matches);
	}

	@Test
	void assembleRejectsATwoHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingContainer input = input(tank(2), Items.OAK_BOAT);

		ItemStack result = recipe.assemble(input, null);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAThreeHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingContainer input = input(tank(3), Items.OAK_BOAT);

		ItemStack result = recipe.assemble(input, null);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAFourHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingContainer input = input(tank(4), Items.OAK_BOAT);

		ItemStack result = recipe.assemble(input, null);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAFiveHighTankBoatRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_BOAT.get(), Items.OAK_BOAT);
		CraftingContainer input = input(tank(5), Items.OAK_BOAT);

		ItemStack result = recipe.assemble(input, null);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsATwoHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingContainer input = input(tank(2), Items.MINECART);

		ItemStack result = recipe.assemble(input, null);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAThreeHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingContainer input = input(tank(3), Items.MINECART);

		ItemStack result = recipe.assemble(input, null);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAFourHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingContainer input = input(tank(4), Items.MINECART);

		ItemStack result = recipe.assemble(input, null);

		assertTrue(result.isEmpty());
	}

	@Test
	void assembleRejectsAFiveHighTankMinecartRecipe() {
		MovingStorageFromStorageRecipe recipe = recipe(ModItems.STORAGE_MINECART.get(), Items.MINECART);
		CraftingContainer input = input(tank(5), Items.MINECART);

		ItemStack result = recipe.assemble(input, null);

		assertTrue(result.isEmpty());
	}

	private static ItemStack tank(int height) {
		ItemStack tank = new ItemStack(ModBlocks.GOLD_TANK_ITEM.get());
		TankItemContents.height(tank, height);
		tank.getOrCreateTag().putUUID(StorageWrapper.UUID_TAG, UUID.randomUUID());
		CompoundTag data = TankItemContents.read(tank);
		data.getCompound(StorageWrapper.CONTENTS_TAG).getCompound("tankFluid").put("fluid", new FluidStack(Fluids.WATER, 12_000).writeToNBT(new CompoundTag()));
		TankItemContents.write(tank, data);
		return tank;
	}

	private static CraftingContainer input(ItemStack tank, Item vehicle) {
		return new TransientCraftingContainer(null, 2, 1, NonNullList.of(ItemStack.EMPTY, tank, new ItemStack(vehicle)));
	}

	private static MovingStorageFromStorageRecipe recipe(Item movingItem, Item vehicle) {
		return new MovingStorageFromStorageRecipe(new ShapelessRecipe(new ResourceLocation("test", "moving_tank"), "", CraftingBookCategory.MISC,
				new ItemStack(movingItem), NonNullList.of(Ingredient.EMPTY, Ingredient.of(ModBlocks.GOLD_TANK_ITEM.get()), Ingredient.of(vehicle))));
	}
}
