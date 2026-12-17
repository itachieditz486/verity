package org.ExtraTortik.personalhelperfriend.verity;

import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import org.ExtraTortik.personalhelperfriend.neoforge.registry.ModEntities;

/** The 0.0.7 entity has no attack damage attribute, which a real mob attack requires. */
@EventBusSubscriber(modid = "personalhelperfriend", bus = EventBusSubscriber.Bus.MOD)
public final class VerityAttributes {
    @SubscribeEvent
    public static void addAttackDamage(EntityAttributeModificationEvent event) {
        var type = ModEntities.PERSONALHELPERFRIEND_ENTITY.get();
        if (!event.has(type, Attributes.ATTACK_DAMAGE)) event.add(type, Attributes.ATTACK_DAMAGE, 1.0);
    }
}
