package com.example.examplemod.path;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import javax.annotation.Nonnull;
public class SafeWalkNodeEvaluator extends WalkNodeEvaluator {

    private static final boolean DEBUG_GAP = true;
    private static final float GAP_JUMP_COST = 1.5F;
    private static int callCounter = 0;
    private static long lastPrintTime = 0;
    private java.util.Set<String> visitedJumps = new java.util.HashSet<>();

    
    private static boolean isOpenTrapdoor(BlockState state) {
        return state.getBlock() instanceof TrapDoorBlock
                && state.getValue(TrapDoorBlock.OPEN);
    }

    @Override
    public BlockPathTypes getBlockPathType(BlockGetter level, int x, int y, int z) {
        callCounter++;

        if (callCounter % 10000 == 0) {
            long now = System.currentTimeMillis();
            System.out.println("[DEBUG] no-mob getBlockPathType calls=" + callCounter +
                    " pos=" + x + "," + y + "," + z +
                    " timeSinceLast=" + (now - lastPrintTime));
            lastPrintTime = now;
        }

        if (callCounter > 1_000_000) {
            System.out.println("!!! POSSIBLE INFINITE LOOP in no-mob getBlockPathType !!!");
            callCounter = 0;
        }

        BlockPos pos = new BlockPos(x, y, z);
        BlockState state = level.getBlockState(pos);

        if (isOpenTrapdoor(state)) {
            return BlockPathTypes.OPEN;
        }

        return super.getBlockPathType(level, x, y, z);
    }

    @Override
    public BlockPathTypes getBlockPathType(BlockGetter level, int x, int y, int z, Mob mob) {
        callCounter++;

        if (callCounter % 10000 == 0) {
            long now = System.currentTimeMillis();
            System.out.println("[DEBUG] mob getBlockPathType calls=" + callCounter +
                    " pos=" + x + "," + y + "," + z +
                    " timeSinceLast=" + (now - lastPrintTime));
            lastPrintTime = now;
        }

        if (callCounter > 1_000_000) {
            System.out.println("!!! POSSIBLE INFINITE LOOP in mob getBlockPathType !!!");
            callCounter = 0;
        }

        BlockPos pos = new BlockPos(x, y, z);
        BlockPos belowPos = pos.below();

        BlockState state = level.getBlockState(pos);
        BlockState belowState = level.getBlockState(belowPos);

        if (isOpenTrapdoor(state)) {
            return BlockPathTypes.OPEN;
        }

        BlockPathTypes type = super.getBlockPathType(level, x, y, z, mob);

        if (isOpenTrapdoor(belowState)) {
            return BlockPathTypes.OPEN;
        }

        return type;
    }

    @Override
    public int getNeighbors(@Nonnull Node[] output, @Nonnull Node node) {
        callCounter++;

        if (callCounter % 10000 == 0) {
            System.out.println("[DEBUG] getNeighbors at node "
                    + node.x + "," + node.y + "," + node.z);
        }

        if (callCounter > 1_000_000) {
            System.out.println("!!! POSSIBLE INFINITE LOOP in getNeighbors !!!");
            callCounter = 0;
            return 0;
        }

        // Clear visited jumps periodically to allow jumps to be reused
        if (callCounter % 1000 == 0) {
            this.visitedJumps.clear();
        }

        int count = super.getNeighbors(output, node);

        // Prevent array overflow
        if (count >= output.length - 4) {
            return count;
        }

        count = tryAddGapJump(output, count, node, 1, 0);
        if (count >= output.length - 3) return count;
        count = tryAddGapJump(output, count, node, -1, 0);
        if (count >= output.length - 2) return count;
        count = tryAddGapJump(output, count, node, 0, 1);
        if (count >= output.length - 1) return count;
        count = tryAddGapJump(output, count, node, 0, -1);

        return count;
    }

    private int tryAddGapJump(Node[] output, int count, Node from, int dx, int dz) {
        if (this.mob == null || this.level == null) {
            return count;
        }

        int midX = from.x + dx;
        int midY = from.y;
        int midZ = from.z + dz;

        int landX = from.x + dx * 2;
        int landY = from.y;
        int landZ = from.z + dz * 2;

        // Prevent reverse jumps that would create cycles
        // Only allow jumps that move away from the current node in the same direction
        if (dx != 0 && (landX - from.x) * dx < 0) {
            return count;
        }
        if (dz != 0 && (landZ - from.z) * dz < 0) {
            return count;
        }

        // Prevent already visited jump combinations to avoid cycles
        String jumpKey = from.x + "," + from.y + "," + from.z + "->" + landX + "," + landY + "," + landZ;
        String reverseKey = landX + "," + landY + "," + landZ + "->" + from.x + "," + from.y + "," + from.z;
        if (visitedJumps.contains(jumpKey) || visitedJumps.contains(reverseKey)) {
            return count;
        }
        visitedJumps.add(jumpKey);

        BlockPos midFeet = new BlockPos(midX, midY, midZ);
        BlockPos midHead = midFeet.above();
        BlockPos midFloor = midFeet.below();

        BlockPos landFeet = new BlockPos(landX, landY, landZ);
        BlockPos landHead = landFeet.above();
        BlockPos landFloor = landFeet.below();

        BlockState midFeetState = this.level.getBlockState(midFeet);
        BlockState midHeadState = this.level.getBlockState(midHead);
        BlockState midFloorState = this.level.getBlockState(midFloor);

        BlockState landFeetState = this.level.getBlockState(landFeet);
        BlockState landHeadState = this.level.getBlockState(landHead);
        BlockState landFloorState = this.level.getBlockState(landFloor);

        // Gap-jump over air is allowed only if all of these are true:
        // 1) mid (jump-through) feet + head are passable,
        // 2) mid floor has no support (real 1-block air gap),
        // 3) landing feet + head are passable,
        // 4) landing floor has support.
        if (!isValidAirGapJump(midFeetState, midHeadState, midFloorState, midFloor,
                landFeetState, landHeadState, landFloorState, landFloor)) {
            return count;
        }

        // Landing position must be accepted as walkable by vanilla logic
        BlockPathTypes landingType = super.getBlockPathType(this.level, landX, landY, landZ, this.mob);
        if (landingType != BlockPathTypes.WALKABLE) {
            if (DEBUG_GAP) {
                System.out.println("[ExampleMod] reject jump landing " + landFeet + " type=" + landingType);
            }
            return count;
        }

        Node landing = this.getNode(landX, landY, landZ);
        if (landing == null) {
            if (DEBUG_GAP) {
                System.out.println("[ExampleMod] reject jump landing " + landFeet + " node=null");
            }
            return count;
        }

        // Check array bounds before adding
        if (count >= output.length) {
            return count;
        }

        landing.type = BlockPathTypes.WALKABLE;
        landing.costMalus = GAP_JUMP_COST;
        landing.closed = false;

        if (containsNode(output, count, landing)) {
            return count;
        }

        output[count++] = landing;

        if (DEBUG_GAP) {
            System.out.println("[ExampleMod] add jump neighbor "
                    + new BlockPos(from.x, from.y, from.z)
                    + " -> " + landFeet
                    + " costMalus=" + landing.costMalus);
        }

        return count;
    }

    private boolean isValidAirGapJump(BlockState midFeetState,
                                      BlockState midHeadState,
                                      BlockState midFloorState,
                                      BlockPos midFloor,
                                      BlockState landFeetState,
                                      BlockState landHeadState,
                                      BlockState landFloorState,
                                      BlockPos landFloor) {
        // Jump-through space must be open.
        if (!isPassable(midFeetState) || !isPassable(midHeadState)) {
            return false;
        }

        // Must really be a gap.
        if (hasSupport(midFloorState, midFloor)) {
            return false;
        }

        // Landing space must be empty.
        if (!isPassable(landFeetState) || !isPassable(landHeadState)) {
            return false;
        }

        // Landing floor must support.
        return hasSupport(landFloorState, landFloor);
    }

    private boolean isPassable(BlockState state) {
        return state.isAir() || isOpenTrapdoor(state);
    }

    private boolean hasSupport(BlockState state, BlockPos pos) {
        if (isOpenTrapdoor(state)) {
            return false;
        }
        return state.isSolidRender(this.level, pos);
    }

    private boolean containsNode(Node[] output, int count, Node node) {
        for (int i = 0; i < count; i++) {
            Node other = output[i];
            if (other != null && other.x == node.x && other.y == node.y && other.z == node.z) {
                return true;
            }
        }
        return false;
    }
}
