package net.p3pp3rf1y.sophisticatedstorageinmotion.item;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.DispenseBehavior;
import net.minecraft.core.dispenser.DropItemDispenseBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.level.gameevent.GameEvent;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.EntityStorageHolder;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.StorageMinecart;
import org.jspecify.annotations.Nullable;

public class StorageMinecartItem extends MovingStorageItem {
	public static final DispenseBehavior DISPENSE_ITEM_BEHAVIOR = new DispenseBehavior() {
		@Override
		public DispenseResult execute(BlockSource blockSource, ItemStack stack) {
			if (!EntityStorageHolder.canInstall(getStorageItem(stack))) {
				return DispenseResult.success(stack);
			}
			Direction direction = blockSource.state().getValue(DispenserBlock.FACING);
			ServerLevel serverlevel = blockSource.level();
			BlockPos blockpos = blockSource.pos().relative(direction);
			BlockState blockstate = serverlevel.getBlockState(blockpos);
			double slopeOffset;
			if (blockstate.is(BlockTags.RAILS)) {
				if (getRailShape(blockstate, serverlevel, blockpos).isSlope()) {
					slopeOffset = 0.6;
				} else {
					slopeOffset = 0.1;
				}
			} else {
				if (!blockstate.isAir()) {
					return DropItemDispenseBehavior.INSTANCE.execute(blockSource, stack);
				}

				BlockState blockstate1 = serverlevel.getBlockState(blockpos.below());
				if (!blockstate1.is(BlockTags.RAILS)) {
					return DropItemDispenseBehavior.INSTANCE.execute(blockSource, stack);
				}

				if (direction != Direction.DOWN && getRailShape(blockstate1, serverlevel, blockpos.below()).isSlope()) {
					slopeOffset = -0.4;
				} else {
					slopeOffset = -0.9;
				}
			}

			serverlevel.addFreshEntity(createMinecart(serverlevel, blockpos, slopeOffset, stack, null));
			stack.shrink(1);

			return DispenseResult.success(stack);
		}

		private static RailShape getRailShape(BlockState state, ServerLevel level, BlockPos pos) {
			Block block = state.getBlock();
			RailShape railShape;
			if (block instanceof BaseRailBlock baserailblock) {
				railShape = baserailblock.getRailShape(state, level, pos, null);
			} else {
				railShape = RailShape.NORTH_SOUTH;
			}

			return railShape;
		}

		@Override
		public MapCodec<? extends DispenseBehavior> codec() {
			return DISPENSE_ITEM_CODEC;
		}
	};
	public static final MapCodec<DispenseBehavior> DISPENSE_ITEM_CODEC = MapCodec.unit(DISPENSE_ITEM_BEHAVIOR);

	public StorageMinecartItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos blockpos = context.getClickedPos();
		BlockState blockstate = level.getBlockState(blockpos);
		if (!blockstate.is(BlockTags.RAILS)) {
			return InteractionResult.FAIL;
		} else {
			ItemStack stack = context.getItemInHand();
			if (!EntityStorageHolder.canInstall(getStorageItem(stack))) {
				return InteractionResult.FAIL;
			}
			if (level instanceof ServerLevel serverlevel) {
				RailShape railshape = blockstate.getBlock() instanceof BaseRailBlock baseRailBlock
						? baseRailBlock.getRailShape(blockstate, level, blockpos, null)
						: RailShape.NORTH_SOUTH;
				double ascendingOffset = 0.0;
				if (railshape.isSlope()) {
					ascendingOffset = 0.5;
				}

				Player player = context.getPlayer();

				serverlevel.addFreshEntity(createMinecart(serverlevel, blockpos, ascendingOffset, stack, player));
				serverlevel.gameEvent(GameEvent.ENTITY_PLACE, blockpos, GameEvent.Context.of(player, serverlevel.getBlockState(blockpos.below())));
			}

			stack.shrink(1);
			return InteractionResult.SUCCESS;
		}
	}

	private static StorageMinecart createMinecart(ServerLevel serverlevel, BlockPos blockpos, double ascendingOffset, ItemStack stack,
			@Nullable Player player) {
		StorageMinecart minecart = new StorageMinecart(serverlevel, blockpos.getX() + 0.5, blockpos.getY() + 0.0625 + ascendingOffset, blockpos.getZ() + 0.5);
		EntityStorageHolder<?> storageHolder = minecart.getStorageHolder();
		storageHolder.setStorageItemAndCustomNameFromMovingStorageStack(stack, true);
		storageHolder.onPlace();
		EntityType.createDefaultStackConfig(serverlevel, stack, player).apply(minecart);
		return minecart;
	}

	@Override
	public ItemStack getUncraftRemainingItem(ItemStack input) {
		return new ItemStack(Items.MINECART);
	}
}
