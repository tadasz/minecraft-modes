package lt.musumod.ispanu.mixin;

import lt.musumod.ispanu.Game;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Pakeicia zala pries ja pritaikant. Fabric ivykiai leidzia zala tik uzdrausti arba stebeti, ne pakeisti. */
@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float ispanu$strongerWeapon(float damage, ServerLevel level, DamageSource source) {
		Game game = Game.get();
		return game == null ? damage : game.weaponDamage((LivingEntity) (Object) this, source, damage);
	}
}
