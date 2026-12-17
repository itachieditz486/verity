package org.ExtraTortik.personalhelperfriend.verity;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "personalhelperfriend")
public final class VerityEvents {
    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent event) {
        var root = Commands.literal("verity");
        for (String a : new String[] {"help", "defend", "follow", "stay", "come", "stop", "friendly", "hostile", "status"}) {
            root.then(Commands.literal(a).executes(c -> run(c.getSource(), new OrderParser.Order(a, "", 0))));
        }
        root.then(Commands.literal("attack").then(Commands.argument("target", StringArgumentType.greedyString())
            .executes(c -> run(c.getSource(), new OrderParser.Order("attack",
                StringArgumentType.getString(c, "target").toLowerCase(java.util.Locale.ROOT), 0)))));
        root.then(Commands.literal("give").then(Commands.argument("item", StringArgumentType.greedyString())
            .executes(c -> {
                String s = StringArgumentType.getString(c, "item").trim();
                int amount = 1;
                int cut = s.lastIndexOf(' ');
                if (cut > 0 && s.substring(cut + 1).matches("\\d{1,4}")) {
                    amount = Integer.parseInt(s.substring(cut + 1));
                    s = s.substring(0, cut);
                }
                return run(c.getSource(), new OrderParser.Order("give", s, amount));
            })));
        event.getDispatcher().register(root);
    }

    private static int run(CommandSourceStack src, OrderParser.Order order) {
        if (src.getEntity() instanceof ServerPlayer p) { Verity.run(p, order); return 1; }
        return 0;
    }

    @SubscribeEvent
    public static void onTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer p) Verity.tick(p);
    }
}
