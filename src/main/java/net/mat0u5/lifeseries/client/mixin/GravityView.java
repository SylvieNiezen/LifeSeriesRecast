package net.mat0u5.lifeseries.client;
 
//? if >= 26.1 {
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
 
public class GravityView {
 
    // True when this is the local player's own first person view and gravity is flipped.
    public static boolean isViewFlipped(Entity entity) {
        Minecraft minecraft = Minecraft.getInstance();
        if (entity == null || minecraft.player != entity) return false;
        if (!minecraft.options.getCameraType().isFirstPerson()) return false;
        if (!(entity instanceof LivingEntity living) || living.getAttributes() == null) return false;
 
        return living.getAttributeValue(Attributes.GRAVITY) < 0;
    }
}
//?}
 
