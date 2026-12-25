package net.foundations.pl4;

import net.foundations.pl4.compat.TransferAdapters.*;
import net.neoforged.neoforge.fluids.*;
import net.minecraft.core.registries.*;
import net.minecraft.server.level.ServerPlayer;

/** PL2 fluid screens: an empty bucket is filled from the clicked fluid, a full one is emptied into the network. */
final class DisplayFluids {
    private static final int BUCKET=1000;
    static boolean handles(net.minecraft.world.item.ItemStack held){return held.getItem()==net.minecraft.world.item.Items.BUCKET||fluid(held)!=null;}
    private static net.minecraft.world.item.Item bucket(net.minecraft.world.level.material.Fluid fluid){return BuiltInRegistries.ITEM.getValue(fluid.getBucket());}
    private static net.minecraft.world.level.material.Fluid fluid(net.minecraft.world.item.ItemStack bucket){
        if(bucket.isEmpty()||bucket.getItem()==net.minecraft.world.item.Items.BUCKET)return null;
        for(net.minecraft.world.level.material.Fluid fluid:BuiltInRegistries.FLUID)if(bucket(fluid)==bucket.getItem()&&fluid.isSource(fluid.defaultFluidState()))return fluid;
        return null;
    }
    /** Returns the message for the player. Only whole buckets move, always through one Node. */
    static String click(ServerPlayer player,Part reader,FluidStack wanted){return click(player,reader,wanted,ref->TransferEngine.fluidHandler(player.level().getServer(),ref));}
    static String click(ServerPlayer player,Part reader,FluidStack wanted,java.util.function.Function<NetworkEngine.Ref,IFluidHandler> tanks){
        var held=player.getMainHandItem();boolean fill=held.getItem()==net.minecraft.world.item.Items.BUCKET;
        var fluid=fill?wanted.getFluid():fluid(held);
        if(fluid==null||fill&&(wanted.isEmpty()||bucket(fluid)==net.minecraft.world.item.Items.AIR))return "This fluid has no bucket";
        boolean usable=false;
        try{
            for(NetworkEngine.Ref ref:NetworkEngine.storageNodes(player.level().getServer(),reader)){
                Part node=ref.part();Part.Link link=new Part.Link(player.level().dimension().identifier().toString(),ref.host().getBlockPos(),node.face,null,node.identity),target=ref.adjacent();
                if(ref.level()!=player.level()||!node.fluids||ResourceTransferSafety.blocked(node)||!node.pendingFluid.isEmpty()||WirelessStorage.anchor(player,link)==null
                    ||!ref.level().hasChunkAt(target.pos())||!ref.level().mayInteract(player,target.pos()))continue;
                FluidStack bucket=new FluidStack(fluid,BUCKET);
                if(!TransferFilters.fluids(bucket,node,!fill))continue;
                IFluidHandler tank=tanks.apply(ref);if(tank==null)continue;
                usable=true;
                if(fill){
                    FluidStack trial=tank.drain(bucket.copy(),IFluidHandler.FluidAction.SIMULATE);
                    if(!ResourceTransferSafety.fluidTrial(bucket,trial,BUCKET)||trial.getAmount()!=BUCKET)continue;
                    FluidStack drained=ResourceTransferSafety.extractFluid(ref,bucket,()->tank.drain(bucket.copy(),IFluidHandler.FluidAction.EXECUTE));
                    // Anything less than promised stays in the Node, which never loses fluid.
                    if(drained.getAmount()!=BUCKET)return "Storage changed; the fluid is kept in the Node";
                    node.pendingFluid=FluidStack.EMPTY;ref.host().setChanged();
                    exchange(player,held,new net.minecraft.world.item.ItemStack(bucket(fluid)));return "Filled a bucket";
                }
                if(tank.fill(bucket.copy(),IFluidHandler.FluidAction.SIMULATE)!=BUCKET)continue;
                // The full bucket is taken first, so a failing tank can never duplicate it.
                node.pendingFluid=bucket.copy();exchange(player,held,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BUCKET));
                int stored=ResourceTransferSafety.insertFluid(ref,bucket,()->tank.fill(bucket.copy(),IFluidHandler.FluidAction.EXECUTE));
                FluidStack rest=bucket.copy();rest.setAmount(BUCKET-stored);node.pendingFluid=stored==BUCKET?FluidStack.EMPTY:rest;
                ResourceTransferSafety.completed(ref);return "Emptied a bucket";
            }
            return !usable?"No tank you can use on this network":fill?"Less than one bucket in a single tank":"No tank has room for a bucket";
        }catch(RuntimeException failure){
            org.slf4j.LoggerFactory.getLogger("FoundationsPL4").error("Display fluid click failed; inspect node escrow before recovery",failure);
            return "Tank failed; inspect node escrow before recovery";
        }finally{player.getInventory().setChanged();player.inventoryMenu.broadcastChanges();}
    }
    private static void exchange(ServerPlayer player,net.minecraft.world.item.ItemStack held,net.minecraft.world.item.ItemStack result){
        held.shrink(1);
        if(held.isEmpty())player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,result);
        else if(!player.getInventory().add(result))net.minecraft.world.level.block.Block.popResource(player.level(),player.blockPosition(),result);
    }
    private DisplayFluids(){}
}
