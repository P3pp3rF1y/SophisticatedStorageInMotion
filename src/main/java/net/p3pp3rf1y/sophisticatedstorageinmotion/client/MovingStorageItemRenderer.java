package net.p3pp3rf1y.sophisticatedstorageinmotion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.special.SpecialModelRenderer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedstorage.client.render.RenderHelper;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.EntityStorageHolder;
import net.p3pp3rf1y.sophisticatedstorageinmotion.entity.IMovingStorageEntity;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import java.util.function.Consumer;

public abstract class MovingStorageItemRenderer<T extends Entity & IMovingStorageEntity, D extends MovingStorageItemRenderer.RenderData>
		implements
			SpecialModelRenderer<D> {
	@Nullable
	private T movingStorage = null;

	@Override
	public void submit(@Nullable D data, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, int packedLight, int packedOverlay, boolean hasFoil,
			int color) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.level == null || data == null || !EntityStorageHolder.canInstall(data.storageItem())) {
			return;
		}

		T movingStorage = getMovingStorage(mc);
		setMovingStoragePropertiesFromData(movingStorage, data);
		movingStorage.getStorageHolder().setStorageItem(data.storageItem());

		poseStack.pushPose();
		poseStack.translate(0.5, 0, 0.5);
		EntityRenderDispatcher renderDispatcher = mc.getEntityRenderDispatcher();
		EntityRenderState entityRenderState = renderDispatcher.extractEntity(movingStorage, 0);
		entityRenderState.lightCoords = packedLight;
		renderDispatcher.submit(entityRenderState, RenderHelper.ZERO_POS_CAMERA_RENDER_STATE, 0, 0, 0, poseStack, submitNodeCollector);
		poseStack.popPose();
	}

	@Override
	public void getExtents(Consumer<Vector3fc> consumer) {
		PoseStack posestack = new PoseStack();
		T entity = getMovingStorage(Minecraft.getInstance());
		EntityRenderer<? super T, ?> entityRenderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
		if (entityRenderer instanceof IMovingStorageRenderer movingStorageRenderer) {
			movingStorageRenderer.rootModelPart().getExtentsForGui(posestack, consumer);
		}
	}

	protected abstract void setMovingStoragePropertiesFromData(T movingStorage, D data);

	private T getMovingStorage(Minecraft mc) {
		if (movingStorage == null) {
			movingStorage = instantiateMovingStorage(mc);
			movingStorage.setId(Math.floorMod(movingStorage.getClass().getName().hashCode(), Integer.MAX_VALUE - 1) + 1);
		}

		return movingStorage;
	}

	protected abstract T instantiateMovingStorage(Minecraft mc);

	public static class RenderData {
		private final ItemStack storageItem;

		public RenderData(ItemStack storageItem) {
			this.storageItem = storageItem;
		}

		public ItemStack storageItem() {
			return storageItem;
		}
	}
}
