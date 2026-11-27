package net.p3pp3rf1y.sophisticatedstorageinmotion.common.gui;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedstorage.common.gui.MovingTankContainerMenu;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.IMovingStorageEntity;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModEntities;

public class MovingTankEntityContainerMenu extends MovingTankContainerMenu {
	public MovingTankEntityContainerMenu(int id, Player player, int entityId) {
		this(id, player, player.level().getEntity(entityId));
	}

	private MovingTankEntityContainerMenu(int id, Player player, Entity entity) {
		super(ModEntities.MOVING_TANK_CONTAINER_TYPE.get(), id, player, entity, () -> ((IMovingStorageEntity) entity).getStorageHolder().getStorageWrapper(),
				((IMovingStorageEntity) entity)::getStorageItem,
				() -> entity.isAlive() && player.isWithinEntityInteractionRange(entity, 4.0F) && !((IMovingStorageEntity) entity).getStorageHolder().isPacked(),
				((IMovingStorageEntity) entity).instantiateExtraSlots());
	}

	public static MovingTankEntityContainerMenu fromBuffer(int id, Inventory inventory, FriendlyByteBuf buffer) {
		return new MovingTankEntityContainerMenu(id, inventory.player, MovingStorageContainerMenu.readMenuData(buffer, inventory.player));
	}
}
