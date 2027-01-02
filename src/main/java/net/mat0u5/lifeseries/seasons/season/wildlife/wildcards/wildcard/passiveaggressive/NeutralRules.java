package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.polarbear.PolarBear;

public final class NeutralRules {
    private NeutralRules() {
    }

    public static Boolean canAttack(Mob mob, LivingEntity target) {
        if (CalmedMobs.contains(mob)) return false;
        if (mob.getType() == EntityTypes.SPIDER || mob.getType() == EntityTypes.CAVE_SPIDER) {
            return isLit(mob) ? null : false;
        }
        if (!(target instanceof ServerPlayer player)) return null;
        if (mob.getType() == EntityTypes.ENDERMAN) return false;
        if (mob.getType() == EntityTypes.GOAT || mob.getType() == EntityTypes.ZOMBIFIED_PIGLIN) return false;
        if (mob.getType() == EntityTypes.PIGLIN && !wearsGold(player)) return false;
        if (mob instanceof PolarBear bear && (bear.isBaby() || hasCubNearby(bear))) return false;
        return null;
    }

    static boolean isLit(Mob mob) {
        return mob.getLightLevelDependentMagicValue() >= 0.5F;
    }

    static boolean hasCubNearby(PolarBear bear) {
        return !bear.level().getEntitiesOfClass(PolarBear.class, bear.getBoundingBox().inflate(8.0, 4.0, 8.0),
                PolarBear::isBaby).isEmpty();
    }

    private static boolean wearsGold(ServerPlayer player) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST,
                EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (player.getItemBySlot(slot).is(ItemTags.PIGLIN_SAFE_ARMOR)) return true;
        }
        return false;
    }
}
