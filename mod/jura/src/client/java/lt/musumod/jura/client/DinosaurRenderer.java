package lt.musumod.jura.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import lt.musumod.jura.entity.Dinosaur;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;

/** Failai pagal rūšies id: geckolib/models/entity, geckolib/animations/entity, textures/entity. */
public class DinosaurRenderer<T extends Dinosaur, R extends LivingEntityRenderState & GeoRenderState> extends GeoEntityRenderer<T, R> {
	public DinosaurRenderer(EntityRendererProvider.Context context, EntityType<T> type, float shadow) {
		super(context, type);
		this.shadowRadius = shadow;
	}

	@Override
	public void scaleModelForRender(RenderPassInfo<R> info, float width, float height) {
		float age = info.renderState().ageScale; // jaunikliai mažesni
		super.scaleModelForRender(info, width * age, height * age);
	}

	@Override
	public void adjustModelBonesForRender(RenderPassInfo<R> info, BoneSnapshots bones) {
		float yaw = Mth.clamp(info.renderState().yRot, -40, 40) * Mth.DEG_TO_RAD;
		float pitch = Mth.clamp(info.renderState().xRot, -25, 25) * Mth.DEG_TO_RAD;
		bones.ifPresent("head", head -> head.setRotX(head.getRotX() - pitch * 0.6F).setRotY(head.getRotY() - yaw * 0.6F));
	}
}
