package windanesz.byg.blocks;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleManager;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import windanesz.byg.registry.ModItems;

import javax.annotation.Nullable;
import java.util.Random;

public class BlockCattails
        extends Block {

    private static final double BLINDNESS_RADIUS = 1.5D;

    public BlockCattails() {
        super(Material.PLANTS);
        this.setRegistryName("cattails");
        this.setTranslationKey("cattails");
        this.setSoundType(SoundType.PLANT);
        this.setHarvestLevel("axe", 1);
        this.setHardness(0.0f);
        this.setResistance(0.0f);
        this.setLightLevel(0.0f);
        this.setLightOpacity(0);
        this.setCreativeTab(null);
    }



    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT_MIPPED;
    }

    @Nullable
    public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, IBlockAccess worldIn, BlockPos pos) {
        return NULL_AABB;
    }

    public boolean isPassable(IBlockAccess worldIn, BlockPos pos) {
        return true;
    }

    public boolean isFullCube(IBlockState state) {
        return false;
    }

    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return new AxisAlignedBB(0.0, 0.0, 0.0, 1.0, 2.0, 1.0);
    }

    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    public boolean isReplaceable(IBlockAccess blockAccess, BlockPos pos) {
        return true;
    }

    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(ModItems.cattail, 1);
    }

    public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        return true;
    }

    @Override
    protected ItemStack getSilkTouchDrop(IBlockState state) {
        return new ItemStack(ModItems.cattail, 1);
    }

    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        if (RANDOM.nextInt(10) == 0) {
            drops.add(new ItemStack(ModItems.cattail_rhizome, 1));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean addDestroyEffects(World world, BlockPos pos, ParticleManager manager) {
        for (int i = 0; i < 10; i++) {
            double x = pos.getX() + 0.25D + RANDOM.nextDouble() * 0.5D;
            double y = pos.getY() + 0.75D + RANDOM.nextDouble() * 1.45D;
            double z = pos.getZ() + 0.25D + RANDOM.nextDouble() * 0.5D;
            double motionX = (RANDOM.nextDouble() - 0.5D) * 0.025D;
            double motionY = 0.05D + RANDOM.nextDouble() * 0.06D;
            double motionZ = (RANDOM.nextDouble() - 0.5D) * 0.025D;
            Particle fluff = manager.spawnEffectParticle(EnumParticleTypes.CLOUD.getParticleID(), x, y, z,
                    motionX, motionY, motionZ);
            if (fluff != null) {
                fluff.setRBGColorF(0.72F, 0.58F, 0.28F);
            }
        }
        return false;
    }

    @Override
    public void onBlockHarvested(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        super.onBlockHarvested(world, pos, state, player);
        if (world.isRemote) {
            return;
        }
        // The plant is two blocks tall, so the fluff bursts from its middle
        double cx = pos.getX() + 0.5D;
        double cy = pos.getY() + 1.0D;
        double cz = pos.getZ() + 0.5D;
        AxisAlignedBB area = new AxisAlignedBB(cx, cy, cz, cx, cy, cz).grow(BLINDNESS_RADIUS);
        for (EntityLivingBase entity : world.getEntitiesWithinAABB(EntityLivingBase.class, area)) {
            AxisAlignedBB box = entity.getEntityBoundingBox();
            double dx = cx - MathHelper.clamp(cx, box.minX, box.maxX);
            double dy = cy - MathHelper.clamp(cy, box.minY, box.maxY);
            double dz = cz - MathHelper.clamp(cz, box.minZ, box.maxZ);
            if (dx * dx + dy * dy + dz * dz <= BLINDNESS_RADIUS * BLINDNESS_RADIUS) {
                entity.addPotionEffect(new PotionEffect(MobEffects.BLINDNESS, 60));
            }
        }
    }

    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        super.onBlockAdded(world, pos, state);
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        BlockCattails block = this;
        world.scheduleUpdate(pos, (Block) this, this.tickRate(world));
    }

    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        super.updateTick(world, pos, state, random);

        // Reading unloaded neighbor chunks would load them synchronously from disk
        if (!world.isAreaLoaded(pos.add(-3, -3, -3), pos.add(2, 2, 2))) {
            world.scheduleUpdate(pos, (Block) this, this.tickRate(world));
            return;
        }

        boolean foundWater = false;
        BlockPos.MutableBlockPos checkPos = new BlockPos.MutableBlockPos();

        for (int dz = -3; dz <= 2; dz++) {
            for (int dy = -3; dy <= 2; dy++) {
                for (int dx = -3; dx <= 2; dx++) {
                    if (world.getBlockState(checkPos.setPos(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz)).getBlock() == Blocks.WATER) {
                        foundWater = true;
                        break;
                    }
                }
                if (foundWater) break;
            }
            if (foundWater) break;
        }

        if (!foundWater) {
            world.playSound(null, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D, net.minecraft.init.SoundEvents.BLOCK_GRASS_BREAK, SoundCategory.BLOCKS, 1.0f, 1.0f);
            world.setBlockToAir(pos);
        }
        
        world.scheduleUpdate(pos, (Block) this, this.tickRate(world));
    }
}


