package net.p3pp3rf1y.sophisticatedstorageinmotion.compat.recipeviewers.common;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.CraftingDisplaySpec;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.CraftingDisplayVariant;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.SourceResultFocusBehavior;
import net.p3pp3rf1y.sophisticatedcore.compat.recipeviewers.common.subtypes.PropertyBasedSubtypeInterpreter;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedstorage.entity.MovingStorageWrapper;
import net.p3pp3rf1y.sophisticatedstorage.init.ModDataComponents;
import net.p3pp3rf1y.sophisticatedstorage.item.StorageBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;
import net.p3pp3rf1y.sophisticatedstorageinmotion.crafting.MovingStorageFromStorageRecipe;
import net.p3pp3rf1y.sophisticatedstorageinmotion.item.MovingStorageItem;
import net.p3pp3rf1y.sophisticatedstorageinmotion.item.StorageBoatItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

public record MovingStorageTierUpgradeDisplayRecipe(Identifier id, RecipeHolder<CraftingRecipe> recipeHolder, boolean shapeless, int width, int height,
		NonNullList<Ingredient> ingredients, int movingStorageIngredientIndex, List<MovingStorageTierUpgradeVariantPair> variantPairs) {
	public Optional<MovingStorageTierUpgradeVariantPair> findBySource(ItemStack stack) {
		return variantPairs.stream().filter(pair -> ItemStack.isSameItemSameComponents(pair.source(), stack)).findFirst();
	}

	public Optional<MovingStorageTierUpgradeVariantPair> findBySourceItem(ItemStack stack) {
		return variantPairs.stream().filter(pair -> ItemStack.isSameItem(pair.source(), stack)).findFirst();
	}

	public Optional<MovingStorageTierUpgradeVariantPair> findByResult(ItemStack stack) {
		return variantPairs.stream().filter(pair -> ItemStack.isSameItemSameComponents(pair.result(), stack)).findFirst();
	}

	public Optional<MovingStorageTierUpgradeVariantPair> findByResultItem(ItemStack stack) {
		return variantPairs.stream().filter(pair -> ItemStack.isSameItem(pair.result(), stack)).findFirst();
	}

	public Optional<MovingStorageTierUpgradeVariantPair> findAssemblyRecipeForResult(ItemStack stack) {
		Optional<MovingStorageTierUpgradeVariantPair> exactPair = findByResult(stack);
		if (exactPair.isPresent()) {
			return exactPair;
		}
		if (!(stack.getItem() instanceof MovingStorageItem)) {
			return Optional.empty();
		}

		ItemStack storage = MovingStorageItem.getStorageItem(stack);
		if (!MovingStorageFromStorageRecipe.isAssemblyStorage(storage)) {
			return Optional.empty();
		}
		return findByResultItem(stack).filter(pair -> ItemStack.isSameItem(pair.source(), storage))
				.map(pair -> new MovingStorageTierUpgradeVariantPair(storage.copy(), stack.copy()));
	}

	public Optional<MovingStorageTierUpgradeVariantPair> findAssemblyUsageForSource(ItemStack stack) {
		if (!MovingStorageFromStorageRecipe.isAssemblyStorage(stack)) {
			return Optional.empty();
		}
		Optional<MovingStorageTierUpgradeVariantPair> exactPair = findBySource(stack);
		if (exactPair.isPresent()) {
			return exactPair;
		}

		return findBySourceItem(stack).map(pair -> withAssemblySource(pair, stack));
	}

	public Optional<MovingStorageTierUpgradeVariantPair> findTierUpgradeRecipeForResult(ItemStack stack,
			Function<ItemStack, Optional<PropertyBasedSubtypeInterpreter>> getSubtypeInterpreter) {
		Optional<MovingStorageTierUpgradeVariantPair> exactPair = variantPairs.stream()
				.filter(pair -> matchesFocusedResult(pair.result(), stack, getSubtypeInterpreter)).findFirst();
		if (exactPair.isPresent()) {
			return exactPair;
		}
		if (getSubtypeInterpreter.apply(stack).isPresent()) {
			return Optional.empty();
		}
		if (!(stack.getItem() instanceof MovingStorageItem)) {
			return Optional.empty();
		}

		ItemStack resultStorage = MovingStorageItem.getStorageItem(stack);
		return variantPairs.stream().filter(
				pair -> ItemStack.isSameItem(pair.result(), stack) && ItemStack.isSameItem(MovingStorageItem.getStorageItem(pair.result()), resultStorage))
				.findFirst().map(pair -> new MovingStorageTierUpgradeVariantPair(createFocusedTierSource(pair, stack, resultStorage), stack.copy()));
	}

	public Optional<MovingStorageTierUpgradeVariantPair> findTierUpgradeUsageForSource(ItemStack stack) {
		Optional<MovingStorageTierUpgradeVariantPair> exactPair = findBySource(stack);
		if (exactPair.isPresent()) {
			return exactPair;
		}
		if (!(stack.getItem() instanceof MovingStorageItem)) {
			return Optional.empty();
		}

		ItemStack sourceStorage = MovingStorageItem.getStorageItem(stack);
		return variantPairs.stream().filter(
				pair -> ItemStack.isSameItem(pair.source(), stack) && ItemStack.isSameItem(MovingStorageItem.getStorageItem(pair.source()), sourceStorage))
				.findFirst().map(pair -> new MovingStorageTierUpgradeVariantPair(stack.copy(), createFocusedTierResult(pair, stack, sourceStorage)));
	}

	private static MovingStorageTierUpgradeVariantPair withAssemblySource(MovingStorageTierUpgradeVariantPair pair, ItemStack sourceStack) {
		ItemStack result = pair.result().copy();
		MovingStorageItem.setStorageItem(result, sourceStack.copy());
		return new MovingStorageTierUpgradeVariantPair(sourceStack.copy(), result);
	}

	private static ItemStack createFocusedTierSource(MovingStorageTierUpgradeVariantPair pair, ItemStack result, ItemStack resultStorage) {
		ItemStack sourceStorage = MovingStorageItem.getStorageItem(pair.source());
		copyStorageComponentsForTier(sourceStorage, resultStorage);

		ItemStack source = pair.source().copy();
		source.applyComponents(result.getComponents());
		MovingStorageItem.setStorageItem(source, sourceStorage);
		return source;
	}

	private static ItemStack createFocusedTierResult(MovingStorageTierUpgradeVariantPair pair, ItemStack source, ItemStack sourceStorage) {
		ItemStack resultStorage = MovingStorageItem.getStorageItem(pair.result());
		copyStorageComponentsForTier(resultStorage, sourceStorage);

		ItemStack result = pair.result().copy();
		result.applyComponents(source.getComponents());
		MovingStorageItem.setStorageItem(result, resultStorage);
		return result;
	}

	private static void copyStorageComponentsForTier(ItemStack targetStorage, ItemStack focusedStorage) {
		targetStorage.applyComponents(focusedStorage.getComponents());
		if (isTintedStorage(focusedStorage) && !focusedStorage.has(ModDataComponents.WOOD_TYPE)) {
			targetStorage.remove(ModDataComponents.WOOD_TYPE);
		}
		if (focusedStorage.has(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS)) {
			targetStorage.set(ModCoreDataComponents.NUMBER_OF_INVENTORY_SLOTS, MovingStorageWrapper.getDefaultNumberOfInventorySlots(targetStorage));
		}
		if (focusedStorage.has(ModCoreDataComponents.NUMBER_OF_UPGRADE_SLOTS)) {
			targetStorage.set(ModCoreDataComponents.NUMBER_OF_UPGRADE_SLOTS, MovingStorageWrapper.getDefaultNumberOfUpgradeSlots(targetStorage));
		}
	}

	private static boolean matchesFocusedSource(ItemStack recipeSource, ItemStack queriedStack,
			Function<ItemStack, Optional<PropertyBasedSubtypeInterpreter>> getSubtypeInterpreter) {
		if (!movingStorageItemAndBoatTypeMatch(recipeSource, queriedStack)) {
			return false;
		}

		Optional<PropertyBasedSubtypeInterpreter> subtypeInterpreter = getSubtypeInterpreter.apply(queriedStack);
		if (subtypeInterpreter.isPresent()) {
			return movingStorageSubtypesMatch(recipeSource, queriedStack);
		}

		return ItemStack.isSameItemSameComponents(recipeSource, queriedStack);
	}

	private static boolean matchesFocusedResult(ItemStack recipeResult, ItemStack queriedStack,
			Function<ItemStack, Optional<PropertyBasedSubtypeInterpreter>> getSubtypeInterpreter) {
		if (!movingStorageItemAndBoatTypeMatch(recipeResult, queriedStack)) {
			return false;
		}

		Optional<PropertyBasedSubtypeInterpreter> subtypeInterpreter = getSubtypeInterpreter.apply(queriedStack);
		if (subtypeInterpreter.isPresent()) {
			return movingStorageSubtypesMatch(recipeResult, queriedStack);
		}

		return ItemStack.isSameItemSameComponents(recipeResult, queriedStack);
	}

	private static boolean movingStorageSubtypesMatch(ItemStack recipeStack, ItemStack queriedStack) {
		ItemStack recipeStorage = MovingStorageItem.getStorageItem(recipeStack);
		ItemStack queriedStorage = MovingStorageItem.getStorageItem(queriedStack);
		if (isTintedStorage(queriedStorage)) {
			if (isTintedStorage(recipeStorage)) {
				return ItemStack.isSameItem(recipeStorage, queriedStorage)
						&& Objects.equals(StorageBlockItem.getMainColorFromComponentHolder(recipeStorage),
								StorageBlockItem.getMainColorFromComponentHolder(queriedStorage))
						&& Objects.equals(StorageBlockItem.getAccentColorFromComponentHolder(recipeStorage),
								StorageBlockItem.getAccentColorFromComponentHolder(queriedStorage))
						&& matchingTintedWoodIdentity(recipeStorage, queriedStorage)
						&& MovingStorageItem.isStorageItemFlatTopBarrel(recipeStack) == MovingStorageItem.isStorageItemFlatTopBarrel(queriedStack)
						&& (!(recipeStack.getItem() instanceof StorageBoatItem)
								|| StorageBoatItem.getWoodTypeName(recipeStack).equals(StorageBoatItem.getWoodTypeName(queriedStack)));
			}
			return ItemStack.isSameItem(recipeStorage, queriedStorage) && WoodStorageBlockItem.getWoodTypeName(recipeStorage).isEmpty()
					&& MovingStorageItem.isStorageItemFlatTopBarrel(recipeStack) == MovingStorageItem.isStorageItemFlatTopBarrel(queriedStack)
					&& (!(recipeStack.getItem() instanceof StorageBoatItem)
							|| StorageBoatItem.getWoodTypeName(recipeStack).equals(StorageBoatItem.getWoodTypeName(queriedStack)));
		}
		return ItemStack.isSameItem(recipeStorage, queriedStorage)
				&& MovingStorageItem.getStorageItemWoodTypeName(recipeStack).equals(MovingStorageItem.getStorageItemWoodTypeName(queriedStack))
				&& MovingStorageItem.isStorageItemFlatTopBarrel(recipeStack) == MovingStorageItem.isStorageItemFlatTopBarrel(queriedStack)
				&& (!(recipeStack.getItem() instanceof StorageBoatItem)
						|| StorageBoatItem.getWoodTypeName(recipeStack).equals(StorageBoatItem.getWoodTypeName(queriedStack)));
	}

	private static boolean matchingTintedWoodIdentity(ItemStack recipeStorage, ItemStack queriedStorage) {
		Optional<String> recipeWood = WoodStorageBlockItem.getWoodTypeName(recipeStorage);
		Optional<String> queriedWood = WoodStorageBlockItem.getWoodTypeName(queriedStorage);
		return recipeWood.equals(queriedWood) || ((recipeWood.isEmpty() || WoodStorageBlockItem.getWoodType(recipeStorage).isPresent())
				&& (queriedWood.isEmpty() || WoodStorageBlockItem.getWoodType(queriedStorage).isPresent()));
	}

	private static boolean isTintedStorage(ItemStack storageStack) {
		return StorageBlockItem.getMainColorFromComponentHolder(storageStack).isPresent()
				|| StorageBlockItem.getAccentColorFromComponentHolder(storageStack).isPresent();
	}

	public CraftingDisplaySpec toAssemblySpec() {
		return new CraftingDisplaySpec(id, shapeless, width, height, ingredients, variantPairs.stream().map(this::toVariant).toList(), getGlobalVariants(),
				Set.of(recipeHolder.id().identifier()),
				new SourceResultFocusBehavior(movingStorageIngredientIndex, this::focusAssemblySource, this::focusAssemblyResult));
	}

	public CraftingDisplaySpec toTierUpgradeSpec(Function<ItemStack, Optional<PropertyBasedSubtypeInterpreter>> getSubtypeInterpreter) {
		return new CraftingDisplaySpec(id, shapeless, width, height, ingredients, variantPairs.stream().map(this::toVariant).toList(), getGlobalVariants(),
				Set.of(recipeHolder.id().identifier()),
				new SourceResultFocusBehavior(movingStorageIngredientIndex,
						(variant, focusedInput) -> focusTierSource(variant, focusedInput, getSubtypeInterpreter),
						(variant, focusedOutput) -> focusTierResult(variant, focusedOutput, getSubtypeInterpreter)));
	}

	private List<CraftingDisplayVariant> getGlobalVariants() {
		return variantPairs.stream().filter(pair -> isUntintedStorage(pair.source()) && isUntintedStorage(pair.result())).map(this::toVariant).toList();
	}

	private static boolean isUntintedStorage(ItemStack stack) {
		ItemStack storageStack = stack.getItem() instanceof MovingStorageItem ? MovingStorageItem.getStorageItem(stack) : stack;
		return StorageBlockItem.getMainColorFromComponentHolder(storageStack).isEmpty()
				&& StorageBlockItem.getAccentColorFromComponentHolder(storageStack).isEmpty();
	}

	private CraftingDisplayVariant toVariant(MovingStorageTierUpgradeVariantPair pair) {
		List<ItemStack> inputs = new ArrayList<>(ingredients.size());
		for (int i = 0; i < ingredients.size(); i++) {
			inputs.add(i == movingStorageIngredientIndex ? pair.source() : ItemStack.EMPTY);
		}
		return new CraftingDisplayVariant(inputs, List.of(pair.result()));
	}

	private Optional<CraftingDisplayVariant> focusAssemblySource(CraftingDisplayVariant variant, ItemStack focusedInput) {
		if (!MovingStorageFromStorageRecipe.isAssemblyStorage(focusedInput)) {
			return Optional.empty();
		}

		MovingStorageTierUpgradeVariantPair pair = toPair(variant);
		if (ItemStack.isSameItemSameComponents(pair.source(), focusedInput)) {
			return Optional.of(toVariant(pair));
		}
		if (!ItemStack.isSameItem(pair.source(), focusedInput) || findBySource(focusedInput).isPresent()) {
			return Optional.empty();
		}

		return findBySourceItem(focusedInput).filter(templatePair -> ItemStack.isSameItemSameComponents(pair.source(), templatePair.source()))
				.map(templatePair -> toVariant(withAssemblySource(templatePair, focusedInput)));
	}

	private Optional<CraftingDisplayVariant> focusAssemblyResult(CraftingDisplayVariant variant, ItemStack focusedOutput) {
		MovingStorageTierUpgradeVariantPair pair = toPair(variant);
		if (ItemStack.isSameItemSameComponents(pair.result(), focusedOutput)) {
			return Optional.of(toVariant(pair));
		}
		if (!(focusedOutput.getItem() instanceof MovingStorageItem) || !movingStorageItemAndBoatTypeMatch(pair.result(), focusedOutput)) {
			return Optional.empty();
		}

		ItemStack focusedStorage = MovingStorageItem.getStorageItem(focusedOutput);
		if (!MovingStorageFromStorageRecipe.isAssemblyStorage(focusedStorage)) {
			return Optional.empty();
		}
		Optional<MovingStorageTierUpgradeVariantPair> templatePair = variantPairs.stream()
				.filter(candidate -> movingStorageItemAndBoatTypeMatch(candidate.result(), focusedOutput))
				.filter(candidate -> ItemStack.isSameItem(candidate.source(), focusedStorage)).findFirst();
		if (templatePair.isEmpty() || !ItemStack.isSameItemSameComponents(pair.source(), templatePair.get().source())
				|| !ItemStack.isSameItemSameComponents(pair.result(), templatePair.get().result())) {
			return Optional.empty();
		}
		return Optional.of(toVariant(new MovingStorageTierUpgradeVariantPair(focusedStorage.copy(), focusedOutput.copy())));
	}

	private static boolean movingStorageItemAndBoatTypeMatch(ItemStack recipeStack, ItemStack focusedStack) {
		return ItemStack.isSameItem(recipeStack, focusedStack) && (!(recipeStack.getItem() instanceof StorageBoatItem)
				|| StorageBoatItem.getWoodTypeName(recipeStack).equals(StorageBoatItem.getWoodTypeName(focusedStack)));
	}

	private Optional<CraftingDisplayVariant> focusTierSource(CraftingDisplayVariant variant, ItemStack focusedInput,
			Function<ItemStack, Optional<PropertyBasedSubtypeInterpreter>> getSubtypeInterpreter) {
		MovingStorageTierUpgradeVariantPair pair = toPair(variant);
		Optional<MovingStorageTierUpgradeVariantPair> exactPair = variantPairs.stream()
				.filter(candidate -> ItemStack.isSameItemSameComponents(candidate.source(), focusedInput)).findFirst();
		if (exactPair.isPresent()) {
			return exactPair.filter(candidate -> ItemStack.isSameItemSameComponents(pair.source(), candidate.source())).map(this::toVariant);
		}
		if (!matchesFocusedSource(pair.source(), focusedInput, getSubtypeInterpreter)) {
			return Optional.empty();
		}
		if (ItemStack.isSameItemSameComponents(pair.source(), focusedInput)) {
			return Optional.of(toVariant(pair));
		}
		return Optional.of(toVariant(new MovingStorageTierUpgradeVariantPair(focusedInput.copy(),
				createFocusedTierResult(pair, focusedInput, MovingStorageItem.getStorageItem(focusedInput)))));
	}

	private Optional<CraftingDisplayVariant> focusTierResult(CraftingDisplayVariant variant, ItemStack focusedOutput,
			Function<ItemStack, Optional<PropertyBasedSubtypeInterpreter>> getSubtypeInterpreter) {
		MovingStorageTierUpgradeVariantPair pair = toPair(variant);
		Optional<MovingStorageTierUpgradeVariantPair> exactPair = variantPairs.stream()
				.filter(candidate -> ItemStack.isSameItemSameComponents(candidate.result(), focusedOutput)).findFirst();
		if (exactPair.isPresent()) {
			return exactPair.filter(candidate -> ItemStack.isSameItemSameComponents(pair.result(), candidate.result())).map(this::toVariant);
		}
		if (!matchesFocusedResult(pair.result(), focusedOutput, getSubtypeInterpreter)) {
			return Optional.empty();
		}
		if (ItemStack.isSameItemSameComponents(pair.result(), focusedOutput)) {
			return Optional.of(toVariant(pair));
		}
		return Optional.of(toVariant(new MovingStorageTierUpgradeVariantPair(
				createFocusedTierSource(pair, focusedOutput, MovingStorageItem.getStorageItem(focusedOutput)), focusedOutput.copy())));
	}

	private static ItemStack getSource(CraftingDisplayVariant variant) {
		return variant.inputs().stream().filter(stack -> !stack.isEmpty()).findFirst().orElse(ItemStack.EMPTY);
	}

	private static MovingStorageTierUpgradeVariantPair toPair(CraftingDisplayVariant variant) {
		return new MovingStorageTierUpgradeVariantPair(getSource(variant), variant.firstOutput());
	}
}
