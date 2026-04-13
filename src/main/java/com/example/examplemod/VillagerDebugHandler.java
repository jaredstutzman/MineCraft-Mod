package com.example.examplemod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.behavior.EntityTracker;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.WalkTarget;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.schedule.Activity;
import net.minecraft.world.phys.AABB;

import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Optional;
import java.util.Set;

@Mod.EventBusSubscriber(modid = "examplemod")
public class VillagerDebugHandler {

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (event.level.isClientSide()) return;

        AABB area = new AABB(-30000000, -64, -30000000, 30000000, 320, 30000000);

        for (Villager villager : event.level.getEntitiesOfClass(Villager.class, area)) {

            // update once per second so it does not spam as hard
            if (villager.tickCount % 20 != 0) continue;

            Brain<Villager> brain = villager.getBrain();

            String debugText = buildDebugText(brain);

            villager.setCustomName(Component.literal(debugText));
            villager.setCustomNameVisible(true);
        }
    }

    private static String buildDebugText(Brain<Villager> brain) {
        String activity = getActivityText(brain);
        String home = globalPosToString(brain.getMemory(MemoryModuleType.HOME));
        String job = globalPosToString(brain.getMemory(MemoryModuleType.JOB_SITE));

        return "A:" + activity + " | H:" + home + " | J:" + job;
    }

    private static String getActivityText(Brain<Villager> brain) {
        Optional<Activity> active = brain.getActiveNonCoreActivity();
        Set<Activity> all = brain.getActiveActivities();

        String main = active.map(Activity::toString).orElse("NONE");
        return main + " " + all;
    }

    private static String getMemoryText(Brain<Villager> brain) {
        String home = globalPosToString(brain.getMemory(MemoryModuleType.HOME));
        String job = globalPosToString(brain.getMemory(MemoryModuleType.JOB_SITE));
        String meet = globalPosToString(brain.getMemory(MemoryModuleType.MEETING_POINT));

        return "HOME=" + home + ", JOB=" + job + ", MEET=" + meet;
    }

    private static String getTargetText(Brain<Villager> brain) {
        String walk = brain.getMemory(MemoryModuleType.WALK_TARGET).map(Object::toString).orElse("NONE");
        String look = brain.getMemory(MemoryModuleType.LOOK_TARGET).map(Object::toString).orElse("NONE");
        String interact = brain.getMemory(MemoryModuleType.INTERACTION_TARGET).map(Object::toString).orElse("NONE");

        return "WALK=" + walk + ", LOOK=" + look + ", INT=" + interact;
    }

    private static String globalPosToString(Optional<GlobalPos> memory) {
        if (memory.isEmpty()) return "NONE";

        GlobalPos gp = memory.get();
        BlockPos pos = gp.pos();
        return pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    private static String walkTargetToString(Optional<WalkTarget> memory) {
        if (memory.isEmpty()) return "NONE";
        return memory.get().toString();
    }

    private static String entityTrackerToString(Optional<EntityTracker> memory) {
        if (memory.isEmpty()) return "NONE";
        return memory.get().toString();
    }
}