package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

import java.util.Set;

public final class CalmedMobs {
    private static final Set<EntityType<?>> TYPES = Set.of(
            EntityTypes.BLAZE, EntityTypes.BOGGED, EntityTypes.BREEZE, EntityTypes.CREAKING,
            EntityTypes.CREEPER, EntityTypes.DROWNED, EntityTypes.ELDER_GUARDIAN, EntityTypes.ENDER_DRAGON,
            EntityTypes.ENDERMITE, EntityTypes.EVOKER, EntityTypes.FROSTBITE, EntityTypes.GHAST,
            EntityTypes.GUARDIAN, EntityTypes.HOGLIN, EntityTypes.HUSK, EntityTypes.MAGMA_CUBE,
            EntityTypes.PARCHED, EntityTypes.PHANTOM, EntityTypes.PIGLIN_BRUTE, EntityTypes.PILLAGER,
            EntityTypes.RAVAGER, EntityTypes.SHULKER, EntityTypes.SILVERFISH, EntityTypes.SKELETON,
            EntityTypes.SLIME, EntityTypes.STRAY, EntityTypes.VEX, EntityTypes.VINDICATOR,
            EntityTypes.WARDEN, EntityTypes.WITCH, EntityTypes.WITHER, EntityTypes.WITHER_SKELETON,
            EntityTypes.ZOGLIN, EntityTypes.ZOMBIE, EntityTypes.ZOMBIE_VILLAGER
    );

    private CalmedMobs() {
    }

    public static boolean contains(Entity entity) {
        return TYPES.contains(entity.getType());
    }
}
