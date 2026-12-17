package org.ExtraTortik.personalhelperfriend.veritymixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import org.ExtraTortik.personalhelperfriend.neoforge.event.ServerEvents;
import org.ExtraTortik.personalhelperfriend.verity.Verity;

@Mixin(value = ServerEvents.class, remap = false)
public class ScreamerMixin {
    @Inject(method = "triggerFatalScreamerIfLethal", at = @At("HEAD"), cancellable = true, remap = false)
    private static void verity$noScreamer(ServerPlayer player, DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        if (Verity.isFriendly(player)) cir.setReturnValue(false);
    }
}
