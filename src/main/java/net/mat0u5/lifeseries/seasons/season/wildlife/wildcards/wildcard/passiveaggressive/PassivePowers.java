package net.mat0u5.lifeseries.seasons.season.wildlife.wildcards.wildcard.passiveaggressive;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;

import java.util.HashMap;
import java.util.Map;

public final class PassivePowers {
    private static final Map<EntityType<?>, MobPower> POWERS = new HashMap<>();

    static {
        add(EntityTypes.COW, new ChargePower(1.3, 4.0F, 1.6, 60, 0.75));
        add(EntityTypes.MOOSHROOM, new ChargePower(1.3, 3.0F, 1.2, 60, 0.7)
                .with(() -> new MobEffectInstance(MobEffects.NAUSEA, 120, 0)));
        add(EntityTypes.SHEEP, new SleepPower());
        add(EntityTypes.DONKEY, new KickPower(3.0F, 1.5, 0.0, SoundEvents.DONKEY_ANGRY));
        add(EntityTypes.MULE, new KickPower(2.0F, 0.4, 0.8, SoundEvents.MULE_ANGRY));
        add(EntityTypes.CAT, new CatPower(1.4, 2.0F, 0.3, 40, 14, 5.0));
        add(EntityTypes.OCELOT, new OcelotPower());
        add(EntityTypes.PARROT, new ParrotPower());
        add(EntityTypes.BAT, new BatPower()
                .with(() -> new MobEffectInstance(MobEffects.BLINDNESS, 110, 0)));
        add(EntityTypes.FROG, new TonguePower());
        add(EntityTypes.AXOLOTL, new AmbushPower());
        add(EntityTypes.TURTLE, new TurtlePower()
                .with(() -> new MobEffectInstance(MobEffects.SLOWNESS, 80, 1)));
        add(EntityTypes.ARMADILLO, new RollPower());
        add(EntityTypes.SNIFFER, new StompPower());
        add(EntityTypes.COPPER_GOLEM, new ZapPower());
        add(EntityTypes.SQUID, new InkPower(false)
                .with(() -> new MobEffectInstance(MobEffects.BLINDNESS, 80, 0)));
        add(EntityTypes.GLOW_SQUID, new InkPower(true)
                .with(() -> new MobEffectInstance(MobEffects.BLINDNESS, 80, 0),
                        () -> new MobEffectInstance(MobEffects.GLOWING, 200, 0)));
        add(EntityTypes.COD, new MeleePower(1.5, 1.0F, 0.1, 20));
        add(EntityTypes.SALMON, new SalmonPower());
        add(EntityTypes.TROPICAL_FISH, new MeleePower(1.5, 1.0F, 0.0, 30)
                .with(() -> new MobEffectInstance(MobEffects.POISON, 80, 0)));
        add(EntityTypes.TADPOLE, new MeleePower(1.4, 1.0F, 0.0, 30));
        add(EntityTypes.SULFUR_CUBE, new CubePower());
        add(EntityTypes.CHICKEN, new ChickenPower());
        add(EntityTypes.VILLAGER, new VillagerPower());
        add(EntityTypes.WANDERING_TRADER, new TraderPower());
        add(EntityTypes.SNOW_GOLEM, new SnowGolemPower());
        add(EntityTypes.HAPPY_GHAST, new GhastPower());
        add(EntityTypes.STRIDER, new StriderPower());
        add(EntityTypes.FOX, new FoxPower());
        add(EntityTypes.ALLAY, new AllayPower());
        add(EntityTypes.PANDA, new PandaPower());
        add(EntityTypes.NAUTILUS, new DashPower());
        add(EntityTypes.ZOMBIE_NAUTILUS, new DashPower());
        add(EntityTypes.GOAT, new FollowPower(1.2, 1.3, SoundEvents.GOAT_AMBIENT));
        add(EntityTypes.PUFFERFISH, new FollowPower(1.6, 0.5, null));
        add(EntityTypes.PIG, new PigPower());
        add(EntityTypes.HORSE, new RunawayPower());
        add(EntityTypes.SKELETON_HORSE, new CavePower(SoundEvents.SKELETON_HORSE_AMBIENT));
        add(EntityTypes.ZOMBIE_HORSE, new SummitPower(SoundEvents.ZOMBIE_HORSE_ANGRY));
        add(EntityTypes.CAMEL, new CamelPower());
        add(EntityTypes.CAMEL_HUSK, new CamelPower());
        add(EntityTypes.RABBIT, new RabbitPower());
    }

    private PassivePowers() {
    }

    private static void add(EntityType<?> type, MobPower power) {
        POWERS.put(type, power);
    }

    static MobPower get(Mob mob) {
        return POWERS.get(mob.getType());
    }
}
