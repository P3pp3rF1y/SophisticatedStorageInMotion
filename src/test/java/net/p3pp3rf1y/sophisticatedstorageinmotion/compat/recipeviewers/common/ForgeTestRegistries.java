package net.p3pp3rf1y.sophisticatedstorageinmotion.compat.recipeviewers.common;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.VanillaIngredientSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.GameData;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.RegistryObject;
import net.p3pp3rf1y.sophisticatedcore.SophisticatedCore;
import net.p3pp3rf1y.sophisticatedcore.init.ModRecipes;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;
import net.p3pp3rf1y.sophisticatedstorage.init.ModBlocks;
import net.p3pp3rf1y.sophisticatedstorageinmotion.SophisticatedStorageInMotion;
import net.p3pp3rf1y.sophisticatedstorageinmotion.crafting.MovingStorageIngredient;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModItems;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Map;

public final class ForgeTestRegistries {
	private static boolean installed;

	private ForgeTestRegistries() {
	}

	public static void installMovingStorage() {
		if (installed) {
			return;
		}
		installed = true;
		GameData.unfreezeData();

		registerDeferred(ModBlocks.class, "BLOCKS", ForgeRegistries.BLOCKS);
		registerDeferred(ModBlocks.class, "ITEMS", ForgeRegistries.ITEMS);
		registerDeferred(net.p3pp3rf1y.sophisticatedstorage.init.ModItems.class, "ITEMS", ForgeRegistries.ITEMS);
		registerDeferred(ModItems.class, "ITEMS", ForgeRegistries.ITEMS);
		registerDeferred(ModRecipes.class, "RECIPE_SERIALIZERS", ForgeRegistries.RECIPE_SERIALIZERS);
		registerDeferred(ModBlocks.class, "RECIPE_SERIALIZERS", ForgeRegistries.RECIPE_SERIALIZERS);
		registerDeferred(ModItems.class, "RECIPE_SERIALIZERS", ForgeRegistries.RECIPE_SERIALIZERS);
		registerAlwaysTrueCondition(SophisticatedCore.getRL("item_enabled"));
		registerAlwaysTrueCondition(SophisticatedStorage.getRL("drop_packed_disabled"));
		registerRecipeIngredient(new ResourceLocation("minecraft", "item"), VanillaIngredientSerializer.INSTANCE);
		registerRecipeIngredient(SophisticatedStorageInMotion.getRL("moving_storage"), MovingStorageIngredient.Serializer.INSTANCE);
	}

	@SuppressWarnings("unchecked")
	private static <T> void registerDeferred(Class<?> owner, String fieldName, IForgeRegistry<T> registry) {
		try {
			unfreeze(registry);
			Field field = owner.getDeclaredField(fieldName);
			field.setAccessible(true);
			DeferredRegister<T> deferredRegister = (DeferredRegister<T>) field.get(null);
			Field entriesField = DeferredRegister.class.getDeclaredField("entries");
			entriesField.setAccessible(true);
			Map<RegistryObject<T>, java.util.function.Supplier<? extends T>> entries = (Map<RegistryObject<T>, java.util.function.Supplier<? extends T>>) entriesField
					.get(deferredRegister);

			for (Map.Entry<RegistryObject<T>, java.util.function.Supplier<? extends T>> entry : entries.entrySet()) {
				RegistryObject<T> registryObject = entry.getKey();
				T value;
				if (!registry.containsKey(registryObject.getId())) {
					value = entry.getValue().get();
					registry.register(registryObject.getId(), value);
				} else {
					value = registry.getValue(registryObject.getId());
				}
				registerVanillaRegistry(registry, registryObject.getId(), value);
				setField(registryObject, "value", value);
				setField(registryObject, "holder", registry.getHolder(registryObject.getId()).orElse(null));
			}
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Unable to initialize test registry " + owner.getName() + "." + fieldName, e);
		}
	}

	private static void unfreeze(IForgeRegistry<?> registry) throws ReflectiveOperationException {
		Method method = registry.getClass().getDeclaredMethod("unfreeze");
		method.setAccessible(true);
		method.invoke(registry);
	}

	private static <T> void registerVanillaRegistry(IForgeRegistry<T> forgeRegistry, ResourceLocation id, T value) {
		if (forgeRegistry == ForgeRegistries.ITEMS && !BuiltInRegistries.ITEM.containsKey(id)) {
			Registry.register(BuiltInRegistries.ITEM, id, (Item) value);
		} else if (forgeRegistry == ForgeRegistries.BLOCKS && !BuiltInRegistries.BLOCK.containsKey(id)) {
			Registry.register(BuiltInRegistries.BLOCK, id, (Block) value);
		} else if (forgeRegistry == ForgeRegistries.RECIPE_SERIALIZERS && !BuiltInRegistries.RECIPE_SERIALIZER.containsKey(id)) {
			Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, id, (RecipeSerializer<?>) value);
		}
	}

	private static void registerRecipeCondition(net.minecraftforge.common.crafting.conditions.IConditionSerializer<?> serializer) {
		try {
			CraftingHelper.register(serializer);
		} catch (IllegalStateException e) {
			if (!e.getMessage().startsWith("Duplicate recipe condition serializer:")) {
				throw e;
			}
		}
	}

	private static void registerAlwaysTrueCondition(ResourceLocation id) {
		registerRecipeCondition(new net.minecraftforge.common.crafting.conditions.IConditionSerializer<>() {
			@Override
			public void write(com.google.gson.JsonObject json, net.minecraftforge.common.crafting.conditions.ICondition value) {
			}

			@Override
			public net.minecraftforge.common.crafting.conditions.ICondition read(com.google.gson.JsonObject json) {
				return new net.minecraftforge.common.crafting.conditions.ICondition() {
					@Override
					public ResourceLocation getID() {
						return id;
					}

					@Override
					public boolean test(IContext context) {
						return true;
					}
				};
			}

			@Override
			public ResourceLocation getID() {
				return id;
			}
		});
	}

	private static void registerRecipeIngredient(ResourceLocation id, net.minecraftforge.common.crafting.IIngredientSerializer<?> serializer) {
		try {
			CraftingHelper.register(id, serializer);
		} catch (IllegalStateException e) {
			if (!e.getMessage().startsWith("Duplicate recipe ingredient serializer:")) {
				throw e;
			}
		}
	}

	private static void setField(Object target, String name, Object value) {
		try {
			Field field = target.getClass().getDeclaredField(name);
			field.setAccessible(true);
			field.set(target, value);
		} catch (ReflectiveOperationException e) {
			throw new IllegalStateException("Unable to set " + name + " on " + target, e);
		}
	}
}
