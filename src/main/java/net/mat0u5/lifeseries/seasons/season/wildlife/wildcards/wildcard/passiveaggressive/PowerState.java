package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public final class PowerState {
    ServerPlayer target;
    Path path;
    int nextPathTick;
    int cooldown;
    int windup;
    int dashTicks;
    int timer;
    Vec3 dashDirection = Vec3.ZERO;
    Vec3 anchor;
    ItemStack held;
    float heldChance;
    List<BlockPos> route;
    int step;
    Vec3 lastPos;
    int fleeTicks;
    int phase;
    int age;
    Vec3 goal;
}
