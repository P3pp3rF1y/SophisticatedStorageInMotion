package net.p3pp3rf1y.sophisticatedstorageinmotion.item;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.p3pp3rf1y.sophisticatedcore.util.SimpleItemContent;
import net.p3pp3rf1y.sophisticatedstorage.SophisticatedStorage;
import net.p3pp3rf1y.sophisticatedstorage.item.WoodStorageBlockItem;
import net.p3pp3rf1y.sophisticatedstorage.util.GenericWoodStorageHelper;
import net.p3pp3rf1y.sophisticatedstorageinmotion.SophisticatedStorageInMotion;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.EntityStorageHolder;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.StorageBoat;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModDataComponents;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModEntities;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;

public class StorageBoatItem extends MovingStorageItem {
	private static final Predicate<Entity> ENTITY_PREDICATE = EntitySelector.NO_SPECTATORS.and(Entity::isPickable);
	private static final String RAFT_DESCRIPTION_ID = "item." + SophisticatedStorageInMotion.MOD_ID + ".storage_raft";
	public static final Map<WoodType, Supplier<Item>> SUPPORTED_WOOD_TYPES = Map.of(WoodType.ACACIA, () -> Items.ACACIA_BOAT, WoodType.BAMBOO,
			() -> Items.BAMBOO_RAFT, WoodType.BIRCH, () -> Items.BIRCH_BOAT, WoodType.CHERRY, () -> Items.CHERRY_BOAT, WoodType.DARK_OAK,
			() -> Items.DARK_OAK_BOAT, WoodType.JUNGLE, () -> Items.JUNGLE_BOAT, WoodType.MANGROVE, () -> Items.MANGROVE_BOAT, WoodType.OAK,
			() -> Items.OAK_BOAT, WoodType.PALE_OAK, () -> Items.PALE_OAK_BOAT, WoodType.SPRUCE, () -> Items.SPRUCE_BOAT);

	public static final DispenseBehavior DISPENSE_ITEM_BEHAVIOR = new DispenseBehavior() {
		@Override
		public DispenseResult execute(BlockSource source, ItemStack stack) {
			if (!EntityStorageHolder.canInstall(getStorageItem(stack))) {
				return DispenseResult.success(stack);
			}
			Direction direction = source.state().getValue(DispenserBlock.FACING);
			Level level = source.level();
			double halfWidth = 0.5625D + ModEntities.STORAGE_BOAT.get().getWidth() / 2D;
			Vec3 center = source.center();
			double x = center.x() + direction.getStepX() * halfWidth;
			double y = center.y() + direction.getStepY() * 1.125D;
			double z = center.z() + direction.getStepZ() * halfWidth;
			BlockPos blockpos = source.pos().relative(direction);
			StorageBoat boat = createBoat(level, null, stack, x, y, z);
			boat.setYRot(direction.toYRot());
			double yOffset;
			if (boat.canBoatInFluid(level.getFluidState(blockpos).typeHolder())) {
				yOffset = 1;
			} else {
				if (!level.getBlockState(blockpos).isAir() || !boat.canBoatInFluid(level.getFluidState(blockpos.below()).typeHolder())) {
					return DropItemDispenseBehavior.INSTANCE.execute(source, stack);
				}

				yOffset = 0;
			}

			boat.setPos(x, y + yOffset, z);
			level.addFreshEntity(boat);
			stack.shrink(1);
			return DispenseResult.success(stack);
		}

		@Override
		public MapCodec<? extends DispenseBehavior> codec() {
			return DISPENSE_ITEM_CODEC;
		}
	};
	public static final MapCodec<DispenseBehavior> DISPENSE_ITEM_CODEC = MapCodec.unit(DISPENSE_ITEM_BEHAVIOR);

	public StorageBoatItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	@Override
	public ItemStack getUncraftRemainingItem(ItemStack input) {
		return new ItemStack(SUPPORTED_WOOD_TYPES.getOrDefault(getWoodType(input), () -> Items.OAK_BOAT).get());
	}

	@Override
	public List<ItemStack> getBaseMovingStorageItems() {
		return SUPPORTED_WOOD_TYPES.keySet().stream().map(type -> setWoodType(new ItemStack(this), type)).toList();
	}

	public static WoodType getWoodType(ItemStack boatStack) {
		WoodType woodType = GenericWoodStorageHelper.getWoodTypeByName(getWoodTypeName(boatStack));
		return woodType == null ? WoodType.OAK : woodType;
	}

	public static String getWoodTypeName(ItemStack boatStack) {
		return WoodStorageBlockItem.getWoodTypeName(boatStack).orElse(WoodType.OAK.name());
	}

	public static ItemStack setWoodType(ItemStack boatStack, WoodType type) {
		return setWoodTypeName(boatStack, type.name());
	}

	public static ItemStack setWoodTypeName(ItemStack boatStack, String woodTypeName) {
		return WoodStorageBlockItem.setWoodTypeName(boatStack, woodTypeName);
	}

	@Override
	public Component getName(ItemStack stack) {
		SimpleItemContent storageItemContent = stack.get(ModDataComponents.STORAGE_ITEM);
		WoodType woodType = getWoodType(stack);
		String descriptionId = woodType == WoodType.BAMBOO ? RAFT_DESCRIPTION_ID : getDescriptionId();
		return Component.translatable(descriptionId, getWoodName(woodType), storageItemContent != null ? storageItemContent.copy().getHoverName() : "");
	}

	private Component getWoodName(WoodType type) {
		return Component.translatable("wood_name." + SophisticatedStorage.MOD_ID + "." + type.name().toLowerCase(Locale.ROOT));
	}

	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack itemstack = player.getItemInHand(hand);
		if (!EntityStorageHolder.canInstall(getStorageItem(itemstack))) {
			return InteractionResult.FAIL;
		}
		HitResult hitresult = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
		if (hitresult.getType() == HitResult.Type.MISS) {
			return InteractionResult.PASS;
		} else {
			Vec3 playerViewVector = player.getViewVector(1.0F);
			List<Entity> list = level.getEntities(player, player.getBoundingBox().expandTowards(playerViewVector.scale(5)).inflate(1.0), ENTITY_PREDICATE);
			if (!list.isEmpty()) {
				Vec3 eyePosition = player.getEyePosition();
				for (Entity entity : list) {
					AABB aabb = entity.getBoundingBox().inflate(entity.getPickRadius());
					if (aabb.contains(eyePosition)) {
						return InteractionResult.PASS;
					}
				}
			}

			if (hitresult.getType() == HitResult.Type.BLOCK) {
				Vec3 location = hitresult.getLocation();
				StorageBoat boat = createBoat(level, player, itemstack, location.x, location.y, location.z);
				if (!level.noCollision(boat, boat.getBoundingBox())) {
					return InteractionResult.FAIL;
				} else {
					if (!level.isClientSide()) {
						level.addFreshEntity(boat);
						level.gameEvent(player, GameEvent.ENTITY_PLACE, hitresult.getLocation());
						itemstack.consume(1, player);
					}

					player.awardStat(Stats.ITEM_USED.get(this));
					return InteractionResult.SUCCESS;
				}
			} else {
				return InteractionResult.PASS;
			}
		}
	}

	private static StorageBoat createBoat(Level level, @Nullable Player player, ItemStack stack, double x, double y, double z) {
		StorageBoat boat = new StorageBoat(level, x, y, z);
		EntityStorageHolder<?> storageHolder = boat.getStorageHolder();
		storageHolder.setStorageItemAndCustomNameFromMovingStorageStack(stack, true);
		storageHolder.onPlace();

		boat.setWoodTypeName(getWoodTypeName(stack));
		if (player != null) {
			boat.setYRot(player.getYRot());
		}
		if (level instanceof ServerLevel serverLevel) {
			EntityType.createDefaultStackConfig(serverLevel, stack, player).apply(boat);
		}
		return boat;
	}
}
