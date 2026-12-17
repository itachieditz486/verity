package org.ExtraTortik.personalhelperfriend.veritymixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import org.ExtraTortik.personalhelperfriend.neoforge.brain.RandomHorrorEventsController;
import org.ExtraTortik.personalhelperfriend.verity.Verity;

@Mixin(value = RandomHorrorEventsController.class, remap = false)
public class HorrorEventsMixin {
    @Inject(method = {"tickPlayer", "onPlayerWakeUp", "triggerFootsteps", "triggerDoorKnocking", "triggerRealWalkingSound"},
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void verity$quiet(ServerPlayer player, CallbackInfo ci) {
        if (Verity.isFriendly(player)) ci.cancel();
    }

    @Inject(method = {"triggerDoorOpen", "triggerCreeperHiss"}, at = @At("HEAD"), cancellable = true, remap = false)
    private static void verity$quietBool(ServerPlayer player, CallbackInfoReturnable<Boolean> cir) {
        if (Verity.isFriendly(player)) cir.setReturnValue(false);
    }
}
