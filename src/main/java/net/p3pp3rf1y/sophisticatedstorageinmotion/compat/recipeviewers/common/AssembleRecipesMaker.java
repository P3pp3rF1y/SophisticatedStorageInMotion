package net.p3pp3rf1y.sophisticatedstorageinmotion.compat.recipeviewers.common;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.util.CommonColors;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.*;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.ClientRecipeHelper;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.RecipeViewerRecipeHelper;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.subtypes.PropertyBasedSubtypeInterpreter;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageBlockItem;
import net.p3pp3rf1y.sophisticatedstorageinmotion.crafting.MovingStorageFromStorageRecipe;

import java.util.*;
import java.util.function.Function;

public class AssembleRecipesMaker {
	private AssembleRecipesMaker() {
	}

	public static <T extends PropertyBasedSubtypeInterpreter> List<MovingStorageTierUpgradeDisplayRecipe> getGroupedShapelessCraftingRecipes(
			Function<ItemStack, Optional<T>> getSubtypeInterpreter) {
		return ClientRecipeHelper.transformAllRecipeHoldersOfTypeIntoMultiple(RecipeType.CRAFTING, MovingStorageFromStorageRecipe.class,
				recipeHolder -> createDisplayRecipe(recipeHolder, getSubtypeInterpreter).stream().toList());
	}

	private static <T extends MovingStorageFromStorageRecipe, U extends PropertyBasedSubtypeInterpreter> Optional<MovingStorageTierUpgradeDisplayRecipe> createDisplayRecipe(
			RecipeHolder<T> recipeHolder, Function<ItemStack, Optional<U>> getSubtypeInterpreter) {
		T recipe = recipeHolder.value();
		int storageIngredientIndex = -1;

		Collection<Optional<Ingredient>> ingredients = RecipeViewerRecipeHelper.getIngredients(recipe);
		CraftingContainer craftingInventory = createCraftingInventory();

		NonNullList<Ingredient> ingredientsTemplate = NonNullList.createWithCapacity(ingredients.size());
		List<ItemStack> storageItems = new ArrayList<>();
		int i = 0;
		for (Optional<Ingredient> ingredient : ingredients) {
			List<ItemStack> ingredientItems = getIngredientItems(ingredient);
			if (storageIngredientIndex < 0 && ingredientItems.stream().anyMatch(MovingStorageFromStorageRecipe::isAssemblyStorage)) {
				storageItems = expandStorageItems(ingredientItems);
				storageIngredientIndex = i;
				ingredientsTemplate.add(i, ClientRecipeHelper.emptyDisplayIngredient());
			} else {
				ingredientsTemplate.add(i, ingredient.orElseGet(ClientRecipeHelper::emptyDisplayIngredient));
				craftingInventory.setItem(i, ingredientItems.isEmpty() ? ItemStack.EMPTY : ingredientItems.getFirst());
			}
			i++;
		}

		Map<String, MovingStorageTierUpgradeVariantPair> variantPairs = new LinkedHashMap<>();
		for (ItemStack storageItem : storageItems) {
			craftingInventory.setItem(storageIngredientIndex, storageItem.copy());

			ItemStack result = ClientRecipeHelper.assemble(recipe, craftingInventory.asCraftInput());
			if (result.isEmpty()) {
				continue;
			}
			MovingStorageTierUpgradeVariantPair pair = new MovingStorageTierUpgradeVariantPair(storageItem.copy(), result.copy());
			variantPairs.putIfAbsent(getPairKey(pair, getSubtypeInterpreter), pair);
		}
		if (variantPairs.isEmpty()) {
			return Optional.empty();
		}

		Identifier id = recipeHolder.id().identifier().withPath(path -> "assemble_moving_storage_grouped/" + path);
		RecipeHolder<CraftingRecipe> displayRecipeHolder = new RecipeHolder<>(recipeHolder.id(),
				new ShapelessRecipe(new Recipe.CommonInfo(true), new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""),
						ItemStackTemplate.fromNonEmptyStack(ClientRecipeHelper.getResultItem(recipe)), ingredientsTemplate));
		return Optional.of(new MovingStorageTierUpgradeDisplayRecipe(id, displayRecipeHolder, true, 0, 0, ingredientsTemplate, storageIngredientIndex,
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

	private static List<ItemStack> expandStorageItems(List<ItemStack> items) {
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

	private static List<ItemStack> getIngredientItems(Optional<Ingredient> ingredient) {
		return ingredient.map(value -> value.items().map(ItemStack::new).toList()).orElse(List.of());
	}

	private static void addTintVariants(List<ItemStack> storageItems, StorageBlockItem storageBlockItem) {
		for (DyeColor color : DyeColor.values()) {
			ItemStack storageStack = new ItemStack(storageBlockItem);
			storageBlockItem.setMainColor(storageStack, CommonColors.TEXTURE_TINT_COLORS.pick(color));
			storageBlockItem.setAccentColor(storageStack, CommonColors.TEXTURE_TINT_COLORS.pick(color));
			storageItems.add(storageStack);
		}
		ItemStack storageStack = new ItemStack(storageBlockItem);
		storageBlockItem.setMainColor(storageStack, CommonColors.TEXTURE_TINT_COLORS.pick(DyeColor.YELLOW));
		storageBlockItem.setAccentColor(storageStack, CommonColors.TEXTURE_TINT_COLORS.pick(DyeColor.LIME));
		storageItems.add(storageStack);
	}

}
