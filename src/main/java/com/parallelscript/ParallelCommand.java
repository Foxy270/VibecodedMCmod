package com.parallelscript;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.text.Text;

public final class ParallelCommand {
    private ParallelCommand() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) ->
                dispatcher.register(literal("parallel").requires(s -> s.hasPermissionLevel(2))
                        .then(literal("scare").executes(c -> {
                            ScareDirector.trigger(c.getSource().getPlayerOrThrow());
                            return 1;
                        }))
                        .then(literal("notalone").executes(c -> {
                            ScareDirector.notAlone(c.getSource().getPlayerOrThrow());
                            return 1;
                        }))
                        .then(literal("spawn").then(argument("variant", StringArgumentType.word())
                                .suggests((c, b) -> CommandSource.suggestMatching(ParallelEntity.VARIANTS, b))
                                .executes(c -> {
                                    String v = StringArgumentType.getString(c, "variant");
                                    ScareDirector.spawnNear(c.getSource().getPlayerOrThrow(), v, 6, 8, false);
                                    c.getSource().sendFeedback(() -> Text.literal("Spawned " + v), false);
                                    return 1;
                                })))));
    }
}
