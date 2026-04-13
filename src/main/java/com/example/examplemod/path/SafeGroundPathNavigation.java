package com.example.examplemod.path;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;

public class SafeGroundPathNavigation extends GroundPathNavigation {

    public SafeGroundPathNavigation(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        this.nodeEvaluator = new SafeWalkNodeEvaluator();
        this.nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(this.nodeEvaluator, maxVisitedNodes);
    }

    @Override
    public void tick() {
        super.tick();

        Path path = this.path;
        if (path == null || path.isDone()) return;

        int i = path.getNextNodeIndex();
        if (i <= 0 || i >= path.getNodeCount()) return;

        Node prev = path.getNode(i - 1);
        Node next = path.getNode(i);

        int dx = next.x - prev.x;
        int dz = next.z - prev.z;
        int dy = next.y - prev.y;

        // Only handle flat 1-gap jumps (2 block horizontal move)
        if (dy != 0) return;
        if (!((Math.abs(dx) == 2 && dz == 0) || (Math.abs(dz) == 2 && dx == 0))) return;

        int stepX = Integer.signum(dx);
        int stepZ = Integer.signum(dz);

        BlockPos mid = new BlockPos(prev.x + stepX, prev.y, prev.z + stepZ);
        BlockPos midBelow = mid.below();

        // Must actually be a gap
        if (hasSupport(midBelow)) return;

        // Must be on ground
        if (!this.mob.onGround()) return;

        // Must be close to takeoff point
        double distSq = this.mob.distanceToSqr(
                prev.x + 0.5,
                prev.y,
                prev.z + 0.5
        );

        if (distSq > 1.2) return;

        // Jump!
        this.mob.getJumpControl().jump();
    }

    private boolean hasSupport(BlockPos pos) {
        BlockState state = this.level.getBlockState(pos);
        if (isOpenTrapdoor(state)) return false;
        return state.isSolidRender(this.level, pos);
    }

    private boolean isOpenTrapdoor(BlockState state) {
        return state.getBlock() instanceof TrapDoorBlock
                && state.getValue(TrapDoorBlock.OPEN);
    }
}