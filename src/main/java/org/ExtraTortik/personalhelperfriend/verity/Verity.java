package org.ExtraTortik.personalhelperfriend.verity;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.ExtraTortik.personalhelperfriend.content.entity.PersonalHelperFriendEntity;
import org.ExtraTortik.personalhelperfriend.content.entity.PersonalHelperFriendMonsterEntity;
import org.ExtraTortik.personalhelperfriend.neoforge.client.Config;

/** Server-side companion orders. Everything here runs on the server thread. */
public final class Verity {
    private static final String PERSIST = "PlayerPersisted";   // survives death
    private static final String FRIENDLY = "VerityFriendly";
    private static final String DEFEND = "VerityDefend";

    private static final class Fight {
        LivingEntity target; boolean stayAfter; int age; int lastReach; int cooldown;
    }
    private static final Map<UUID, Fight> FIGHTS = new ConcurrentHashMap<>();

    private Verity() {}

    private static CompoundTag data(ServerPlayer p) {
        CompoundTag root = p.getPersistentData();
        CompoundTag t = root.getCompound(PERSIST);
        root.put(PERSIST, t);
        return t;
    }

    public static boolean isFriendly(ServerPlayer p) { return p != null && data(p).getBoolean(FRIENDLY); }

    private static void say(ServerPlayer p, String msg) {
        p.sendSystemMessage(Component.literal("<Verity> " + msg));
    }

    private static PersonalHelperFriendEntity find(ServerPlayer p) {
        List<PersonalHelperFriendEntity> all = p.serverLevel().getEntitiesOfClass(
            PersonalHelperFriendEntity.class, p.getBoundingBox().inflate(64.0));
        PersonalHelperFriendEntity best = null;
        for (PersonalHelperFriendEntity v : all) {
            UUID owner = v.getOwnerUUID();
            if (owner != null && !owner.equals(p.getUUID())) continue;
            if (best == null || v.distanceToSqr(p) < best.distanceToSqr(p)) best = v;
        }
        return best;
    }

    public static void run(ServerPlayer p, OrderParser.Order o) {
        switch (o.action()) {
            case "help" -> say(p, "/verity help, give <item> [amount], attack <target>, defend, follow, stay, come, stop, friendly, hostile, status");
            case "friendly" -> { data(p).putBoolean(FRIENDLY, true); say(p, "Friends it is. I'm on your side."); }
            case "hostile" -> { data(p).putBoolean(FRIENDLY, false); say(p, "Original personality restored."); }
            case "give" -> give(p, o.arg(), o.amount());
            case "status" -> status(p);
            case "stop" -> {
                data(p).putBoolean(DEFEND, false);
                PersonalHelperFriendEntity v = find(p);
                if (v != null) { endFight(p, v); v.clearBrainMoveTarget(); v.getNavigation().stop(); }
                else FIGHTS.remove(p.getUUID());
                say(p, "Stopped.");
            }
            default -> {
                PersonalHelperFriendEntity v = find(p);
                if (v == null) { say(p, "I can't do that from here. Put me down near you first."); return; }
                switch (o.action()) {
                    case "follow" -> { endFight(p, v); v.clearBrainMoveTarget(); v.setWaiting(false); say(p, "Following you."); }
                    case "stay" -> { endFight(p, v); data(p).putBoolean(DEFEND, false); v.clearBrainMoveTarget(); v.setWaiting(true); v.getNavigation().stop(); say(p, "I'll stay here."); }
                    case "come" -> { endFight(p, v); v.setBrainMoveTarget(p.blockPosition(), 1.4); say(p, "Coming."); }
                    case "defend" -> { data(p).putBoolean(DEFEND, true); v.setWaiting(false); say(p, "I'll watch your back."); }
                    case "attack" -> attack(p, v, o.arg());
                    default -> say(p, "I don't know that order.");
                }
            }
        }
    }

    private static void status(ServerPlayer p) {
        PersonalHelperFriendEntity v = find(p);
        Fight f = FIGHTS.get(p.getUUID());
        String task = v == null ? "not placed nearby" : f != null ? "fighting " + f.target.getName().getString()
            : v.isWaiting() ? "staying" : "following";
        say(p, "Personality: " + (isFriendly(p) ? "friendly" : "hostile (original)") + " | Task: " + task
            + " | Defend: " + (data(p).getBoolean(DEFEND) ? "on" : "off"));
    }

    // ---- items ----

    private static boolean mayUseAny(ServerPlayer p) { return p.hasPermissions(2); }

    private static Item lookup(String name) {
        String n = name.trim().replace(' ', '_');
        n = switch (n) {
            case "food" -> "cooked_beef";
            case "pickaxe", "sword", "axe", "shovel", "hoe" -> "diamond_" + n;
            case "wood", "logs" -> "oak_log";
            case "planks" -> "oak_planks";
            default -> n;
        };
        String[] tries = { n, n.replaceAll("es$", ""), n.replaceAll("s$", "") };
        for (String t : tries) {
            ResourceLocation id = ResourceLocation.tryParse(t.contains(":") ? t : "minecraft:" + t);
            if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                Item item = (Item) BuiltInRegistries.ITEM.get(id);
                return item == Items.AIR ? null : item;
            }
        }
        return null;
    }

    private static void give(ServerPlayer p, String name, int amount) {
        Item item = lookup(name);
        if (item == null) { say(p, "I don't know an item called \"" + name + "\"."); return; }
        if (amount == -1) amount = 16;
        if (amount < 1) { say(p, "The amount has to be at least 1."); return; }
        String id = BuiltInRegistries.ITEM.getKey(item).toString();
        if (!mayUseAny(p)) {
            if (!Config.ALLOW_GIVING_ITEMS.get() || !Config.ALLOWED_GIVE_ITEMS_LIST.get().contains(id)) {
                say(p, "I'm not allowed to give you " + id + "."); return;
            }
            amount = Math.min(amount, Config.MAX_GIVE_ITEMS_COUNT.get());
        }
        amount = Math.min(amount, 2304);
        int left = amount;
        while (left > 0) {
            ItemStack stack = new ItemStack((ItemLike) item, 1);
            int n = Math.min(left, stack.getMaxStackSize());
            stack.setCount(n);
            p.getInventory().add(stack);
            if (!stack.isEmpty()) p.drop(stack, false);
            left -= n;
        }
        say(p, "Here you go: " + amount + " x " + id + ".");
    }

    // ---- combat ----

    private static String typeName(Entity e) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath().replace('_', ' ');
    }

    private static boolean isProtected(ServerPlayer p, Entity e) {
        if (e == p || e instanceof PersonalHelperFriendEntity || e instanceof PersonalHelperFriendMonsterEntity) return true;
        return e instanceof TamableAnimal pet && p.getUUID().equals(pet.getOwnerUUID());
    }

    private static LivingEntity nearest(ServerPlayer p, double range, java.util.function.Predicate<LivingEntity> ok) {
        LivingEntity best = null;
        for (LivingEntity e : p.serverLevel().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range))) {
            if (!e.isAlive() || isProtected(p, e) || !ok.test(e)) continue;
            if (best == null || p.distanceToSqr(e) < p.distanceToSqr(best)) best = e;
        }
        return best;
    }

    private static void attack(ServerPlayer p, PersonalHelperFriendEntity v, String arg) {
        String want = arg.replaceFirst("^(?:that|the|this|a|an)\\s+", "").trim();
        ServerPlayer named = p.getServer().getPlayerList().getPlayerByName(want);
        LivingEntity target;
        if (named != null) target = named;
        else if (want.equals("player")) target = nearest(p, 32, e -> e instanceof ServerPlayer);
        else if (want.equals("mob") || want.equals("it") || want.equals("monster")) target = nearest(p, 24, e -> e instanceof Enemy);
        else target = nearest(p, 32, e -> !(e instanceof ServerPlayer) && typeName(e).equals(want.replace('_', ' ')));
        if (target == null || isProtected(p, target) || target.level() != v.level()) { say(p, "I can't find a target called \"" + want + "\" that I'm allowed to attack."); return; }
        if (target instanceof ServerPlayer other) {
            if (!p.getServer().isPvpAllowed() || !p.canHarmPlayer(other) || other.isCreative() || other.isSpectator()) {
                say(p, "The server's rules don't let me attack that player."); return;
            }
        }
        startFight(p, v, target);
        say(p, "Going after " + target.getName().getString() + ".");
    }

    private static void startFight(ServerPlayer p, PersonalHelperFriendEntity v, LivingEntity target) {
        Fight old = FIGHTS.get(p.getUUID());
        Fight f = new Fight();
        f.target = target;
        f.stayAfter = old != null ? old.stayAfter : v.isWaiting();
        FIGHTS.put(p.getUUID(), f);
        v.clearBrainMoveTarget();
        v.setWaiting(true);   // pauses the follow goals while fighting
        v.getPersistentData().putBoolean("VerityFight", true);
        v.getPersistentData().putBoolean("VerityStayAfter", f.stayAfter);
        v.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack((ItemLike) Items.DIAMOND_SWORD, 1));
    }

    private static void endFight(ServerPlayer p, PersonalHelperFriendEntity v) {
        Fight f = FIGHTS.remove(p.getUUID());
        if (f == null) return;
        restore(v);
    }

    /** Also cleans up a fight cut short by a save and reload. */
    private static void restore(PersonalHelperFriendEntity v) {
        if (!v.getPersistentData().getBoolean("VerityFight")) return;
        v.getNavigation().stop();
        v.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        v.setWaiting(v.getPersistentData().getBoolean("VerityStayAfter"));
        v.getPersistentData().putBoolean("VerityFight", false);
    }

    public static void tick(ServerPlayer p) {
        if (isFriendly(p) && p.tickCount % 20 == 0) {
            for (PersonalHelperFriendMonsterEntity m : p.serverLevel().getEntitiesOfClass(
                    PersonalHelperFriendMonsterEntity.class, p.getBoundingBox().inflate(128.0))) m.discard();
        }
        Fight f = FIGHTS.get(p.getUUID());
        if (f == null) {
            if (p.tickCount % 20 == 0) {
                PersonalHelperFriendEntity idle = find(p);
                if (idle != null) restore(idle);
            }
            if (p.tickCount % 10 != 0 || !data(p).getBoolean(DEFEND) || !p.isAlive()) return;
            PersonalHelperFriendEntity v = find(p);
            if (v == null) return;
            LivingEntity threat = nearest(p, 12, e -> e instanceof Enemy && p.hasLineOfSight(e));
            if (threat != null) startFight(p, v, threat);
            return;
        }
        PersonalHelperFriendEntity v = find(p);
        if (v == null) { FIGHTS.remove(p.getUUID()); return; }
        LivingEntity t = f.target;
        String end = null;
        ++f.age;
        if (!p.isAlive()) end = "";
        else if (!t.isAlive()) end = "Done.";
        else if (isProtected(p, t) || (t instanceof ServerPlayer ally && !p.canHarmPlayer(ally))) end = "I won't attack them.";
        else if (t.level() != v.level() || p.distanceToSqr(t) > 48 * 48 || f.age - f.lastReach > 200) end = "I can't reach it.";
        else if (t instanceof ServerPlayer other && (!p.getServer().isPvpAllowed() || other.isCreative() || other.isSpectator())) end = "I have to stop attacking them.";
        if (end != null) {
            endFight(p, v);
            if (!end.isEmpty()) say(p, end);
            return;
        }
        v.getLookControl().setLookAt(t, 30.0F, 30.0F);
        if (f.cooldown > 0) --f.cooldown;
        if (v.distanceToSqr(t) <= 6.25 && v.hasLineOfSight(t)) {
            f.lastReach = f.age;
            v.getNavigation().stop();
            if (f.cooldown == 0) {
                v.swing(InteractionHand.MAIN_HAND, true);
                v.doHurtTarget(t);   // vanilla mob attack: sword damage, enchantments, knockback
                f.cooldown = 13;
            }
        } else if (f.age % 10 == 1) {
            v.getNavigation().moveTo(t, 1.4);
        }
    }
}
