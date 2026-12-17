package org.ExtraTortik.personalhelperfriend.veritymixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import org.ExtraTortik.personalhelperfriend.content.entity.PersonalHelperFriendEntity;
import org.ExtraTortik.personalhelperfriend.core.config.ConfigValues;
import org.ExtraTortik.personalhelperfriend.neoforge.brain.PersonalHelperFriendBrainController;
import org.ExtraTortik.personalhelperfriend.neoforge.network.C2SPlayerInput;
import org.ExtraTortik.personalhelperfriend.verity.OrderParser;
import org.ExtraTortik.personalhelperfriend.verity.Verity;

@Mixin(value = PersonalHelperFriendBrainController.class, remap = false)
public class BrainControllerMixin {
    @Inject(method = "onPlayerInput", at = @At("HEAD"), cancellable = true, remap = false)
    private static void verity$orders(ServerPlayer player, C2SPlayerInput msg, CallbackInfo ci) {
        if (msg.kind() != C2SPlayerInput.Kind.TEXT && msg.kind() != C2SPlayerInput.Kind.VOICE_TRANSCRIPTION) return;
        OrderParser.Order order = OrderParser.parse(msg.text());
        if (order != null) { Verity.run(player, order); ci.cancel(); }
    }

    @Inject(method = "spawnMonster", at = @At("HEAD"), cancellable = true, remap = false)
    private static void verity$noMonster(ServerLevel level, ServerPlayer player, CallbackInfo ci) {
        if (Verity.isFriendly(player)) ci.cancel();
    }

    @Inject(method = "triggerPhase5", at = @At("HEAD"), cancellable = true, remap = false)
    private static void verity$noPhase5(ServerLevel level, ServerPlayer player, CallbackInfo ci) {
        if (Verity.isFriendly(player)) ci.cancel();
    }

    @Inject(method = {"tickStalkEvent", "tickSiren"}, at = @At("HEAD"), cancellable = true, remap = false)
    private static void verity$noStalk(ServerPlayer player, CallbackInfo ci) {
        if (Verity.isFriendly(player)) ci.cancel();
    }

    @Inject(method = "startLavaAngryEvent", at = @At("HEAD"), cancellable = true, remap = false)
    private static void verity$noAnger(ServerLevel level, PersonalHelperFriendEntity v, ServerPlayer player, int throwsCount, CallbackInfo ci) {
        if (Verity.isFriendly(player)) ci.cancel();
    }

    /** Same AI provider and settings; only the personality text changes while friendly. */
    @Inject(method = "cfgSnapshot(Lnet/minecraft/server/level/ServerPlayer;)Lorg/ExtraTortik/personalhelperfriend/core/config/ConfigValues;",
            at = @At("RETURN"), cancellable = true, remap = false)
    private static void verity$friendlyPrompt(ServerPlayer player, CallbackInfoReturnable<ConfigValues> cir) {
        if (!Verity.isFriendly(player)) return;
        ConfigValues b = cir.getReturnValue();
        String kind = "You are the player's loyal, kind friend. Never threaten, scare, unsettle or insult them.";
        cir.setReturnValue(new ConfigValues(b.companionName(), b.aiProvider(), b.aiApiKey(), b.aiEndpointUrl(), b.aiModel(), b.aiMaxTokens(), b.useCompressedPrompt(), b.aiSystemPrompt() + "\n" + kind, b.aiFormatInstructionText(), b.aiFormatInstructionVoice(), b.aiBiomeContext(), b.aiOresStructuresInstruction(), b.aiVoiceRequestSuffix(), b.ttsProvider(), b.ttsEndpointUrl(), b.ttsApiKey(), b.ttsVoiceId(), b.voiceVolume(), b.maxVoiceDistance(), b.microphoneDevice(), b.micGain(), b.rvcModel(), b.f0upKey(), b.proxy(), b.proxyType(), b.proxyHost(), b.proxyPort(), b.proxyUser(), b.proxyPass(), b.disableNeeds(), b.disableMovementNeed(), b.introGreeting(), b.thinkingMessage(), b.recordingMessage(), b.hollowPhaseDelayDays(), b.voiceRecordedMessage(), b.voiceFailedMessage(), b.allowGivingItems(), b.maxGiveItemsCount(), b.allowedGiveItemsList(), kind, b.personality()));
    }
}
