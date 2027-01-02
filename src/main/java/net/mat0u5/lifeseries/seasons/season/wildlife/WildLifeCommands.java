package net.mat0u5.lifeseries.seasons.season.wildlife;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.mat0u5.lifeseries.LifeSeries;
import net.mat0u5.lifeseries.command.manager.CustomCommand;
import net.mat0u5.lifeseries.config.modifiable.ModifiableText;
import net.mat0u5.lifeseries.config.modifiable.ModifiableTextManager;
import net.mat0u5.lifeseries.entity.mothercow.MotherCow;
import net.mat0u5.lifeseries.registries.MobRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntitySpawnReason;
import net.mat0u5.lifeseries.entity.snail.Snail;
import net.mat0u5.lifeseries.network.LifeSeriesNetworkHandlerServer;
import net.mat0u5.lifeseries.network.packets.simple.SimplePackets;
import net.mat0u5.lifeseries.seasons.season.Seasons;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.WildcardManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.Wildcards;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.Callback;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.GravitySwap;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.Hunger;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.MobSwap;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.snails.PreBuiltSnailSkins;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.snails.SnailSkins;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.snails.Snails;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.SuperpowersWildcard;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.ToggleableSuperpower;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower.Necromancy;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.mat0u5.lifeseries.utils.other.TaskScheduler;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.mat0u5.matlib.utils.other.ActionText;
import net.mat0u5.matlib.utils.other.TextUtils;
import net.mat0u5.matlib.utils.player.PermissionManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapShuffleManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapProfileRegistry;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwapItemRegistry;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.AttributeSwap;
import net.minecraft.world.phys.Vec3;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.GravitySwap;
import net.minecraft.network.chat.Component;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;

public class WildLifeCommands extends CustomCommand {

    @Override
    public boolean isAllowed() {
        return LifeSeries.isSeason(Seasons.WILD_LIFE);
    }

    @Override
    public Component getBannedText() {
        return Component.nullToEmpty("This command is only available when playing Wild Life.");
    }

    public List<String> getAdminCommands() {
        return List.of("wildcard", "snail", "superpower", "hunger", "mobswap", "mothercow");
    }

    public List<String> getNonAdminCommands() {
        return List.of("snail");
    }

    @Override
    public void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
            literal("wildcard")
                .requires(requireAdmin())
                .then(literal("list")
                    .executes(context -> listWildcards(
                        context.getSource())
                    )
                )
                .then(literal("listActive")
                    .executes(context -> listActiveWildcards(
                        context.getSource())
                    )
                )
                .then(literal("activate")
                    .then(argument("wildcard", greedyStringArg())
                        .suggests(suggestList(this::suggestionsActivateWildcard))
                        .executes(context -> activateWildcard(
                            context.getSource(), StringArgumentType.getString(context, "wildcard"))
                        )
                    )
                )
                .then(literal("deactivate")
                    .then(argument("wildcard", greedyStringArg())
                        .suggests(suggestList(this::suggestionsDeactivateWildcard))
                        .executes(context -> deactivateWildcard(
                            context.getSource(), StringArgumentType.getString(context, "wildcard"))
                        )
                    )
                )
                .then(literal("choose")
                    // Checked in the method itself for >= 26.4
                    //? if <= 26.3 {
                    /*.requires(source -> (LifeSeriesNetworkHandlerServer.wasHandshakeSuccessful(source.getPlayer()) || (source.getEntity() == null)))
                    *///?}
                    .executes(context -> chooseWildcard(
                        context.getSource())
                    )
                )
                .then(literal("attributes")
                    .executes(context -> inspectAttributeSwapItem(context.getSource(), null))
                    //? if >= 26.4 {
                    .then(literal("received")
                        .then(argument("item", greedyStringArg())
                            .executes(context -> inspectAttributeSwapReceived(
                                context.getSource(), parseAttributeSwapItemId(StringArgumentType.getString(context, "item")))
                            )
                        )
                    )
                    .then(argument("item", greedyStringArg())
                        .executes(context -> inspectAttributeSwapItem(
                            context.getSource(), parseAttributeSwapItemId(StringArgumentType.getString(context, "item")))
                        )
                    )
                    //?} else {
                    .then(argument("item", stringArg())
                        .executes(context -> inspectAttributeSwapItem(
                            context.getSource(), Identifier.tryParse(StringArgumentType.getString(context, "item")))
                        )
                    )
                    .then(literal("received")
                        .then(argument("item", stringArg())
                            .executes(context -> inspectAttributeSwapReceived(
                                context.getSource(), Identifier.tryParse(StringArgumentType.getString(context, "item")))
                            )
                        )
                    )
                    //?}
                )
                .then(literal("effect")
                        .then(literal("dots")
                                .executes(context -> effectDots(
                                        context.getSource())
                                )
                        )
                        .then(literal("activate")
                                .executes(context -> effectActivate(
                                        context.getSource(), false)
                                )
                                .then(literal("all")
                                        .executes(context -> effectActivate(
                                                context.getSource(), true)
                                        )
                                )
                        )
                        .then(literal("makeItWild")
                                .executes(context -> effectMakeItWild(
                                        context.getSource())
                                )
                        )
                )
        );
        dispatcher.register(
            literal("mothercow")
                .requires(requireAdmin())
                .then(literal("summon")
                    .executes(context -> summonMotherCow(context.getSource(), null))
                    .then(argument("pos", BlockPosArgument.blockPos())
                        .executes(context -> summonMotherCow(context.getSource(),
                            BlockPosArgument.getBlockPos(context, "pos")))
                    )
                )
                .then(literal("remove")
                    .executes(context -> removeMotherCow(context.getSource()))
                )
        );
        dispatcher.register(
            literal("snail")
                .then(literal("names")
                    .then(literal("set")
                        .requires(requireAdmin())
                        .then(argument("player", EntityArgument.player())
                            .then(argument("name", greedyStringArg())
                                .executes(context -> setSnailName(context.getSource(), EntityArgument.getPlayer(context, "player"), StringArgumentType.getString(context, "name")))
                            )
                        )
                    )
                    .then(literal("reset")
                        .requires(requireAdmin())
                        .then(argument("player", EntityArgument.players())
                            .executes(context -> resetSnailName(context.getSource(), EntityArgument.getPlayers(context, "player")))
                        )
                    )
                    .then(literal("get")
                        .then(argument("player", EntityArgument.players())
                            .executes(context -> getSnailNames(context.getSource(), EntityArgument.getPlayers(context, "player")))
                        )
                    )
                    .then(literal("request")
                        .then(argument("name", greedyStringArg())
                                .executes(context -> requestSnailName(context.getSource(), StringArgumentType.getString(context, "name")))
                        )
                    )
                )
                .then(literal("textures")
                    .requires(requireAdmin())
                    .executes(context -> getSnailTexturesInfo(context.getSource()))
                    .then(literal("list")
                            .executes(context -> getSnailTextures(context.getSource(), false))
                            .then(literal("all")
                                    .executes(context -> getSnailTextures(context.getSource(), true))
                            )
                    )
                    .then(literal("info")
                        .executes(context -> getSnailTexturesInfo(context.getSource()))
                    )
                    .then(literal("reload")
                            .executes(context -> snailTexturesReload(context.getSource()))
                    )
                    .then(literal("preset")
                            .executes(context -> getSnailPresetsInfo(context.getSource()))
                            .then(literal("info")
                                    .executes(context -> getSnailPresetsInfo(context.getSource()))
                            )
                            .then(literal("set")
                                    .then(argument("players", EntityArgument.players())
                                            .then(argument("skin", greedyStringArg())
                                                    .suggests(suggestList(PreBuiltSnailSkins.prebuiltSkins))
                                                    .executes(context -> snailTexturesPreset(context.getSource(), EntityArgument.getPlayers(context, "players"), StringArgumentType.getString(context, "skin")))
                                            )
                                    )
                            )
                            .then(literal("randomize")
                                    .then(argument("players", EntityArgument.players())
                                                .executes(context -> snailTexturesPresetRandom(context.getSource(), EntityArgument.getPlayers(context, "players")))
                                    )
                            )
                            .then(literal("reset")
                                    .then(argument("players", EntityArgument.players())
                                            .executes(context -> snailTexturesPresetReset(context.getSource(), EntityArgument.getPlayers(context, "players")))
                                    )
                            )
                    )
                )
                .then(literal("control")
                        .requires(requireAdmin())
                        .then(literal("despawn")
                                .then(argument("player", EntityArgument.players())
                                        .executes(context -> despawnSnailFor(
                                                context.getSource(),
                                                EntityArgument.getPlayers(context, "player")
                                        ))
                                )
                        )
                        .then(literal("spawn")
                                .then(argument("player", EntityArgument.players())
                                        .executes(context -> spawnSnailFor(
                                                context.getSource(),
                                                EntityArgument.getPlayers(context, "player")
                                        ))
                                )
                        )
                        .then(literal("toggle")
                                .then(argument("player", EntityArgument.players())
                                        .executes(context -> toggleSnailFor(
                                                context.getSource(),
                                                EntityArgument.getPlayers(context, "player")
                                        ))
                                )
                        )
                )
        );
        dispatcher.register(
            literal("superpower")
                .requires(requireAdmin())
                .then(literal("set")
                    .then(argument("player", EntityArgument.players())
                        .then(argument("superpower", stringArg())
                            .suggests(suggestList(Superpowers.getImplementedStr()))
                            .executes(context -> setSuperpower(context.getSource(), EntityArgument.getPlayers(context, "player"), StringArgumentType.getString(context, "superpower")))
                        )
                    )
                )
                .then(literal("reset")
                        .then(argument("player", EntityArgument.players())
                                .executes(context -> resetSuperpowers(context.getSource(), EntityArgument.getPlayers(context, "player")))
                        )
                )
                .then(literal("randomize")
                    .then(argument("player", EntityArgument.players())
                            .executes(context -> setRandomSuperpowers(context.getSource(), EntityArgument.getPlayers(context, "player")))
                    )
                    .executes(context -> setRandomSuperpowers(context.getSource()))
                )
                .then(literal("get")
                    .then(argument("player", EntityArgument.player())
                        .executes(context -> getSuperpower(context.getSource(), EntityArgument.getPlayer(context, "player")))
                    )
                )
                .then(literal("cooldown")
                        .then(argument("player", EntityArgument.players())
                                .then(literal("set")
                                        .then(argument("amount", integerArg(0))
                                                .executes(context -> setSuperpowerCooldown(context.getSource(), EntityArgument.getPlayers(context, "player"), IntegerArgumentType.getInteger(context, "amount")))
                                        )
                                )
                                .then(literal("reset")
                                        .executes(context -> setSuperpowerCooldown(context.getSource(), EntityArgument.getPlayers(context, "player"), null))
                                )
                                .then(literal("get")
                                        .executes(context -> getSuperpowerCooldown(context.getSource(), EntityArgument.getPlayers(context, "player")))
                                )
                        )
                )
                .then(literal("force")
                    .then(argument("player", EntityArgument.players())
                        .then(argument("superpower", stringArg())
                            .suggests(suggestList(Superpowers.getImplementedStr()))
                            .executes(context -> assignSuperpower(context.getSource(), EntityArgument.getPlayers(context, "player"), StringArgumentType.getString(context, "superpower")))
                        )
                        .then(literal("reset")
                                .executes(context -> assignSuperpower(context.getSource(), EntityArgument.getPlayers(context, "player"), null))
                        )
                    )
                )
                .then(literal("trigger")
                        .then(argument("player", EntityArgument.players())
                                .executes(context -> triggerSuperpower(context.getSource(), EntityArgument.getPlayers(context, "player")))
                        )
                )
        );
        dispatcher.register(
            literal("hunger")
                .requires(requireAdmin())
                .then(literal("randomizeFood")
                        .executes(context -> randomizeFood(context.getSource()))
                )
        );
        
        dispatcher.register(
            literal("gravityswap")
                .requires(requireAdmin())
                .then(literal("flip")
                        .executes(context -> gravitySwapFlip(context.getSource()))
                )
                .then(literal("skip")
                        .then(argument("minutes", integerArg(1))
                                .executes(context -> gravitySwapSkip(context.getSource(), IntegerArgumentType.getInteger(context, "minutes")))
                        )
                )
                .then(literal("status")
                        .executes(context -> gravitySwapStatus(context.getSource()))
                )
        );
        dispatcher.register(
            literal("mobswap")
                .requires(requireAdmin())
                .then(literal("swap")
                        .executes(context -> mobSwapTrigger(context.getSource()))
                )
        );
        dispatcher.register(
                literal("zombie")
                        .requires(requireAdmin())
                        .then(argument("player", EntityArgument.players())
                                .executes(context -> spawnZombies(context.getSource(), EntityArgument.getPlayers(context, "player"), null))
                                .then(argument("location", Vec3Argument.vec3())
                                        .executes(context -> spawnZombies(context.getSource(), EntityArgument.getPlayers(context, "player"), Vec3Argument.getVec3(context, "location")))
                                )
                        )
        );
    }

    public int spawnZombies(CommandSourceStack source, Collection<ServerPlayer> targets, Vec3 pos) {
        if (checkBanned(source)) return -1;

        boolean singleTarget = targets.size() == 1;

        List<ServerPlayer> spawnedPlayers = new ArrayList<>();

        for (ServerPlayer player : targets) {
            if (((IPlayer) player).ls$isWatcher()) {
                if (singleTarget) {
                    sendCommandFailure(source, ModifiableText.PLAYER_ERROR_WATCHER.get());
                    return -1;
                }
                continue;
            }
            if (!((IPlayer) player).ls$isDead()) {
                if (singleTarget) {
                    sendCommandFailure(source, ModifiableText.PLAYER_ERROR_ALIVE.get());
                    return -1;
                }
                continue;
            }
            if (Necromancy.isRessurectedPlayer(player)) {
                if (singleTarget) {
                    sendCommandFailure(source, ModifiableText.WILDLIFE_ERROR_ZOMBIE_ALREADY.get());
                    return -1;
                }
                continue;
            }
            Necromancy.addManuallyRessurectedPlayer(player, pos);
            spawnedPlayers.add(player);
        }

        if (spawnedPlayers.size() == 1) {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_ZOMBIE_SPAWN_SINGLE.get(spawnedPlayers.get(0)));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_ZOMBIE_SPAWN_MULTIPLE.get(spawnedPlayers.size()));
        }
        return 1;
    }

    public int snailTexturesPreset(CommandSourceStack source, Collection<ServerPlayer> targets, String name) {
        if (checkBanned(source)) return -1;

        if (targets.size() == 1 && SnailSkins.getAllSkins(true).contains(targets.iterator().next().getScoreboardName().toLowerCase(Locale.ROOT))) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_PRESET_ERROR_CUSTOM.get());
            return -1;
        }

        if (!PreBuiltSnailSkins.isValidPrebuiltSkin(name)) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_PRESET_ERROR.get());
            return -1;
        }

        for (ServerPlayer player : targets) {
            PreBuiltSnailSkins.setPrebuiltSkin(player, name);
        }
        PreBuiltSnailSkins.sendPrebuiltSkins();

        if (targets.size() == 1) {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_PRESET_SET_SINGLE.get(targets.iterator().next(), name));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_PRESET_SET_MULTIPLE.get(targets.size(), name));
        }
        return 1;
    }

    public int snailTexturesPresetRandom(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;

        if (targets.size() == 1 && SnailSkins.getAllSkins(true).contains(targets.iterator().next().getScoreboardName().toLowerCase(Locale.ROOT))) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_PRESET_ERROR_CUSTOM.get());
            return -1;
        }

        for (ServerPlayer player : targets) {
            PreBuiltSnailSkins.randomPrebuiltSkin(player);
        }
        PreBuiltSnailSkins.sendPrebuiltSkins();

        if (targets.size() == 1) {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_PRESET_RANDOM_SINGLE.get(targets.iterator().next()));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_PRESET_RANDOM_MULTIPLE.get(targets.size()));
        }
        return 1;
    }

    public int snailTexturesPresetReset(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;

        for (ServerPlayer player : targets) {
            PreBuiltSnailSkins.resetPrebuiltSkin(player);
        }
        PreBuiltSnailSkins.sendPrebuiltSkins();

        if (targets.size() == 1) {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_PRESET_RESET_SINGLE.get(targets.iterator().next()));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_PRESET_RESET_MULTIPLE.get(targets.size()));
        }
        return 1;
    }

    public int despawnSnailFor(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;

        for (ServerPlayer player : targets) {
            List<Snail> snails = Snails.snails.remove(player.getUUID());
            if (snails != null) {
                for (Snail snail : snails) {
                    if (snail != null) {
                        snail.serverData.despawn();
                    }
                }
            }
        }

        if (targets.size() == 1) {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_DESPAWN_SINGLE.get(targets.iterator().next()));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_DESPAWN_MULTIPLE.get(targets.size()));
        }

        return 1;
    }
    public int spawnSnailFor(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;

        for (ServerPlayer player : targets) {
            Snails.preventSnails.remove(player.getUUID());
            Snails.spawnSnailFor(player);
        }

        if (targets.size() == 1) {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_SPAWN_SINGLE.get(targets.iterator().next()));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_SPAWN_MULTIPLE.get(targets.size()));
        }

        return 1;
    }

    public int toggleSnailFor(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;


        if (targets.size() == 1) {
            ServerPlayer player = targets.iterator().next();
            boolean canHaveSnail = Snails.toggleSnailPrevent(player);
            if (canHaveSnail) {
                sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_SPAWN_ALLOW.get(player));
            }
            else {
                sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_SPAWN_PREVENT.get(player));
            }
        }
        else {
            for (ServerPlayer player : targets) {
                Snails.toggleSnailPrevent(player);
            }
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_SPAWN_TOGGLE_MULTIPLE.get(targets.size()));
        }

        return 1;
    }


    public int summonMotherCow(CommandSourceStack source, BlockPos chosen) {
        if (checkBanned(source)) return -1;

        ServerLevel level = source.getLevel();
        BlockPos pos = chosen == null ? inFrontOf(source) : chosen;
        for (int i = 0; i < 64 && level.getBlockState(pos.below()).getCollisionShape(level, pos.below()).isEmpty(); i++) {
            pos = pos.below();
        }
        if (MobRegistry.MOTHER_COW.spawn(level, pos, EntitySpawnReason.TRIGGERED) == null) {
            sendCommandFailure(source, Component.literal("Mother Cow could not be summoned here."));
            return -1;
        }
        String subtitle = WildLifeConfig.get().COWBOSS_SUBTITLE.get()
                .replace("{x}", String.valueOf(pos.getX()))
                .replace("{y}", String.valueOf(pos.getY()))
                .replace("{z}", String.valueOf(pos.getZ()));
        PlayerUtils.sendTitleWithSubtitleToPlayers(PlayerUtils.getAllPlayers(),
                titleText(WildLifeConfig.get().COWBOSS_TITLE.get()), titleText(subtitle), 10, 80, 20);
        return 1;
    }

    private static Component titleText(String text) {
        return Component.literal(ModifiableTextManager.toMinecraftColorFormatting(text));
    }

    private static BlockPos inFrontOf(CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        Vec3 origin = source.getPosition();
        if (player != null) {
            Vec3 look = player.getLookAngle();
            origin = origin.add(new Vec3(look.x, 0.0, look.z).normalize().scale(8.0));
        }
        return BlockPos.containing(origin.x, origin.y + 4.0, origin.z);
    }

    public int removeMotherCow(CommandSourceStack source) {
        if (checkBanned(source)) return -1;

        int removed = 0;
        for (ServerLevel level : source.getServer().getAllLevels()) {
            for (MotherCow boss : level.getEntities(MobRegistry.MOTHER_COW, boss -> true)) {
                boss.discard();
                removed++;
            }
        }
        sendCommandFeedback(source, Component.literal("Removed " + removed + " Mother Cow(s)."));
        return removed;
    }

    public int effectDots(CommandSourceStack source) {
        if (checkBanned(source)) return -1;

        WildcardManager.showDots();

        return 1;
    }

    public int effectActivate(CommandSourceStack source, boolean rainbowTitle) {
        if (checkBanned(source)) return -1;

        WildcardManager.showDots();
        TaskScheduler.scheduleTask(90, () -> {
            if (rainbowTitle) {
                WildcardManager.showRainbowCryptTitle(ModifiableText.WILDLIFE_WILDCARD_ACTIVATE_ALL_TITLE.getString());
            }
            else {
                WildcardManager.showCryptTitle(ModifiableText.WILDLIFE_WILDCARD_ACTIVATE_CRYPT_TITLE.get());
            }
        });

        return 1;
    }

    public int effectMakeItWild(CommandSourceStack source) {
        if (checkBanned(source)) return -1;

        Callback.showEndingTitles();

        return 1;
    }
    public int gravitySwapFlip(CommandSourceStack source) {
        GravitySwap wildcard = GravitySwap.getInstance();
        if (wildcard == null) {
            source.sendFailure(Component.literal("Gravity swap not working?"));
            return 0;
        }
 
        // Returns an error message, or null if it worked.
        String error = wildcard.triggerFlip();
        if (error != null) {
            source.sendFailure(Component.literal(error));
            return 0;
        }
 
        source.sendSuccess(() -> Component.literal("Gravity flip started."), true);
        return 1;
    }
 
    public int gravitySwapSkip(CommandSourceStack source, int minutes) {
        GravitySwap wildcard = GravitySwap.getInstance();
        if (wildcard == null) {
            source.sendFailure(Component.literal("Gravity swap isn't loaded."));
            return 0;
        }
 
        String error = wildcard.skipMinutes(minutes);
        if (error != null) {
            source.sendFailure(Component.literal(error));
            return 0;
        }
 
        source.sendSuccess(() -> Component.literal("Skipped " + minutes + " minutes."), true);
        return 1;
    }
 
    public int gravitySwapStatus(CommandSourceStack source) {
        GravitySwap wildcard = GravitySwap.getInstance();
        if (wildcard == null) {
            source.sendFailure(Component.literal("Gravity swap isn't loaded."));
            return 0;
        }
 
        source.sendSuccess(() -> Component.literal(wildcard.statusText()), false);
        return 1;
    }
 
    public int mobSwapTrigger(CommandSourceStack source) {
        if (checkBanned(source)) return -1;

        if (!WildcardManager.isActiveWildcard(Wildcards.MOB_SWAP)) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_MOBSWAP_INACTIVE.get());
            return -1;
        }

        sendCommandFeedback(source, ModifiableText.WILDLIFE_MOBSWAP_SWAP_MANUAL.get());

        if (WildcardManager.activeWildcards.get(Wildcards.MOB_SWAP) instanceof MobSwap mobSwapWildcard) {
            mobSwapWildcard.mobSwap();
        }

        return 1;
    }

    public int randomizeFood(CommandSourceStack source) {
        if (checkBanned(source)) return -1;

        if (!WildcardManager.isActiveWildcard(Wildcards.HUNGER)) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_HUNGER_INACTIVE.get());
            return -1;
        }

        sendCommandFeedback(source, ModifiableText.WILDLIFE_HUNGER_RANDOMIZE_MANUAL.get());

        if (WildcardManager.activeWildcards.get(Wildcards.HUNGER) instanceof Hunger hungerWildcard) {
            hungerWildcard.newFoodRules();
        }

        return 1;
    }

    public int requestSnailName(CommandSourceStack source, String name) {
        if (checkBanned(source)) return -1;
        ServerPlayer player = source.getPlayer();
        if (player == null) return -1;

        PlayerUtils.broadcastMessageToAdmins(ModifiableText.WILDLIFE_SNAIL_NAME_REQUEST.get(player, name));
        Component adminText = ModifiableText.WILDLIFE_SNAIL_NAME_REQUEST_PROMPT.get(ActionText.hereTextRunCommand("Click to apply snail name", TextUtils.formatString("/snail names set {} {}", player, name)));
        PlayerUtils.broadcastMessageToAdmins(adminText);
        return 1;
    }

    public int snailTexturesReload(CommandSourceStack source) {
        if (checkBanned(source)) return -1;
        ServerPlayer player = source.getPlayer();
        if (player == null) return -1;

        sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_RELOAD.get());
        SnailSkins.sendTextures();
        Snails.reloadSnails();

        return 1;
    }

    public int getSnailTexturesInfo(CommandSourceStack source) {
        if (checkBanned(source)) return -1;
        ServerPlayer player = source.getPlayer();
        if (player == null) return -1;

        sendCommandFeedbackQuiet(source, ModifiableText.WILDLIFE_SNAIL_TEXTURE_INFO.get(ActionText.hereTextOpenURL("https://mat0u5.github.io/LifeSeries-docs/config/wild-life-snails")));

        return 1;
    }

    public int getSnailPresetsInfo(CommandSourceStack source) {
        if (checkBanned(source)) return -1;
        ServerPlayer player = source.getPlayer();
        if (player == null) return -1;

        sendCommandFeedbackQuiet(source, ModifiableText.WILDLIFE_SNAIL_TEXTURE_PRESET_INFO.get(ActionText.hereTextOpenURL("https://mat0u5.github.io/LifeSeries-docs/commands/detailed/snail.html#snail-textures-preset")));

        return 1;
    }

    public int getSnailTextures(CommandSourceStack source, boolean containBuiltin) {
        if (checkBanned(source)) return -1;
        List<String> textures = SnailSkins.getAllSkins(containBuiltin);
        if (textures.isEmpty()) {
            sendCommandFeedbackQuiet(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_NONE.get());
            return -1;
        }
        sendCommandFeedbackQuiet(source, ModifiableText.WILDLIFE_SNAIL_TEXTURES_LIST.get(textures));
        return 1;
    }

    public int chooseWildcard(CommandSourceStack source) {
        if (checkBanned(source)) return -1;
        if (source.getPlayer() == null) return -1;
        if (!LifeSeriesNetworkHandlerServer.wasHandshakeSuccessful(source.getPlayer())) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_WILDCARD_GUI_ERROR.get());
            return -1;
        }

        sendCommandFeedback(source, ModifiableText.WILDLIFE_WILDCARD_GUI_OPEN.get());
        SimplePackets.SELECT_WILDCARDS.sendToClient(source.getPlayer());
        return 1;
    }

    public List<String> suggestionsDeactivateWildcard() {
        List<String> allWildcards = Wildcards.getActiveWildcardsStr();
        allWildcards.add("*");
        return allWildcards;
    }

    public List<String> suggestionsActivateWildcard() {
        List<String> allWildcards = Wildcards.getInactiveWildcardsStr();
        allWildcards.remove("empty");
        allWildcards.add("*");
        return allWildcards;
    }

    public int assignSuperpower(CommandSourceStack source, Collection<ServerPlayer> targets, String name) {
        if (checkBanned(source)) return -1;
        if (targets == null || targets.isEmpty()) return -1;

        if (name == null) {
            for (ServerPlayer player : targets) {
                SuperpowersWildcard.preAssignedSuperpowers.remove(player.getUUID());
            }
            if (targets.size() == 1) {
                sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_ASSIGN_RESET_SINGLE.get(targets.iterator().next()));
            }
            else {
                sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_ASSIGN_RESET_MULTIPLE.get(targets.size()));
            }
            return 1;
        }

        if (!Superpowers.getImplementedStr().contains(name)) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_SUPERPOWER_INVALID.get());
            return -1;
        }
        Superpowers superpower = Superpowers.fromString(name);
        if (superpower == Superpowers.NULL) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_SUPERPOWER_INVALID.get());
            return -1;
        }

        for (ServerPlayer player : targets) {
            SuperpowersWildcard.preAssignedSuperpowers.put(player.getUUID(), superpower);
        }

        if (targets.size() == 1) {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_ASSIGN_SINGLE.get(targets.iterator().next(), name));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_ASSIGN_MULTIPLE.get(targets.size(), name));
        }
        return 1;
    }

    public int setSuperpowerCooldown(CommandSourceStack source, Collection<ServerPlayer> targets, Integer cooldown) {
        if (checkBanned(source)) return -1;
        boolean setAny = false;
        for (ServerPlayer player : targets) {
            Superpower superpower = SuperpowersWildcard.getSuperpowerInstance(player);
            if (superpower == null) {
                continue;
            }

            setAny = true;
            if (cooldown != null) {
                superpower.cooldown(cooldown*1000);
            }
            else {
                if (superpower instanceof ToggleableSuperpower togglePower) {
                    superpower.cooldown(Math.max(togglePower.activateCooldownMillis(), togglePower.deactivateCooldownMillis()));
                }
                else {
                    superpower.cooldown(superpower.getCooldownMillis());
                }
            }
            superpower.sendCooldownPacket();
            superpower.sendShowCooldownPacket();
        }
        if (!setAny) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_SUPERPOWER_INACTIVE_OTHER_ALL.get());
            return -1;
        }
        if (cooldown == null) {
            if (targets.size() == 1) {
                sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_COOLDOWN_RESET_SINGLE.get(targets.iterator().next()));
            }
            else {
                sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_COOLDOWN_RESET_MULTIPLE.get(targets.size()));
            }
        }
        else {
            if (targets.size() == 1) {
                sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_COOLDOWN_SET_SINGLE.get(targets.iterator().next(), cooldown));
            }
            else {
                sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_COOLDOWN_SET_MULTIPLE.get(targets.size(), cooldown));
            }
        }
        return 1;
    }
    public int getSuperpowerCooldown(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;
        for (ServerPlayer player : targets) {
            Superpower superpower = SuperpowersWildcard.getSuperpowerInstance(player);
            if (superpower == null) {
                sendCommandFailure(source, ModifiableText.WILDLIFE_SUPERPOWER_INACTIVE_OTHER.get(player));
                continue;
            }
            long cooldownSeconds = Math.max(0, (superpower.cooldown - System.currentTimeMillis())) / 1000;
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_COOLDOWN_GET.get(player, cooldownSeconds));
        }
        return 1;
    }

    public int setRandomSuperpowers(CommandSourceStack source) {
        if (checkBanned(source)) return -1;
        SuperpowersWildcard.rollRandomSuperpowers();
        sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_RANDOMIZE.get());
        return 1;
    }

    public int triggerSuperpower(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;
        if (targets.size() == 1) {
            ServerPlayer player = targets.iterator().next();
            Superpower.KeyPressResult result = SuperpowersWildcard.pressedSuperpowerKey(player);
            if (result == Superpower.KeyPressResult.MISSING) sendCommandFailure(source, ModifiableText.WILDLIFE_SUPERPOWER_TRIGGER_RESPONSE_MISSING.get(player));
            else if (result == Superpower.KeyPressResult.DEAD) sendCommandFailure(source, ModifiableText.WILDLIFE_SUPERPOWER_TRIGGER_RESPONSE_DEAD.get(player));
            else if (result == Superpower.KeyPressResult.COOLDOWN) sendCommandFailure(source, ModifiableText.WILDLIFE_SUPERPOWER_TRIGGER_RESPONSE_COOLDOWN.get(player));
            else if (result == Superpower.KeyPressResult.ACTIVATED) sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_TRIGGER_RESPONSE_ACTIVATED.get(player));
            else if (result == Superpower.KeyPressResult.DEACTIVATED) sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_TRIGGER_RESPONSE_DEACTIVATED.get(player));
        }
        else {
            for (ServerPlayer player : targets) {
                SuperpowersWildcard.pressedSuperpowerKey(player);
            }
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_TRIGGER_MULTIPLE.get(targets.size()));
        }
        return 1;
    }

    public int setRandomSuperpowers(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;
        SuperpowersWildcard.rollRandomSuperpowers(new ArrayList<>(targets));
        if (targets.size() == 1) {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_RANDOMIZE_SINGLE.get(targets.iterator().next()));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_RANDOMIZE_MULTIPLE.get(targets.size()));
        }
        return 1;
    }

    public int resetSuperpowers(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;
        if (targets == null || targets.isEmpty()) return -1;

        for (ServerPlayer player : targets) {
            SuperpowersWildcard.resetSuperpower(player);
        }

        if (targets.size() == 1) {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_DEACTIVATE_SINGLE.get(targets.iterator().next()));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_DEACTIVATE_MULTIPLE.get(targets.size()));
        }
        return 1;
    }

    public int getSuperpower(CommandSourceStack source, ServerPlayer player) {
        if (checkBanned(source)) return -1;
        Superpowers superpower = SuperpowersWildcard.getSuperpower(player);
        sendCommandFeedbackQuiet(source, ModifiableText.WILDLIFE_SUPERPOWER_GET.get(player, superpower.getString()));
        return 1;
    }

    public int setSuperpower(CommandSourceStack source, Collection<ServerPlayer> targets, String name) {
        if (checkBanned(source)) return -1;
        if (targets == null || targets.isEmpty()) return -1;

        if (!Superpowers.getImplementedStr().contains(name)) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_SUPERPOWER_INVALID.get());
            return -1;
        }

        Superpowers superpower = Superpowers.fromString(name);
        if (superpower == Superpowers.NULL) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_SUPERPOWER_INVALID.get());
            return -1;
        }

        for (ServerPlayer player : targets) {
            SuperpowersWildcard.setSuperpower(player, superpower);
        }
        if (targets.size() == 1) {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_SET_SINGLE.get(targets.iterator().next(), name));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SUPERPOWER_SET_MULTIPLE.get(name, targets.size()));
        }
        return 1;
    }

    public int setSnailName(CommandSourceStack source, ServerPlayer player, String name) {
        if (checkBanned(source)) return -1;
        Snails.setSnailName(player, name);
        sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_NAME_SET.get(player, name));
        return 1;
    }

    public int resetSnailName(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;
        if (targets == null || targets.isEmpty()) return -1;

        for (ServerPlayer player : targets) {
            Snails.resetSnailName(player);
        }

        if (targets.size() == 1) {
            ServerPlayer player = targets.iterator().next();
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_NAME_RESET_SINGLE.get(player, ModifiableText.WILDLIFE_SNAIL_DEFAULT_NAME.getString(player)));
        }
        else {
            sendCommandFeedback(source, ModifiableText.WILDLIFE_SNAIL_NAME_RESET_MULTIPLE.get(targets.size()));
        }

        return 1;
    }

    public int getSnailNames(CommandSourceStack source, Collection<ServerPlayer> targets) {
        if (checkBanned(source)) return -1;
        if (targets == null || targets.isEmpty()) return -1;

        if (targets.size() == 1) {
            ServerPlayer player = targets.iterator().next();
            sendCommandFeedbackQuiet(source, ModifiableText.WILDLIFE_SNAIL_NAME_GET.get(player, Snails.getSnailName(player)));
        }
        else {
            for (ServerPlayer player : targets) {
                sendCommandFeedbackQuiet(source, ModifiableText.WILDLIFE_SNAIL_NAME_GET.get(player, Snails.getSnailName(player)));
            }
        }
        return 1;
    }

    public int deactivateWildcard(CommandSourceStack source, String wildcardName) {
        if (checkBanned(source)) return -1;
        if (wildcardName.equalsIgnoreCase("*")) {
            WildcardManager.onSessionEnd();
            sendCommandFeedback(source, ModifiableText.WILDLIFE_WILDCARD_DEACTIVATE_ALL.get());
            return 1;
        }
        Wildcards wildcard = Wildcards.getFromString(wildcardName);
        if (wildcard == Wildcards.NULL) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_WILDCARD_INVALID.get());
            return -1;
        }
        if (!WildcardManager.isActiveWildcard(wildcard)) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_WILDCARD_INVALID.get());
            return -1;
        }
        WildcardManager.fadedWildcard();
        Wildcard wildcardInstance = WildcardManager.activeWildcards.get(wildcard);
        wildcardInstance.deactivate();
        WildcardManager.activeWildcards.remove(wildcard);

        sendCommandFeedback(source, ModifiableText.WILDLIFE_WILDCARD_DEACTIVATE.get(wildcardName));
        LifeSeriesNetworkHandlerServer.sendUpdatePackets();
        return 1;
    }

    public int activateWildcard(CommandSourceStack source, String wildcardName) {
        if (checkBanned(source)) return -1;
        int delay = WildcardManager.INSTANTLY_ACTIVATE_WILDCARDS.get() ? 0 : 90;
        if (wildcardName.equalsIgnoreCase("*")) {
            List<Wildcards> inactiveWildcards = Wildcards.getInactiveWildcards();
            for (Wildcards wildcard : inactiveWildcards) {
                if (wildcard == Wildcards.CALLBACK) continue;
                Wildcard wildcardInstance = wildcard.getInstance();
                if (wildcardInstance == null) continue;
                WildcardManager.activeWildcards.put(wildcard, wildcardInstance);
            }

            if (!WildcardManager.INSTANTLY_ACTIVATE_WILDCARDS.get()) WildcardManager.showDots();
            TaskScheduler.scheduleTask(delay, () -> {
                for (Wildcard wildcard : WildcardManager.activeWildcards.values()) {
                    if (wildcard.active) continue;
                    wildcard.activate();
                }
                WildcardManager.showRainbowCryptTitle(ModifiableText.WILDLIFE_WILDCARD_ACTIVATE_ALL_TITLE.getString());
            });
            LifeSeriesNetworkHandlerServer.sendUpdatePackets();

            sendCommandFeedback(source, ModifiableText.WILDLIFE_WILDCARD_ACTIVATE_ALL.get());
            return 1;
        }
        Wildcards wildcard = Wildcards.getFromString(wildcardName);
        if (wildcard == Wildcards.NULL) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_WILDCARD_INVALID.get());
            return -1;
        }
        if (WildcardManager.isActiveWildcard(wildcard)) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_WILDCARD_ACTIVATE_ERROR.get());
            return -1;
        }
        Wildcard actualWildcard = wildcard.getInstance();
        if (actualWildcard == null) {
            sendCommandFailure(source, ModifiableText.WILDLIFE_WILDCARD_IMPLEMENT_ERROR.get());
            return -1;
        }
        if (WildcardManager.INSTANTLY_ACTIVATE_WILDCARDS.get()) {
            WildcardManager.activeWildcards.put(wildcard, actualWildcard);
        }
        else {
            TaskScheduler.scheduleTask(delay-1, () -> WildcardManager.activeWildcards.put(wildcard, actualWildcard));
        }
        WildcardManager.activateWildcards();

        sendCommandFeedback(source, ModifiableText.WILDLIFE_WILDCARD_ACTIVATE.get(wildcardName));
        return 1;
    }


    private static Identifier parseAttributeSwapItemId(String input) {
        if (input == null || !input.contains(":")) return null;
        return Identifier.tryParse(input.trim());
    }

    private int inspectAttributeSwapItem(CommandSourceStack source, Identifier itemIdInput) {
        if (checkBanned(source)) return -1;
        if (!AttributeSwap.isEnabled()) {
            sendCommandFailure(source, Component.literal("Attribute Swap is not active."));
            return -1;
        }

        Identifier itemId = itemIdInput;
        if (itemId == null) {
            ServerPlayer player = source.getPlayer();
            if (player == null) {
                sendCommandFailure(source, Component.literal("Hold an item in your main hand, or provide a namespaced item ID."));
                return -1;
            }
            ItemStack held = player.getMainHandItem();
            if (held.isEmpty()) {
                sendCommandFailure(source, Component.literal("You are not holding an item in your main hand."));
                return -1;
            }
            itemId = BuiltInRegistries.ITEM.getKey(held.getItem());
        }
        if (itemId == null) {
            sendCommandFailure(source, Component.literal("That is not a valid item registry ID."));
            return -1;
        }

        AttributeSwapProfileRegistry.ItemProfile original = AttributeSwapProfileRegistry.getProfile(itemId);
        AttributeSwapProfileRegistry.ItemProfile assigned = AttributeSwapShuffleManager.getAssignedProfile(itemId);
        if (original == null || assigned == null) {
            sendCommandFailure(source, Component.literal("That item is not part of the Attribute Swap item pool: " + itemId));
            return -1;
        }

        sendCommandFeedbackQuiet(source, Component.literal("Attribute Swap inspection — " + itemId));
        sendCommandFeedbackQuiet(source, Component.literal("Original profile: " + formatAttributeSwapProfile(original)));
        sendCommandFeedbackQuiet(source, Component.literal("Assigned profile: " + formatAttributeSwapProfile(assigned)));
        sendCommandFeedbackQuiet(source, Component.literal("Player tooltip reveal: " + (AttributeSwap.areAttributesRevealed() ? "visible" : "hidden")));
        return 1;
    }

    private int inspectAttributeSwapReceived(CommandSourceStack source, Identifier sourceId) {
        if (checkBanned(source)) return -1;
        if (!AttributeSwap.isEnabled()) {
            sendCommandFailure(source, Component.literal("Attribute Swap is not active."));
            return -1;
        }
        if (sourceId == null || AttributeSwapProfileRegistry.getProfile(sourceId) == null) {
            sendCommandFailure(source, Component.literal("That item is not in the Attribute Swap profile registry: " + sourceId));
            return -1;
        }

        List<String> targets = new ArrayList<>();
        for (var assignment : AttributeSwapShuffleManager.getAllAssignments().entrySet()) {
            if (assignment.getValue().id().equals(sourceId)) {
                targets.add(assignment.getKey().toString());
            }
        }
        targets.sort(String::compareTo);
        sendCommandFeedbackQuiet(source, Component.literal("Items currently assigned the " + sourceId + " profile:"));
        if (targets.isEmpty()) {
            sendCommandFeedbackQuiet(source, Component.literal("None."));
        } else {
            sendCommandFeedbackQuiet(source, Component.literal(String.join(", ", targets)));
        }
        return 1;
    }

    private static String formatAttributeSwapProfile(AttributeSwapProfileRegistry.ItemProfile profile) {
        String slot = profile.equippable() == null ? "none" : profile.equippable().slot().toString();
        String armor = profile.armorModifiers() == null ? "none" : profile.armorModifiers().toString();
        String tool = profile.tool() == null ? "none" : profile.tool().toString();
        return "source=" + profile.id()
                + ", category=" + profile.category()
                + ", maxDurability=" + profile.maxDurability()
                + ", equipmentSlot=" + slot
                + ", armorModifiers=" + armor
                + ", tool=" + tool
                + ", glider=" + profile.glider()
                + ", blocking=" + (profile.blocking() != null)
                + ", turtleWaterBreathing=" + profile.turtleHelmetWaterBreathing()
                + ", deathProtection=" + (profile.deathProtection() != null);
    }

    public int listWildcards(CommandSourceStack source) {
        if (checkBanned(source)) return -1;
        sendCommandFeedbackQuiet(source, ModifiableText.WILDLIFE_WILDCARD_AVAILABLE.get(Wildcards.getWildcardsStr()));
        return 1;
    }

    public int listActiveWildcards(CommandSourceStack source) {
        if (checkBanned(source)) return -1;
        if (Wildcards.getActiveWildcardsStr().isEmpty()) {
            sendCommandFeedbackQuiet(source, ModifiableText.WILDLIFE_WILDCARD_ACTIVATED_NONE.get());
            return 1;
        }
        sendCommandFeedbackQuiet(source, ModifiableText.WILDLIFE_WILDCARD_ACTIVATED.get(Wildcards.getActiveWildcardsStr()));
        return 1;
    }
}
