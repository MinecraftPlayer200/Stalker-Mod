package com.example.stalker;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class Sight {
    /** Line of sight that passes through glass, leaves and other non-solid blocks. */
    public static boolean clear(Level level, Vec3 from, Vec3 to) {
        Vec3 step = to.subtract(from);
        int n = (int) Math.ceil(step.length() * 4);
        for (int i = 1; i < n; i++) {
            BlockPos p = BlockPos.containing(from.add(step.scale((double) i / n)));
            BlockState state = level.getBlockState(p);
            if (state.isSolidRender(level, p)) return false;
            if (state.getBlock() instanceof DoorBlock && !state.getValue(DoorBlock.OPEN)) return false;
        }
        return true;
    }

    /** True if the point is inside the player's view and not hidden by walls. */
    public static boolean sees(Player player, Vec3 point) {
        Vec3 eye = player.getEyePosition();
        Vec3 dir = point.subtract(eye).normalize();
        return player.getViewVector(1F).dot(dir) > 0.5 && clear(player.level(), eye, point);
    }
}
