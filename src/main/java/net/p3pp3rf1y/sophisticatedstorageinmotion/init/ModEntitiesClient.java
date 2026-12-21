package net.p3pp3rf1y.sophisticatedstorageinmotion.init;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.registries.DependentDeferredRegister;
import net.p3pp3rf1y.sophisticatedstorageinmotion.SophisticatedStorageInMotion;
import net.p3pp3rf1y.sophisticatedstorageinmotion.client.StorageBoatRenderer;
import net.p3pp3rf1y.sophisticatedstorageinmotion.client.StorageMinecartRenderer;
import net.p3pp3rf1y.sophisticatedstorageinmotion.client.gui.MovingLimitedBarrelScreen;
import net.p3pp3rf1y.sophisticatedstorageinmotion.client.gui.MovingLimitedBarrelSettingsScreen;
import net.p3pp3rf1y.sophisticatedstorageinmotion.client.gui.MovingStorageScreen;
import net.p3pp3rf1y.sophisticatedstorageinmotion.client.gui.MovingStorageSettingsScreen;
import net.p3pp3rf1y.sophisticatedstorageinmotion.client.gui.MovingTankScreen;

public class ModEntitiesClient {
	private static final DependentDeferredRegister.MenuScreen SCREENS = DependentDeferredRegister.createMenuScreens(SophisticatedStorageInMotion.MOD_ID);
	private static final DependentDeferredRegister.EntityRenderers RENDERERS = DependentDeferredRegister
			.createEntityRenderers(SophisticatedStorageInMotion.MOD_ID);

	public static void registerHandlers(IEventBus modBus) {
		RENDERERS.registerRenderer(ModEntities.STORAGE_MINECART, StorageMinecartRenderer::new);
		RENDERERS.registerRenderer(ModEntities.STORAGE_BOAT, StorageBoatRenderer::new);
		RENDERERS.register(modBus);

		SCREENS.registerScreen(ModEntities.MOVING_TANK_CONTAINER_TYPE, MovingTankScreen::new);
		SCREENS.registerScreen(ModEntities.MOVING_STORAGE_CONTAINER_TYPE, MovingStorageScreen::constructScreen);
		SCREENS.registerScreen(ModEntities.MOVING_STORAGE_SETTINGS_CONTAINER_TYPE, MovingStorageSettingsScreen::constructScreen);
		SCREENS.registerScreen(ModEntities.MOVING_LIMITED_BARREL_CONTAINER_TYPE, MovingLimitedBarrelScreen::new);
		SCREENS.registerScreen(ModEntities.MOVING_LIMITED_BARREL_SETTINGS_CONTAINER_TYPE, MovingLimitedBarrelSettingsScreen::new);
		SCREENS.register(modBus);
	}
}
