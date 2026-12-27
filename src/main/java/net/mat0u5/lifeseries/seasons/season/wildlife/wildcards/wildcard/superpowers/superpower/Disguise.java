package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.superpower;

import net.mat0u5.lifeseries.config.modifiable.ModifiableSound;
import net.mat0u5.lifeseries.config.modifiable.ModifiableText;
import net.mat0u5.lifeseries.network.LifeSeriesNetworkHandlerServer;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.Superpowers;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.ToggleableSuperpower;
import net.mat0u5.lifeseries.utils.interfaces.IPlayer;
import net.mat0u5.matlib.utils.other.TextUtils;
import net.mat0u5.lifeseries.utils.player.PlayerUtils;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.mat0u5.lifeseries.registries.MobRegistry;
import net.mat0u5.lifeseries.seasons.season.wildlife.morph.MorphManager;
import net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.superpowers.SuperpowersWildcard;
import net.mat0u5.matlib.utils.world.LevelUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import java.util.List;

//? if <= 26.1 {
/*import net.minecraft.world.entity.EntityType;
*///?} else {
import net.minecraft.world.entity.EntityTypes;
//?}

//? if >= 1.21.9 {
import net.mat0u5.lifeseries.mixin.MannequinAccessor;
import net.minecraft.world.entity.decoration.Mannequin;
//?}

public class Disguise extends ToggleableSuperpower {
    private String copiedPlayerName = "";
    private String copiedPlayerUUID = "";
    private boolean animalForm = false;

    private final List<EntityType<?>> defaultRandom = List.of(EntityTypes.COW, EntityTypes.SHEEP, EntityTypes.CHICKEN, EntityTypes.PIG);
    private final List<EntityType<?>> bannedEntities = List.of(
            MobRegistry.SNAIL, MobRegistry.TRIVIA_BOT,
            EntityTypes.PLAYER, EntityTypes.ENDER_DRAGON, EntityTypes.WITHER, EntityTypes.ARMOR_STAND,
            EntityTypes.AXOLOTL, EntityTypes.DOLPHIN
            //? if >= 26.3
            , EntityTypes.CUSHION
    );

    public Disguise(ServerPlayer player) {
        super(player);
    }

    @Override
    public Superpowers getSuperpower() {
        return Superpowers.DISGUISE;
    }

    @Override
    public int deactivateCooldownMillis() {
        return animalForm ? AnimalDisguise.COOLDOWN_MILLIS : PlayerDisguise.COOLDOWN_MILLIS;
    }

    @Override
    public void activate() {
        ServerPlayer player = getPlayer();
        if (player == null) return;
        Entity lookingAt = PlayerUtils.getEntityLookingAt(player, 50);
        if (lookingAt != null)  {
            //? if >= 1.21.9 {
            if (lookingAt instanceof Mannequin mannequin && mannequin instanceof MannequinAccessor mannequinAccessor && mannequin.tickCount < 0) {
                ServerPlayer lookingAtPlayer = PlayerUtils.getPlayer(mannequinAccessor.ls$getMannequinProfile().partialProfile().id());
                if (lookingAtPlayer != null) {
                    lookingAt = lookingAtPlayer;
                }
            }
            //?}
            if (lookingAt instanceof ServerPlayer lookingAtPlayer) {
                lookingAtPlayer = PlayerUtils.getPlayerOrProjection(lookingAtPlayer);
                if (!PlayerUtils.isFakePlayer(lookingAtPlayer)) {
                    copiedPlayerUUID = lookingAtPlayer.getStringUUID();
                    copiedPlayerName = TextUtils.textToLegacyString(lookingAtPlayer.getDisplayName());
                    ModifiableSound.WILDLIFE_SUPERPOWERS_PLAYERDISGUISE_COPY.play(player, 0.3f, 1);
                    PlayerUtils.displayMessageToPlayer(player, ModifiableText.WILDLIFE_POWER_PLAYERDISGUISE.get(lookingAtPlayer), 65);
                    return;
                }
            }
        }

        // Looking at a mob turns you into it
        if (lookingAt instanceof LivingEntity && !(lookingAt instanceof Player) && !bannedEntities.contains(lookingAt.getType())) {
            becomeAnimal(player, lookingAt.getType());
            return;
        }

        // Looking at nothing uses the copied player, or a random animal if none is copied
        if (copiedPlayerName.isEmpty() || copiedPlayerUUID.isEmpty()) {
            EntityType<?> morph = defaultRandom.get(player.getRandom().nextInt(defaultRandom.size()));
            if (SuperpowersWildcard.isFinale()) spawnMobs(player, morph);
            becomeAnimal(player, morph);
            return;
        }
        animalForm = false;

        ServerLevel playerLevel = ((IPlayer) player).ls$getServerLevel();
        ModifiableSound.WILDLIFE_SUPERPOWERS_PLAYERDISGUISE_START.playFromWorld(playerLevel, player.getX(), player.getY(), player.getZ(), SoundSource.MASTER, 1, 1);
        Vec3 playerPos = player.position();
        playerLevel.sendParticles(
                ParticleTypes.EXPLOSION,
                playerPos.x(), playerPos.y(), playerPos.z(),
                2, 0, 0, 0, 0
        );
        super.activate();
        sendDisguisePacket();
    }

    public void sendDisguisePacket() {
        if (!this.active || animalForm) return;
        if (copiedPlayerName.isEmpty() || copiedPlayerUUID.isEmpty()) return;
        ServerPlayer player = getPlayer();
        if (player == null) return;
        LifeSeriesNetworkHandlerServer.sendPlayerDisguise(player.getUUID().toString(), player.getName().getString(), copiedPlayerUUID, copiedPlayerName);
    }

    @Override
    public void deactivate() {
        super.deactivate();
        ServerPlayer player = getPlayer();
        if (player == null) return;
        if (animalForm) {
            animalForm = false;
            ModifiableSound.WILDLIFE_SUPERPOWERS_ANIMALDISGUISE_END.playFromWorld(((IPlayer) player).ls$getServerLevel(), player.getX(), player.getY(), player.getZ(), SoundSource.MASTER, 1, 1);
            MorphManager.resetMorph(player);
            return;
        }
        ServerLevel playerLevel = ((IPlayer) player).ls$getServerLevel();
        ModifiableSound.WILDLIFE_SUPERPOWERS_PLAYERDISGUISE_END.playFromWorld(playerLevel, player.getX(), player.getY(), player.getZ(), SoundSource.MASTER, 1, 1);
        Vec3 playerPos = player.position();
        playerLevel.sendParticles(
                ParticleTypes.EXPLOSION,
                playerPos.x(), playerPos.y(), playerPos.z(),
                2, 0, 0, 0, 0
        );
        LifeSeriesNetworkHandlerServer.sendPlayerDisguise(player.getUUID().toString(), player.getName().getString(), "", "");
    }

    public void onTakeDamage() {
        boolean cancels = animalForm ? AnimalDisguise.DAMAGE_CANCELS.get() : PlayerDisguise.DAMAGE_CANCELS.get();
        if (!active || !cancels) return;
        deactivate();
    }

    private void becomeAnimal(ServerPlayer player, EntityType<?> morph) {
        animalForm = true;
        super.activate();
        ModifiableSound.WILDLIFE_SUPERPOWERS_ANIMALDISGUISE_START.playFromWorld(((IPlayer) player).ls$getServerLevel(), player.getX(), player.getY(), player.getZ(), SoundSource.MASTER, 1, 1);
        MorphManager.setMorph(player, morph);
    }

    private void spawnMobs(ServerPlayer player, EntityType<?> morph) {
        ServerLevel level = ((IPlayer) player).ls$getServerLevel();
        for (int i = 0; i < 2; i++) {
            BlockPos spawnPos = LevelUtils.getCloseBlockPos(level, player.blockPosition(), 6, 3, true);
            LevelUtils.spawnEntity(morph, level, spawnPos);
        }
    }
}