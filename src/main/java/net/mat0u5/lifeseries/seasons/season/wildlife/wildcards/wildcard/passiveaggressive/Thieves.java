package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

public final class Thieves {
    private static final String TAG = "lifeseries_thief";
    private static final String BURIED = "lifeseries_buried";

    private Thieves() {
    }

    public static boolean isThief(Entity entity) {
        return entity.entityTags().contains(TAG);
    }

    static void take(Mob mob, ServerPlayer player, int slot) {
        ItemStack loot = player.getInventory().getItem(slot);
        if (loot.isEmpty()) return;
        ItemStack held = mob.getMainHandItem();
        if (!held.isEmpty()) mob.spawnAtLocation((ServerLevel) mob.level(), held.copy());
        mob.setItemSlot(EquipmentSlot.MAINHAND, loot.copy());
        player.getInventory().setItem(slot, ItemStack.EMPTY);
        mob.setGuaranteedDrop(EquipmentSlot.MAINHAND);
        mob.setPersistenceRequired();
        mob.addTag(TAG);
    }

    public static void drop(Mob mob) {
        if (!isThief(mob)) return;
        ItemStack loot = mob.getMainHandItem().copy();
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        mob.setDropChance(EquipmentSlot.MAINHAND, 0.085F);
        mob.removeTag(TAG);
        if (loot.isEmpty()) return;
        ServerLevel level = (ServerLevel) mob.level();
        ItemEntity item = new ItemEntity(level, mob.getX(), mob.getY() + 0.3, mob.getZ(), loot);
        item.setUnlimitedLifetime();
        item.setGlowingTag(true);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, mob.getX(), mob.getY() + 0.5, mob.getZ(), 8,
                0.3, 0.3, 0.3, 0.0);
    }

    static void bury(Mob mob, BlockPos ground) {
        ItemStack loot = mob.getMainHandItem().copy();
        mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        mob.setDropChance(EquipmentSlot.MAINHAND, 0.085F);
        mob.removeTag(TAG);
        if (loot.isEmpty()) return;
        ServerLevel level = (ServerLevel) mob.level();
        ItemEntity item = new ItemEntity(level, ground.getX() + 0.5, ground.getY() + 0.35, ground.getZ() + 0.5, loot);
        item.setDeltaMovement(Vec3.ZERO);
        item.setUnlimitedLifetime();
        item.setNeverPickUp();
        item.setNoGravity(true);
        item.setGlowingTag(true);
        item.addTag(BURIED);
        level.addFreshEntity(item);
    }

    public static boolean stayBuried(ItemEntity item) {
        if (!item.entityTags().contains(BURIED)) return false;
        BlockPos pos = item.blockPosition();
        if (item.level().getBlockState(pos).isCollisionShapeFullBlock(item.level(), pos)) return true;
        item.removeTag(BURIED);
        item.setNoGravity(false);
        item.setDefaultPickUpDelay();
        return false;
    }

    static boolean wasHitBy(Mob mob, ServerPlayer player) {
        return mob.hurtTime > 0 && mob.getLastHurtByMob() == player;
    }
}
