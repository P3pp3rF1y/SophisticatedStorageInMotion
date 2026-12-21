package net.p3pp3rf1y.sophisticatedstorageinmotion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.equine.AbstractChestedHorse;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterHudLayersEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.VanillaHudLayers;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.p3pp3rf1y.sophisticatedcore.client.render.BlockHighlightRenderHelper;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedcore.util.VoxelOutliner;
import net.p3pp3rf1y.sophisticatedstorageinmotion.SophisticatedStorageInMotion;
import net.p3pp3rf1y.sophisticatedstorageinmotion.client.gui.PaintbrushMovingStorageOverlay;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.IMovingStorageEntity;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.MovingStorageData;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModEntitiesClient;
import net.p3pp3rf1y.sophisticatedstorageinmotion.init.ModItems;
import net.p3pp3rf1y.sophisticatedstorageinmotion.item.MovingStorageItem;
import net.p3pp3rf1y.sophisticatedstorageinmotion.item.MovingStorageItemClient;

import java.util.function.BiConsumer;

public class ClientEventHandler {
	private static final DeferredRegister<MapCodec<? extends SpecialModelRenderer.Unbaked<?>>> SPECIAL_MODEL_RENDERERS = DeferredRegister
			.create(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, SophisticatedStorageInMotion.MOD_ID);
	private static final int PAINTBRUSH_CAN_APPLY_HIGHLIGHT_COLOR = 0x69c53b;
	private static final int PAINTBRUSH_MISSING_ITEMS_HIGHLIGHT_COLOR = 0xc53b3b;

	private static final BiConsumer<LivingEntity, LivingEntityRenderState> STORAGE_HORSE_RENDER_STATE_MODIFIER = (entity, renderState) -> {
		if (!(entity instanceof AbstractChestedHorse chestedHorse) || !(entity instanceof IMovingStorageEntity movingStorage)
				|| movingStorage.getStorageItem().isEmpty()) {
			return;
		}

		renderState.setRenderData(ContextKeys.HORSE_CLASS, chestedHorse.getClass());
		renderState.setRenderData(ContextKeys.RENDER_BLOCK_ENTITY, movingStorage.getStorageHolder().getRenderBlockEntity());
	};

	public static void registerHandlers(IEventBus modBus) {
		modBus.addListener(ClientEventHandler::registerOverlay);
		modBus.addListener(ClientEventHandler::registerTooltipComponent);
		SPECIAL_MODEL_RENDERERS.register(ModItems.STORAGE_MINECART.getId().getPath(), () -> StorageMinecartItemRenderer.Unbaked.MAP_CODEC);
		SPECIAL_MODEL_RENDERERS.register(ModItems.STORAGE_BOAT.getId().getPath(), () -> StorageBoatItemRenderer.Unbaked.MAP_CODEC);
		SPECIAL_MODEL_RENDERERS.register(modBus);
		modBus.addListener(ClientEventHandler::registerMovingStorageRenderStateModifiers);
		ModEntitiesClient.registerHandlers(modBus);

		IEventBus eventBus = NeoForge.EVENT_BUS;
		eventBus.addListener(ClientMovingStorageContentsTooltip::onWorldLoad);
		eventBus.addListener(ClientEventHandler::onLoggingOut);
		eventBus.addListener(ClientEventHandler::submitCustomGeometry);
	}

	private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		MovingStorageData.clearClientContents();
		MovingStorageItemClient.invalidateStashPreviews();
		ClientMovingStorageContentsTooltip.clearPreview();
	}

	private static void submitCustomGeometry(SubmitCustomGeometryEvent event) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		if (player == null || mc.level == null || mc.gui.screen() != null || !(mc.hitResult instanceof EntityHitResult entityHitResult)
				|| !(entityHitResult.getEntity() instanceof IMovingStorageEntity)) {
			return;
		}

		InventoryHelper.getItemFromEitherHand(player, net.p3pp3rf1y.sophisticatedstorage.init.ModItems.PAINTBRUSH.get())
				.flatMap(paintbrush -> PaintbrushMovingStorageOverlay.getItemRequirementsFor(paintbrush, player, entityHitResult.getEntity()))
				.ifPresent(itemRequirements -> submitPaintbrushEntityHighlight(event.getSubmitNodeCollector(), event.getPoseStack(),
						mc.getDeltaTracker().getGameTimeDeltaPartialTick(false), event.getLevelRenderState().cameraRenderState.pos, entityHitResult.getEntity(),
						itemRequirements.itemsMissing().isEmpty()));
	}

	private static void submitPaintbrushEntityHighlight(SubmitNodeCollector submitNodeCollector, PoseStack poseStack, float partialTick, Vec3 cameraPos,
			Entity entity, boolean canApply) {
		AABB boundingBox = entity.getBoundingBox();
		double x = Mth.lerp(partialTick, entity.xOld, entity.getX());
		double y = Mth.lerp(partialTick, entity.yOld, entity.getY());
		double z = Mth.lerp(partialTick, entity.zOld, entity.getZ());
		int color = canApply ? PAINTBRUSH_CAN_APPLY_HIGHLIGHT_COLOR : PAINTBRUSH_MISSING_ITEMS_HIGHLIGHT_COLOR;

		poseStack.pushPose();
		poseStack.translate(x - cameraPos.x(), y - cameraPos.y(), z - cameraPos.z());
		BlockHighlightRenderHelper.submitThickEdges(submitNodeCollector, poseStack, color, VoxelOutliner.edgesFromAABB(boundingBox), entity.getX(),
				entity.getY(), entity.getZ());
		poseStack.popPose();
	}

	private static void registerMovingStorageRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
		event.registerEntityModifier(StorageBoatRenderer.class, StorageBoatRenderer.RENDER_STATE_MODIFIER);
		event.registerEntityModifier(StorageMinecartRenderer.class, StorageMinecartRenderer.RENDER_STATE_MODIFIER);
		event.registerEntityModifier((Class<EntityRenderer<LivingEntity, LivingEntityRenderState>>) (Class<?>) LivingEntityRenderer.class,
				STORAGE_HORSE_RENDER_STATE_MODIFIER);
	}

	private static void registerOverlay(RegisterHudLayersEvent event) {
		event.registerAbove(VanillaHudLayers.HOTBAR, Identifier.fromNamespaceAndPath(SophisticatedStorageInMotion.MOD_ID, "paintbrush_moving_storage_info"),
				PaintbrushMovingStorageOverlay.HUD_PAINTBRUSH_INFO);
	}

	private static void registerTooltipComponent(RegisterClientTooltipComponentFactoriesEvent event) {
		event.register(MovingStorageItem.MovingStorageContentsTooltip.class, ClientMovingStorageContentsTooltip::new);
	}
}
