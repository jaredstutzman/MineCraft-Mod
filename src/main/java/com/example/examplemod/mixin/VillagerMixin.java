package com.example.examplemod.mixin;

import com.example.examplemod.path.SafeGroundPathNavigation;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
public abstract class VillagerMixin {

    @Inject(method = "createNavigation", at = @At("HEAD"), cancellable = true)
    private void examplemod$createNavigation(Level level, CallbackInfoReturnable<PathNavigation> cir) {
        Mob self = (Mob) (Object) this;

        if (self instanceof Villager villager) {
            cir.setReturnValue(new SafeGroundPathNavigation(villager, level));
        }
    }
}