package com.example.stalker;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Searches the blocks around a player for places that suit each animation. */
public final class SpotFinder {
    /** feet: where the stalker stands. anchor: the window/door/wall it uses. */
    public record Spot(SpotType type, Vec3 feet, BlockPos anchor, float yaw) {}

    public static Optional<Spot> find(Player player, SpotType type) {
        Level level = player.level();
        BlockPos center = player.blockPosition();
        List<Spot> found = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-16, -3, -16), center.offset(16, 5, 16))) {
            double dist = Math.sqrt(p.distSqr(center));
            double min = type == SpotType.WINDOW ? 2 : 5;
            if (dist < min || dist > 18 || !level.isLoaded(p)) continue;
            Spot s = check(level, player, p.immutable(), type);
            // never appear in plain view, except far away in the open
            if (s != null && (type == SpotType.OPEN || type == SpotType.WINDOW
                    || !Sight.sees(player, s.feet().add(0, 1, 0)))) {
                found.add(s);
            }
        }
        if (found.isEmpty()) return Optional.empty();
        return Optional.of(found.get(player.getRandom().nextInt(found.size())));
    }

    private static Spot check(Level level, Player player, BlockPos p, SpotType type) {
        BlockState state = level.getBlockState(p);
        switch (type) {
            case WINDOW -> {
                if (!state.is(Tags.Blocks.GLASS) && !state.is(Tags.Blocks.GLASS_PANES)) return null;
                Direction far = farSide(p, player);
                BlockPos feet = p.relative(far).below();
                // no ground needed: its feet are hidden below the window
                if (!level.noCollision(box(feet, 1.95))) return null;
                if (!Sight.clear(level, player.getEyePosition(), Vec3.atCenterOf(p))) return null;
                return spot(type, feet, p, far.getOpposite().toYRot());
            }
            case DOOR -> {
                if (!state.is(BlockTags.WOODEN_DOORS)
                        || state.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) return null;
                Direction far = farSide(p, player);
                BlockPos feet = p.relative(far);
                return stands(level, feet, 1.95) ? spot(type, feet, p, far.getOpposite().toYRot()) : null;
            }
            case CORNER -> {
                if (!stands(level, p, 1.95)) return null;
                Direction toPlayer = farSide(p, player).getOpposite();
                for (Direction side : new Direction[]{toPlayer.getClockWise(), toPlayer.getCounterClockWise()}) {
                    BlockPos wall = p.relative(side);
                    // a two-high wall beside us, open space past it
                    if (solid(level, wall) && solid(level, wall.above()) && !solid(level, wall.relative(toPlayer))) {
                        return spot(type, p, wall, yawTo(p, player));
                    }
                }
                return null;
            }
            case CRAWL -> {
                return stands(level, p, 0.8) && solid(level, p.above()) ? spot(type, p, p, yawTo(p, player)) : null;
            }
            case CEILING -> {
                boolean fits = level.noCollision(box(p, 1.95)) && solid(level, p.above(2))
                        && !solid(level, p.below()) && p.getY() > player.getY();
                return fits ? spot(type, p, p.above(2), yawTo(p, player)) : null;
            }
            case OPEN -> {
                boolean far = p.distSqr(player.blockPosition()) > 144;
                return far && stands(level, p, 1.95)
                        && Sight.clear(level, player.getEyePosition(), Vec3.atBottomCenterOf(p).add(0, 1.6, 0))
                        ? spot(type, p, p, yawTo(p, player)) : null;
            }
        }
        return null;
    }

    private static Spot spot(SpotType type, BlockPos feet, BlockPos anchor, float yaw) {
        return new Spot(type, Vec3.atBottomCenterOf(feet), anchor, yaw);
    }

    /** The horizontal side of a block that faces away from the player. */
    private static Direction farSide(BlockPos p, Player player) {
        double dx = p.getX() + 0.5 - player.getX(), dz = p.getZ() + 0.5 - player.getZ();
        return Math.abs(dx) > Math.abs(dz)
                ? (dx > 0 ? Direction.EAST : Direction.WEST)
                : (dz > 0 ? Direction.SOUTH : Direction.NORTH);
    }

    private static float yawTo(BlockPos p, Player player) {
        double dx = player.getX() - (p.getX() + 0.5), dz = player.getZ() - (p.getZ() + 0.5);
        return (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90);
    }

    private static boolean solid(Level level, BlockPos p) {
        return level.getBlockState(p).isSolidRender(level, p);
    }

    private static AABB box(BlockPos p, double height) {
        return new AABB(p.getX() + 0.2, p.getY(), p.getZ() + 0.2, p.getX() + 0.8, p.getY() + height, p.getZ() + 0.8);
    }

    static boolean stands(Level level, BlockPos p, double height) {
        return level.noCollision(box(p, height))
                && !level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty();
    }
}
