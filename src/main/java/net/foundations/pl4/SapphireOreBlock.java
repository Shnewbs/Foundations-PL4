package net.foundations.pl4;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IWorldReader;

/** Sapphire ore drops 0-1 experience, as in Practical Logistics 2. */
public final class SapphireOreBlock extends Block {
    public SapphireOreBlock(Properties properties){super(properties);}
    @Override public int getExpDrop(BlockState state,IWorldReader level,BlockPos pos,int fortune,int silkTouch){return silkTouch>0?0:java.util.concurrent.ThreadLocalRandom.current().nextInt(2);}
}
