package windanesz.byg.worldgen;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.World;
import net.minecraftforge.event.terraingen.DecorateBiomeEvent;
import net.minecraftforge.event.terraingen.TerrainGen;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import windanesz.byg.BiomesYouGo;

import java.lang.ref.WeakReference;
import java.util.Random;

/**
 * 
 * Gate for every BYG tree placed outside the vanilla biome decorator. Fire
 *  Forge's TREE decoration event so
 * listeners that replace or cancel trees (e.g. Dynamic Trees) also control BYG's own tree placement.
 */
public final class BygTreePlacement {
    private static final int TRUNK_RADIUS = 1;
    private static final int SAMPLE_STEP = 2;
    private static final int MAX_BLOCKED_SHARE = 4;
    private static final int MAX_ROCK_RISE = 8;
    private static final int ROCK_MARGIN = 2;
    private static final Logger LOGGER = LogManager.getLogger(BiomesYouGo.MODID);

    private static WeakReference<World> lastWorld = new WeakReference<>(null);
    private static long lastChunk;
    private static boolean lastResult;
    private static boolean loggedListenerFailure;

    private BygTreePlacement() {
    }
               

    /**
     * @param pos any position in the area being populated (chunk corner +8 to +23), e.g. the tree position
     * @return false if a listener denied tree generation in this chunk
     */
    public static boolean allowTrees(World world, Random random, BlockPos pos) {
        ChunkPos chunk = decoratedChunk(pos);
        if (world == lastWorld.get() && ChunkPos.asLong(chunk.x, chunk.z) == lastChunk) return lastResult;

        // Listeners such as Natura generate their own trees on this event, so it must fire once per chunk like in vanilla
        boolean result;
        try {
            result = TerrainGen.decorate(world, random, chunk, new BlockPos(chunk.x << 4, 0, chunk.z << 4), DecorateBiomeEvent.Decorate.EventType.TREE);
        } catch (RuntimeException exception) {
            if (!loggedListenerFailure) {
                loggedListenerFailure = true;
                LOGGER.error("A tree decoration listener failed while BYG placed trees, continuing without it", exception);
            }
            result = true;
        }
        remember(world, chunk, result);
        return result;
    }

    // Also catches the vanilla decorator's own TREE event, so BYG trees in that chunk don't fire it a second time.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDecorate(DecorateBiomeEvent.Decorate event) {
        if (event.getType() == DecorateBiomeEvent.Decorate.EventType.TREE) {
            remember(event.getWorld(), event.getChunkPos(), event.getResult() != Event.Result.DENY);
        }
    }

    private static void remember(World world, ChunkPos chunk, boolean allowed) {
        lastWorld = new WeakReference<>(world);
        lastChunk = ChunkPos.asLong(chunk.x, chunk.z);
        lastResult = allowed;
    }

    // Population fills the area offset by +8 blocks from the chunk corner.
    static ChunkPos decoratedChunk(BlockPos pos) {
        return new ChunkPos(Math.floorDiv(pos.getX() - 8, 16), Math.floorDiv(pos.getZ() - 8, 16));
    }

    public static boolean hasRoom(World world, int trunkX, int trunkZ, int minX, int maxX, int minZ, int maxZ) {
        for (int x = trunkX - TRUNK_RADIUS; x <= trunkX + TRUNK_RADIUS; x++) {
            for (int z = trunkZ - TRUNK_RADIUS; z <= trunkZ + TRUNK_RADIUS; z++) {
                if (isTreeColumn(world, x, z)) {
                    return false;
                }
            }
        }
        int sampled = 0;
        int blocked = 0;
        for (int x = minX; x <= maxX; x += SAMPLE_STEP) {
            for (int z = minZ; z <= maxZ; z += SAMPLE_STEP) {
                sampled++;
                if (isTreeColumn(world, x, z)) {
                    blocked++;
                }
            }
        }
        return blocked * MAX_BLOCKED_SHARE <= sampled && !hasRockWall(world, trunkX, trunkZ, minX, maxX, minZ, maxZ);
    }

    public static boolean hasTreeColumn(World world, int minX, int maxX, int minZ, int maxZ) {
        for (int x = minX; x <= maxX; x += SAMPLE_STEP) {
            for (int z = minZ; z <= maxZ; z += SAMPLE_STEP) {
                if (world.isBlockLoaded(new BlockPos(x, 64, z)) && isTreeColumn(world, x, z)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean hasRockWall(World world, int trunkX, int trunkZ, int minX, int maxX, int minZ, int maxZ) {
        int groundY = terrainSurfaceY(world, trunkX, trunkZ);
        for (int x = minX - ROCK_MARGIN; x <= maxX + ROCK_MARGIN; x += SAMPLE_STEP) {
            for (int z = minZ - ROCK_MARGIN; z <= maxZ + ROCK_MARGIN; z += SAMPLE_STEP) {
                if (world.isBlockLoaded(new BlockPos(x, 64, z)) && terrainSurfaceY(world, x, z) - groundY > MAX_ROCK_RISE) {
                    return true;
                }
            }
        }
        return false;
    }

    private static int terrainSurfaceY(World world, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, world.getHeight(new BlockPos(x, 0, z)).getY(), z);
        while (pos.getY() > 0) {
            IBlockState state = world.getBlockState(pos);
            Material material = state.getMaterial();
            if (material.isSolid() && material != Material.WOOD && material != Material.CACTUS) {
                return pos.getY();
            }
            pos.setPos(x, pos.getY() - 1, z);
        }
        return 0;
    }

    private static boolean isTreeColumn(World world, int x, int z) {
        BlockPos top = world.getHeight(new BlockPos(x, 0, z)).down();
        Material material = world.getBlockState(top).getMaterial();
        return material == Material.LEAVES || material == Material.WOOD;
    }
}