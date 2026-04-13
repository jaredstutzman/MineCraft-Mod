package com.example.examplemod.entity;

import com.example.examplemod.path.SafeGroundPathNavigation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.Level;

public class SmartVillager extends Villager {

    public SmartVillager(EntityType<? extends Villager> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new SafeGroundPathNavigation(this, level);
    }
}