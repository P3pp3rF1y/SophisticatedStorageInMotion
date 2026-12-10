package net.p3pp3rf1y.sophisticatedstorageinmotion.compat.recipeviewers.common;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.*;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.ClientRecipeHelper;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.subtypes.PropertyBasedSubtypeInterpreter;
import net.p3pp3rf1y.sophisticatedcore.util.ColorHelper;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageBlockItem;
import net.p3pp3rf1y.sophisticatedstorageinmotion.crafting.MovingStorageFromStorageRecipe;

import java.util.*;
import java.util.function.Function;

@SuppressWarnings("PMD.UnnecessaryImport")
public class AssembleRecipesMaker {
	private AssembleRecipesMaker() {
	}

	public static <T extends PropertyBasedSubtypeInterpreter> List<MovingStorageTierUpgradeDisplayRecipe> getGroupedShapelessCraftingRecipes(
			Function<ItemStack, Optional<T>> getSubtypeInterpreter) {
		return ClientRecipeHelper.transformAllRecipesOfTypeIntoMultiple(RecipeType.CRAFTING, MovingStorageFromStorageRecipe.class,
				recipe -> createDisplayRecipe(recipe, getSubtypeInterpreter).stream().toList());
	}

	private static <T extends MovingStorageFromStorageRecipe, U extends PropertyBasedSubtypeInterpreter> Optional<MovingStorageTierUpgradeDisplayRecipe> createDisplayRecipe(
			T recipe, Function<ItemStack, Optional<U>> getSubtypeInterpreter) {
		int storageIngredientIndex = -1;

		NonNullList<Ingredient> ingredients = recipe.getIngredients();
		CraftingContainer craftingInventory = createCraftingInventory();

		NonNullList<Ingredient> ingredientsTemplate = NonNullList.createWithCapacity(ingredients.size());
		List<ItemStack> storageItems = new ArrayList<>();
		int i = 0;
		for (Ingredient ingredient : ingredients) {
			ItemStack[] ingredientItems = ingredient.getItems();
			if (storageIngredientIndex < 0 && Arrays.stream(ingredientItems).anyMatch(MovingStorageFromStorageRecipe::isAssemblyStorage)) {
				storageItems = expandStorageItems(ingredientItems);
				storageIngredientIndex = i;
				ingredientsTemplate.add(i, Ingredient.EMPTY);
			} else {
				ingredientsTemplate.add(i, ingredient);
				if (ingredientItems.length > 0) {
					craftingInventory.setItem(i, ingredientItems[0]);
				}
			}
			i++;
		}

		Map<String, MovingStorageTierUpgradeVariantPair> variantPairs = new LinkedHashMap<>();
		for (ItemStack storageItem : storageItems) {
			craftingInventory.setItem(storageIngredientIndex, storageItem.copy());

			ItemStack result = ClientRecipeHelper.assemble(recipe, craftingInventory);
			if (result.isEmpty()) {
				continue;
			}
			MovingStorageTierUpgradeVariantPair pair = new MovingStorageTierUpgradeVariantPair(storageItem.copy(), result.copy());
			variantPairs.putIfAbsent(getPairKey(pair, getSubtypeInterpreter), pair);
		}
		if (variantPairs.isEmpty()) {
			return Optional.empty();
		}

		ResourceLocation id = recipe.getId().withPath(path -> "assemble_moving_storage_grouped/" + path);
		CraftingRecipe displayRecipe = new ShapelessRecipe(recipe.getId(), "", CraftingBookCategory.MISC, ClientRecipeHelper.getResultItem(recipe),
				ingredientsTemplate);
		return Optional.of(new MovingStorageTierUpgradeDisplayRecipe(id, displayRecipe, true, 0, 0, ingredientsTemplate, storageIngredientIndex,
				List.copyOf(variantPairs.values())));
	}

	private static CraftingContainer createCraftingInventory() {
		return new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
			@Override
			public ItemStack quickMoveStack(Player player, int index) {
				return ItemStack.EMPTY;
			}

			public boolean stillValid(Player playerIn) {
				return false;
			}
		}, 3, 3);
	}

	private static <U extends PropertyBasedSubtypeInterpreter> String getPairKey(MovingStorageTierUpgradeVariantPair pair,
			Function<ItemStack, Optional<U>> getSubtypeInterpreter) {
		return getSubtypeInterpreter.apply(pair.result()).map(interpreter -> interpreter.getRegistrySanitizedItemString(pair.result()))
				.orElse(pair.result().toString());
	}

	private static List<ItemStack> expandStorageItems(ItemStack[] items) {
		List<ItemStack> storageItems = new ArrayList<>();
		Set<Item> alreadyExpanded = new HashSet<>();

		for (ItemStack item : items) {
			if (!MovingStorageFromStorageRecipe.isAssemblyStorage(item) || !alreadyExpanded.add(item.getItem())) {
				continue;
			}

			if (item.getItem() instanceof StorageBlockItem storageBlockItem) {
				storageBlockItem.addCreativeTabItems(storageItems::add);
				addTintVariants(storageItems, storageBlockItem);
			} else {
				storageItems.add(item.copy());
			}
		}

		storageItems.removeIf(item -> !MovingStorageFromStorageRecipe.isAssemblyStorage(item));
		return storageItems;
	}

	private static void addTintVariants(List<ItemStack> storageItems, StorageBlockItem storageBlockItem) {
		for (DyeColor color : DyeColor.values()) {
			ItemStack storageStack = new ItemStack(storageBlockItem);
			int colorValue = ColorHelper.getColor(color.getTextureDiffuseColors());
			storageBlockItem.setMainColor(storageStack, colorValue);
			storageBlockItem.setAccentColor(storageStack, colorValue);
			storageItems.add(storageStack);
		}
		ItemStack storageStack = new ItemStack(storageBlockItem);
		storageBlockItem.setMainColor(storageStack, ColorHelper.getColor(DyeColor.YELLOW.getTextureDiffuseColors()));
		storageBlockItem.setAccentColor(storageStack, ColorHelper.getColor(DyeColor.LIME.getTextureDiffuseColors()));
		storageItems.add(storageStack);
	}

}
