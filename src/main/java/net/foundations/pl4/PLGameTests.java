package net.foundations.pl4;
import net.minecraft.nbt.CompoundTag;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;


public final class PLGameTests {
    private static final UUID OWNER=UUID.fromString("aaaa0000-0000-0000-0000-000000000001");
    public static void register(RegisterGameTestsEvent e){PortTestInstance.register(e);}
    private static HostEntity host(GameTestHelper h,BlockPos p,Kind kind,Direction face){
        h.setBlock(p,FoundationsPL4.HOST.get());HostEntity host=(HostEntity)h.getLevel().getBlockEntity(h.absolutePos(p));host.parts.put(net.foundations.pl4.core.MultipartTopology.slot(kind,face.ordinal()),new Part(kind,face,OWNER));
        // R5 fixtures explicitly include a centre cable: adjacent face devices are not implicit wires.
        if(!kind.cable())host.parts.put(6,new Part(kind.redstone()?Kind.REDSTONE_CABLE:Kind.DATA_CABLE,Direction.DOWN,OWNER));
        host.changed();return host;
    }
    private static ChestBlockEntity chest(GameTestHelper h,BlockPos p){h.setBlock(p,Blocks.CHEST);return (ChestBlockEntity)h.getLevel().getBlockEntity(h.absolutePos(p));}
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void hammerConservesItemsAndBlocksFullOutput(GameTestHelper h){
        BlockPos p=new BlockPos(1,1,1);h.setBlock(p,FoundationsPL4.HAMMER.get());HammerEntity hammer=(HammerEntity)h.getLevel().getBlockEntity(h.absolutePos(p));
        hammer.inventory.setStackInSlot(0,new ItemStack(Blocks.STONE,2));
        for(int i=0;i<101;i++)HammerEntity.tick(h.getLevel(),h.absolutePos(p),hammer.getBlockState(),hammer);
        h.assertTrue(hammer.inventory.getStackInSlot(0).getCount()==1,"Hammer must consume exactly one stone");
        h.assertTrue(hammer.inventory.getStackInSlot(1).getCount()==4,"Hammer must produce four stone plates");
        hammer.inventory.setStackInSlot(1,new ItemStack(FoundationsPL4.item("stoneplate"),64));hammer.cooldown=0;
        for(int i=0;i<150;i++)HammerEntity.tick(h.getLevel(),h.absolutePos(p),hammer.getBlockState(),hammer);
        h.assertTrue(hammer.inventory.getStackInSlot(0).getCount()==1,"Full output must not consume input");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void hammerAutomationCannotExtractInput(GameTestHelper h){
        BlockPos p=new BlockPos(1,1,1);h.setBlock(p,FoundationsPL4.HAMMER.get());HammerEntity hammer=(HammerEntity)h.getLevel().getBlockEntity(h.absolutePos(p));
        hammer.inventory.setStackInSlot(0,new ItemStack(Items.DIAMOND));
        var capability=net.foundations.pl4.compat.TransferAdapters.items(h.getLevel(),h.absolutePos(p),Direction.UP);
        h.assertTrue(capability!=null,"Item capability must exist");
        h.assertTrue(capability.extractItem(0,1,false).isEmpty(),"Automation must not extract hammer input");
        h.assertTrue(capability.insertItem(1,new ItemStack(Items.DIAMOND),false).getCount()==1,"Automation must not insert output");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void persistentEscrowRoundTrip(GameTestHelper h){
        Part p=new Part(Kind.TRANSFER_NODE,Direction.WEST,OWNER);p.pendingItem=new ItemStack(Items.DIAMOND,17);p.pendingFluid=new FluidStack(Fluids.WATER,725);p.pendingEnergy=12345;p.transferMode=2;p.filter="#c:gems/diamond";
        p.links.add(new Part.Link("minecraft:overworld",new BlockPos(4,80,9),Direction.NORTH,null,UUID.randomUUID()));
        Part restored=Part.load(p.save(h.getLevel().registryAccess(),false),h.getLevel().registryAccess());
        h.assertTrue(restored.identity.equals(p.identity)&&restored.owner.equals(OWNER),"Identity and owner must persist");
        h.assertTrue(restored.pendingItem.getCount()==17&&restored.pendingFluid.getAmount()==725&&restored.pendingEnergy==12345,"All pending resources must persist");
        h.assertTrue(restored.links.equals(p.links)&&restored.transferMode==2&&restored.filter.equals(p.filter),"Links and settings must persist");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void retiredFlowingFluidIdsKeepSavedEscrow(GameTestHelper h){
        var registry=h.getLevel().registryAccess();
        for(var entry:java.util.Map.of("minecraft:flowing_water",Fluids.WATER,"minecraft:flowing_lava",Fluids.LAVA).entrySet()){
            Part p=new Part(Kind.TRANSFER_NODE,Direction.WEST,OWNER);p.pendingFluid=new FluidStack(entry.getValue(),725);
            var saved=p.save(registry,false);saved.getCompound("pendingFluid").orElseThrow().putString("id",entry.getKey());
            Part restored=Part.load(saved,registry);
            h.assertTrue(restored.pendingFluid.getFluid()==entry.getValue()&&restored.pendingFluid.getAmount()==725,"Escrow saved as "+entry.getKey()+" must load as its merged 26.4 fluid");
        }
        h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void transferItemsConservesSeventeenDiamonds(GameTestHelper h){
        ChestBlockEntity from=chest(h,new BlockPos(1,1,1)),to=chest(h,new BlockPos(5,1,1));from.setItem(0,new ItemStack(Items.DIAMOND,17));
        HostEntity a=host(h,new BlockPos(2,1,1),Kind.TRANSFER_NODE,Direction.WEST),b=host(h,new BlockPos(4,1,1),Kind.TRANSFER_NODE,Direction.EAST);
        Part pa=a.parts.get(Direction.WEST.ordinal()),pb=b.parts.get(Direction.EAST.ordinal());pa.transferMode=2;pb.transferMode=1;
        TransferEngine.run(h.getLevel().getServer(),List.of(new NetworkEngine.Ref(a,pa),new NetworkEngine.Ref(b,pb)));
        h.assertTrue(from.getItem(0).isEmpty()&&to.getItem(0).is(Items.DIAMOND)&&to.getItem(0).getCount()==17,"Exactly seventeen diamonds must arrive");
        h.assertTrue(pa.pendingItem.isEmpty(),"Escrow must clear after successful delivery");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void foreignOwnerTransferDoesNotMoveItems(GameTestHelper h){
        ChestBlockEntity from=chest(h,new BlockPos(1,1,1)),to=chest(h,new BlockPos(5,1,1));
        from.setItem(0,new ItemStack(Items.DIAMOND,17));
        HostEntity a=host(h,new BlockPos(2,1,1),Kind.TRANSFER_NODE,Direction.WEST);
        HostEntity b=host(h,new BlockPos(4,1,1),Kind.TRANSFER_NODE,Direction.EAST);
        Part source=a.parts.get(Direction.WEST.ordinal()),sink=b.parts.get(Direction.EAST.ordinal());
        source.transferMode=2;sink.transferMode=1;sink.owner=UUID.randomUUID();
        TransferEngine.run(h.getLevel().getServer(),List.of(new NetworkEngine.Ref(a,source),new NetworkEngine.Ref(b,sink)));
        h.assertTrue(from.getItem(0).getCount()==17&&to.getItem(0).isEmpty(),
            "A direct transfer plan must never route items between different owners");
        h.assertTrue(source.pendingItem.isEmpty(),"Rejected cross-owner transfer must not extract into escrow");
        h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void fullDestinationDoesNotExtract(GameTestHelper h){
        ChestBlockEntity from=chest(h,new BlockPos(1,1,1)),to=chest(h,new BlockPos(5,1,1));from.setItem(0,new ItemStack(Items.DIAMOND,17));for(int i=0;i<to.getContainerSize();i++)to.setItem(i,new ItemStack(Items.COBBLESTONE,64));
        HostEntity a=host(h,new BlockPos(2,1,1),Kind.TRANSFER_NODE,Direction.WEST),b=host(h,new BlockPos(4,1,1),Kind.TRANSFER_NODE,Direction.EAST);
        Part pa=a.parts.get(Direction.WEST.ordinal()),pb=b.parts.get(Direction.EAST.ordinal());pa.transferMode=2;pb.transferMode=1;
        TransferEngine.run(h.getLevel().getServer(),List.of(new NetworkEngine.Ref(a,pa),new NetworkEngine.Ref(b,pb)));
        h.assertTrue(from.getItem(0).getCount()==17&&pa.pendingItem.isEmpty(),"A full destination must not remove source contents");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void restoredEscrowRetriesWithoutReextracting(GameTestHelper h){
        ChestBlockEntity from=chest(h,new BlockPos(1,1,1)),to=chest(h,new BlockPos(5,1,1));from.setItem(0,new ItemStack(Items.DIAMOND,11));
        HostEntity a=host(h,new BlockPos(2,1,1),Kind.TRANSFER_NODE,Direction.WEST),b=host(h,new BlockPos(4,1,1),Kind.TRANSFER_NODE,Direction.EAST);
        Part pa=a.parts.get(Direction.WEST.ordinal()),pb=b.parts.get(Direction.EAST.ordinal());pa.transferMode=2;pb.transferMode=1;pa.pendingItem=new ItemStack(Items.DIAMOND,6);
        TransferEngine.run(h.getLevel().getServer(),List.of(new NetworkEngine.Ref(a,pa),new NetworkEngine.Ref(b,pb)));
        h.assertTrue(from.getItem(0).getCount()==11&&to.getItem(0).getCount()==6&&pa.pendingItem.isEmpty(),"Retry must deliver only escrow without extracting again");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void readerCountsAndFilters(GameTestHelper h){
        ChestBlockEntity chest=chest(h,new BlockPos(1,1,1));chest.setItem(0,new ItemStack(Items.DIAMOND,17));chest.setItem(1,new ItemStack(Items.IRON_INGOT,32));
        HostEntity host=host(h,new BlockPos(2,1,1),Kind.INVENTORY_READER,Direction.WEST);Part p=host.parts.get(Direction.WEST.ordinal());p.filter="minecraft:diamond";
        var ref=new NetworkEngine.Ref(host,p);var rows=DataSampler.sample(h.getLevel().getServer(),ref,List.of(ref.adjacent()),1);
        h.assertTrue(rows.size()==1&&rows.getFirst().value()==17,"Reader must apply item filter and preserve count");
        p.whitelist=false;rows=DataSampler.sample(h.getLevel().getServer(),ref,List.of(ref.adjacent()),1);
        h.assertTrue(rows.size()==1&&rows.getFirst().value()==32,"Exclusion filter must invert");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void networkUpdatesLiveDisplay(GameTestHelper h){
        ChestBlockEntity chest=chest(h,new BlockPos(1,1,1));chest.setItem(0,new ItemStack(Items.DIAMOND,17));
        host(h,new BlockPos(2,1,1),Kind.NODE,Direction.WEST);host(h,new BlockPos(3,1,1),Kind.DATA_CABLE,Direction.DOWN);host(h,new BlockPos(4,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        HostEntity screen=host(h,new BlockPos(5,1,1),Kind.DISPLAY,Direction.DOWN);Part display=screen.parts.get(7+Direction.DOWN.ordinal());
        h.runAtTickTime(45,()->{h.assertTrue(display.rows.stream().anyMatch(r->r.key().equals("minecraft:diamond")&&r.value()==17),"Display must receive reader data across connected hosts");h.succeed();});
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void foreignOwnerDisplayCannotReadConnectedNetwork(GameTestHelper h){
        ChestBlockEntity chest=chest(h,new BlockPos(1,1,1));chest.setItem(0,new ItemStack(Items.DIAMOND,17));
        host(h,new BlockPos(2,1,1),Kind.NODE,Direction.WEST);
        host(h,new BlockPos(3,1,1),Kind.DATA_CABLE,Direction.DOWN);
        HostEntity readerHost=host(h,new BlockPos(4,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        HostEntity screen=host(h,new BlockPos(5,1,1),Kind.DISPLAY,Direction.DOWN);
        Part reader=readerHost.parts.get(Direction.DOWN.ordinal());
        Part display=screen.parts.get(7+Direction.DOWN.ordinal());
        display.owner=UUID.randomUUID();
        h.runAtTickTime(45,()->{
            h.assertTrue(reader.rows.stream().anyMatch(r->r.key().equals("minecraft:diamond")&&r.value()==17),
                "Owned reader must sample the connected inventory");
            h.assertTrue(display.rows.isEmpty(),"A foreign-owned display must not receive reader telemetry");
            h.succeed();
        });
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void upstreamCraftingRecipesLoad(GameTestHelper h){
        String[] ids={"plguide","datacable","redstonecable","inforeader","inventoryreader","fluidreader","energyreader","networkreader","hammer","node","array","entitynode","transfernode","displayscreen","minidisplay","largedisplayscreen","holographicdisplay","advancedholographicdisplay","dataemitter","datareceiver","redstoneemitter","redstonereceiver","redstonenode","redstonesignaller","clock","operator","transceiver","entitytransceiver","wirelessstorage"};
        for(String id:ids)h.assertTrue(h.getLevel().getServer().getRecipeManager().byKey(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.RECIPE,FoundationsPL4.id(id))).isPresent(),"Missing original recipe: "+id);h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void wirelessOwnerLinkCarriesData(GameTestHelper h){
        chest(h,new BlockPos(1,1,1)).setItem(0,new ItemStack(Items.DIAMOND,17));host(h,new BlockPos(2,1,1),Kind.NODE,Direction.WEST);
        HostEntity emitter=host(h,new BlockPos(3,1,1),Kind.DATA_EMITTER,Direction.DOWN),receiver=host(h,new BlockPos(6,1,1),Kind.DATA_RECEIVER,Direction.DOWN),reader=host(h,new BlockPos(7,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        Part ep=emitter.parts.get(0),rp=receiver.parts.get(0),read=reader.parts.get(0);
        rp.links.add(new Part.Link(h.getLevel().dimension().identifier().toString(),emitter.getBlockPos(),Direction.DOWN,null,ep.identity));
        h.runAtTickTime(45,()->{h.assertTrue(read.rows.stream().anyMatch(r->r.value()==17),"Owned wireless link must carry reader data");h.succeed();});
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void wirelessRejectsDifferentOwner(GameTestHelper h){
        chest(h,new BlockPos(1,1,1)).setItem(0,new ItemStack(Items.DIAMOND,17));host(h,new BlockPos(2,1,1),Kind.NODE,Direction.WEST);
        HostEntity emitter=host(h,new BlockPos(3,1,1),Kind.DATA_EMITTER,Direction.DOWN),receiver=host(h,new BlockPos(6,1,1),Kind.DATA_RECEIVER,Direction.DOWN),reader=host(h,new BlockPos(7,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        Part ep=emitter.parts.get(0),rp=receiver.parts.get(0),read=reader.parts.get(0);ep.owner=UUID.randomUUID();
        rp.links.add(new Part.Link(h.getLevel().dimension().identifier().toString(),emitter.getBlockPos(),Direction.DOWN,null,ep.identity));
        h.runAtTickTime(45,()->{h.assertTrue(read.rows.isEmpty(),"Forged cross-owner link must be ignored");h.succeed();});
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void wirelessRejectsUnownedEndpoints(GameTestHelper h){
        // A null owner is not a shared identity, even when both ends are unclaimed.
        h.setBlock(new BlockPos(1,1,1),Blocks.REDSTONE_BLOCK);
        HostEntity emitter=host(h,new BlockPos(3,1,1),Kind.REDSTONE_EMITTER,Direction.WEST);
        HostEntity unowned=host(h,new BlockPos(6,1,1),Kind.REDSTONE_RECEIVER,Direction.DOWN);
        HostEntity owned=host(h,new BlockPos(9,1,1),Kind.REDSTONE_RECEIVER,Direction.DOWN);
        Part ep=emitter.parts.get(Direction.WEST.ordinal()),rp=unowned.parts.get(Direction.DOWN.ordinal()),op=owned.parts.get(Direction.DOWN.ordinal());
        ep.owner=null;rp.owner=null;
        Part.Link link=new Part.Link(h.getLevel().dimension().identifier().toString(),emitter.getBlockPos(),Direction.WEST,null,ep.identity);
        rp.links.add(link);op.links.add(link);
        NetworkEngine.invalidate(h.getLevel());
        h.runAtTickTime(45,()->{
            h.assertTrue(ep.rows.stream().anyMatch(row->row.key().equals("signal")&&row.value()>0),
                "The powered emitter fixture must generate a redstone signal");
            h.assertTrue(rp.signal==0,"Two unowned wireless parts must not form a signal network");
            h.assertTrue(op.signal==0,"A claimed receiver must not link to an unowned emitter");
            h.succeed();
        });
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void wirelessRejectsStaleCoordinatesAndFace(GameTestHelper h){
        // A persisted UUID must not override its stored dimension, position or face.
        chest(h,new BlockPos(1,1,1)).setItem(0,new ItemStack(Items.DIAMOND,17));
        host(h,new BlockPos(2,1,1),Kind.NODE,Direction.WEST);
        HostEntity emitter=host(h,new BlockPos(3,1,1),Kind.DATA_EMITTER,Direction.DOWN);
        HostEntity valid=host(h,new BlockPos(6,1,1),Kind.DATA_RECEIVER,Direction.DOWN);
        HostEntity validReader=host(h,new BlockPos(7,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        HostEntity stalePos=host(h,new BlockPos(9,1,1),Kind.DATA_RECEIVER,Direction.DOWN);
        HostEntity stalePosReader=host(h,new BlockPos(10,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        HostEntity staleFace=host(h,new BlockPos(12,1,1),Kind.DATA_RECEIVER,Direction.DOWN);
        HostEntity staleFaceReader=host(h,new BlockPos(13,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        Part ep=emitter.parts.get(Direction.DOWN.ordinal());
        String dimension=h.getLevel().dimension().identifier().toString();
        valid.parts.get(Direction.DOWN.ordinal()).links.add(new Part.Link(dimension,emitter.getBlockPos(),Direction.DOWN,null,ep.identity));
        stalePos.parts.get(Direction.DOWN.ordinal()).links.add(new Part.Link(dimension,new BlockPos(3,1,2),Direction.DOWN,null,ep.identity));
        staleFace.parts.get(Direction.DOWN.ordinal()).links.add(new Part.Link(dimension,emitter.getBlockPos(),Direction.UP,null,ep.identity));
        h.runAtTickTime(45,()->{
            h.assertTrue(validReader.parts.get(Direction.DOWN.ordinal()).rows.stream().anyMatch(r->r.value()==17),
                "Valid wireless link must carry the inventory reading");
            h.assertTrue(stalePosReader.parts.get(Direction.DOWN.ordinal()).rows.isEmpty(),
                "Stale wireless position must not resolve by UUID alone");
            h.assertTrue(staleFaceReader.parts.get(Direction.DOWN.ordinal()).rows.isEmpty(),
                "Stale wireless face must not resolve by UUID alone");
            h.succeed();
        });
    }
    /** Duplicate persisted UUIDs must resolve by exact emitter coordinates, not last map insertion. */
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void wirelessDuplicateEmitterIdsPreserveBothLinks(GameTestHelper h){
        chest(h,new BlockPos(1,1,1)).setItem(0,new ItemStack(Items.DIAMOND,17));
        host(h,new BlockPos(2,1,1),Kind.NODE,Direction.WEST);
        HostEntity firstEmitter=host(h,new BlockPos(3,1,1),Kind.DATA_EMITTER,Direction.DOWN);
        HostEntity firstReceiver=host(h,new BlockPos(5,1,1),Kind.DATA_RECEIVER,Direction.DOWN);
        HostEntity firstReader=host(h,new BlockPos(6,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        chest(h,new BlockPos(7,1,1)).setItem(0,new ItemStack(Items.EMERALD,23));
        host(h,new BlockPos(8,1,1),Kind.NODE,Direction.WEST);
        HostEntity secondEmitter=host(h,new BlockPos(9,1,1),Kind.DATA_EMITTER,Direction.DOWN);
        HostEntity secondReceiver=host(h,new BlockPos(11,1,1),Kind.DATA_RECEIVER,Direction.DOWN);
        HostEntity secondReader=host(h,new BlockPos(12,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        Part first=firstEmitter.parts.get(Direction.DOWN.ordinal());
        Part second=secondEmitter.parts.get(Direction.DOWN.ordinal());
        second.identity=first.identity; // Simulate an NBT-cloned emitter; distinct positions, same UUID.
        String dimension=h.getLevel().dimension().identifier().toString();
        firstReceiver.parts.get(Direction.DOWN.ordinal()).links.add(
            new Part.Link(dimension,firstEmitter.getBlockPos(),Direction.DOWN,null,first.identity));
        secondReceiver.parts.get(Direction.DOWN.ordinal()).links.add(
            new Part.Link(dimension,secondEmitter.getBlockPos(),Direction.DOWN,null,second.identity));
        h.runAtTickTime(45,()->{
            var a=firstReader.parts.get(Direction.DOWN.ordinal()).rows;
            var b=secondReader.parts.get(Direction.DOWN.ordinal()).rows;
            h.assertTrue(a.stream().anyMatch(row->row.value()==17)&&a.stream().noneMatch(row->row.value()==23),
                "First receiver must resolve its coordinate-matched emitter despite duplicate UUID");
            h.assertTrue(b.stream().anyMatch(row->row.value()==23)&&b.stream().noneMatch(row->row.value()==17),
                "Second receiver must resolve its own emitter without cross-network leakage");
            h.succeed();
        });
    }

    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void readingUnloadedTargetDoesNotLoadChunk(GameTestHelper h){
        HostEntity host=host(h,new BlockPos(1,1,1),Kind.INVENTORY_READER,Direction.DOWN);Part p=host.parts.get(0);
        BlockPos distant=new BlockPos(1000000,80,1000000);h.assertTrue(!h.getLevel().hasChunkAt(distant),"Fixture must start unloaded");
        var rows=DataSampler.sample(h.getLevel().getServer(),new NetworkEngine.Ref(host,p),List.of(new Part.Link(h.getLevel().dimension().identifier().toString(),distant,Direction.UP,null,null)),1);
        h.assertTrue(rows.isEmpty()&&!h.getLevel().hasChunkAt(distant),"A read must never force-load a target chunk");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void removedNodeItemRetainsAllEscrow(GameTestHelper h){
        Part p=new Part(Kind.TRANSFER_NODE,Direction.DOWN,OWNER);p.pendingItem=new ItemStack(Items.DIAMOND,17);p.pendingFluid=new FluidStack(Fluids.WATER,500);p.pendingEnergy=1200;
        ItemStack drop=PartItem.stack(p,h.getLevel().registryAccess());
        Part restored=Part.load(drop.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA).copyTag().getCompound("pl_part").orElseGet(CompoundTag::new),h.getLevel().registryAccess());
        h.assertTrue(restored.pendingItem.getCount()==17&&restored.pendingFluid.getAmount()==500&&restored.pendingEnergy==1200,"Breaking a node must preserve item, fluid and energy escrow in its dropped item");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void internalForgingRecipesLoadAndMatchTags(GameTestHelper h){
        var type=net.foundations.pl4.core.CoreRecipes.HAMMER.get();
        h.assertTrue(h.getLevel().getServer().getRecipeManager().getRecipes().stream().filter(r->r.value().getType()==type).count()==6,"Six bundled forging recipes must load");
        Item[] inputs={FoundationsPL4.item("sapphire"),FoundationsPL4.ORE.get().asItem(),Blocks.STONE.asItem(),Items.DIAMOND,Items.REDSTONE,Items.ENDER_PEARL};
        String[] outputs={"sapphiredust","sapphiredust","stoneplate","etchedplate","signallingplate","wirelessplate"};int[] counts={1,2,4,4,4,4};
        for(int i=0;i<inputs.length;i++){
            var recipe=h.getLevel().getServer().getRecipeManager().getRecipeFor(type,new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(inputs[i])),h.getLevel());
            h.assertTrue(recipe.isPresent(),"Missing ingredient tag match: "+inputs[i]);
            var output=recipe.orElseThrow().value().result();
            h.assertTrue(output.is(FoundationsPL4.item(outputs[i]))&&output.getCount()==counts[i],"Incorrect bundled forging result");
        }
        h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void internalRecipeCodecPreservesCountsAndComponents(GameTestHelper h){
        ItemStack output=new ItemStack(Items.EMERALD,4);output.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,net.minecraft.network.chat.Component.literal("Recipe codec fixture"));
        var recipe=new net.foundations.pl4.core.ForgingRecipe(net.minecraft.world.item.crafting.Ingredient.of(Items.DIAMOND),3,output,11,7);
        var codec=net.foundations.pl4.core.CoreRecipes.HAMMER_SERIALIZER.get().codec().codec();
        var ops=net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE,h.getLevel().registryAccess());
        var encoded=codec.encodeStart(ops,recipe).getOrThrow();var decoded=codec.parse(ops,encoded).getOrThrow();
        h.assertTrue(!decoded.matches(new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(Items.DIAMOND,2)),h.getLevel()),"Insufficient input count must not match");
        h.assertTrue(decoded.matches(new net.minecraft.world.item.crafting.SingleRecipeInput(new ItemStack(Items.DIAMOND,3)),h.getLevel()),"Required input count must match");
        h.assertTrue(decoded.processingTicks()==11&&decoded.cooldownTicks()==7&&ItemStack.isSameItemSameComponents(decoded.result(),output),"Recipe fields and result components must survive codec round trip");
        decoded.result().shrink(4);h.assertTrue(decoded.result().getCount()==4,"Returned result stacks must not mutate the recipe");
        encoded.getAsJsonObject().addProperty("input_count",0);h.assertTrue(codec.parse(ops,encoded).result().isEmpty(),"Zero-input forging recipes must be rejected");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void changingForgingRecipeResetsProgress(GameTestHelper h){
        BlockPos pos=new BlockPos(1,1,1);h.setBlock(pos,FoundationsPL4.HAMMER.get());HammerEntity hammer=(HammerEntity)h.getLevel().getBlockEntity(h.absolutePos(pos));
        hammer.inventory.setStackInSlot(0,new ItemStack(Items.DIAMOND));for(int i=0;i<20;i++)HammerEntity.tick(h.getLevel(),h.absolutePos(pos),hammer.getBlockState(),hammer);
        h.assertTrue(hammer.progress==20,"Fixture must begin processing diamond recipe");
        hammer.inventory.setStackInSlot(0,new ItemStack(Items.REDSTONE));HammerEntity.tick(h.getLevel(),h.absolutePos(pos),hammer.getBlockState(),hammer);
        h.assertTrue(hammer.progress==1,"Changing recipe must reset elapsed work");
        for(int i=0;i<100;i++)HammerEntity.tick(h.getLevel(),h.absolutePos(pos),hammer.getBlockState(),hammer);
        h.assertTrue(hammer.inventory.getStackInSlot(1).is(FoundationsPL4.item("signallingplate")),"Changed input must produce the new recipe result");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void sapphireOreDropsGemNormallyAndBlockWithSilkTouch(GameTestHelper h){
        BlockPos local=new BlockPos(1,1,1);h.setBlock(local,FoundationsPL4.ORE.get());BlockPos pos=h.absolutePos(local);
        var state=h.getLevel().getBlockState(pos);ItemStack tool=new ItemStack(Items.DIAMOND_PICKAXE);
        var normal=net.minecraft.world.level.block.Block.getDrops(state,h.getLevel(),pos,null,null,tool);
        h.assertTrue(normal.size()==1&&normal.getFirst().is(FoundationsPL4.item("sapphire")),"Ordinary mining must produce sapphire, not the ore block");
        tool.enchant(h.getLevel().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT).getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH),1);
        var silk=net.minecraft.world.level.block.Block.getDrops(state,h.getLevel(),pos,null,null,tool);
        h.assertTrue(silk.size()==1&&silk.getFirst().is(FoundationsPL4.ORE.get().asItem()),"Silk Touch must preserve the ore block");h.succeed();
    }

    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void creativeEntityTransceiverKeepsItsLink(GameTestHelper h){
        // Vanilla hands creative players' items over as a disposable copy.
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);var hand=net.minecraft.world.InteractionHand.MAIN_HAND;
        ItemStack held=new ItemStack(FoundationsPL4.item("entitytransceiver"));player.setItemInHand(hand,held);
        var stand=h.spawn(net.minecraft.world.entity.EntityTypes.ARMOR_STAND,new BlockPos(2,1,2));
        held.getItem().interactLivingEntity(held.copy(),player,stand,hand);
        Part.Link link=ToolItem.link(player.getItemInHand(hand));
        h.assertTrue(link!=null&&stand.getUUID().equals(link.entity()),"Creative players must be able to bind an entity");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=200)
    public static void redstoneNodeOutputPowersThroughSolidBlocks(GameTestHelper h){
        h.setBlock(new BlockPos(1,1,1),Blocks.REDSTONE_BLOCK);h.setBlock(new BlockPos(5,1,1),Blocks.STONE);h.setBlock(new BlockPos(6,1,1),Blocks.REDSTONE_LAMP);
        host(h,new BlockPos(2,1,1),Kind.REDSTONE_NODE,Direction.WEST);host(h,new BlockPos(3,1,1),Kind.REDSTONE_CABLE,Direction.DOWN);
        HostEntity out=host(h,new BlockPos(4,1,1),Kind.REDSTONE_NODE,Direction.EAST);Part node=out.parts.get(Direction.EAST.ordinal());node.redstoneOutput=true;
        Part saved=Part.load(node.save(h.getLevel().registryAccess(),false),h.getLevel().registryAccess());
        h.assertTrue(saved.redstoneOutput,"Output mode must be saved");
        h.runAtTickTime(60,()->{
            h.assertTrue(node.signal==15,"A node must read the power source it is attached to");
            h.assertTrue(out.output(Direction.WEST)==15&&out.output(Direction.UP)==0,"An output node powers only its attached face");
            h.assertBlockProperty(new BlockPos(6,1,1),net.minecraft.world.level.block.RedstoneLampBlock.LIT,true);
            h.setBlock(new BlockPos(1,1,1),Blocks.AIR);
        });
        h.runAtTickTime(130,()->{
            h.assertTrue(node.signal==0,"Losing the source must clear the network");
            h.assertBlockProperty(new BlockPos(6,1,1),net.minecraft.world.level.block.RedstoneLampBlock.LIT,false);h.succeed();
        });
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=200)
    public static void redstoneNetworkCannotLatchItselfOn(GameTestHelper h){
        // Input and output nodes share one stone block. Only the outside source may keep the network on.
        h.setBlock(new BlockPos(1,1,1),Blocks.STONE);h.setBlock(new BlockPos(1,1,2),Blocks.REDSTONE_BLOCK);
        HostEntity in=host(h,new BlockPos(2,1,1),Kind.REDSTONE_NODE,Direction.WEST);host(h,new BlockPos(2,2,1),Kind.REDSTONE_CABLE,Direction.DOWN);
        HostEntity out=host(h,new BlockPos(1,2,1),Kind.REDSTONE_NODE,Direction.DOWN);Part node=out.parts.get(Direction.DOWN.ordinal());node.redstoneOutput=true;
        h.runAtTickTime(60,()->{h.assertTrue(node.signal==15,"The outside source must turn the network on");h.setBlock(new BlockPos(1,1,2),Blocks.AIR);});
        h.runAtTickTime(130,()->{h.assertTrue(node.signal==0&&in.parts.get(6).signal==0,"A network must not read back its own output");h.succeed();});
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void linkedDevicesReportTheirNetworkStatus(GameTestHelper h){
        Part receiver=host(h,new BlockPos(2,1,2),Kind.DATA_RECEIVER,Direction.DOWN).parts.get(0);
        Part entities=host(h,new BlockPos(5,1,2),Kind.ENTITY_NODE,Direction.DOWN).parts.get(0);
        h.runAtTickTime(45,()->{
            h.assertTrue(receiver.status.startsWith("Connected")&&entities.status.startsWith("Connected"),"Connected devices must not keep waiting for a network");
            h.assertTrue(!entities.rows.isEmpty(),"An unlinked Entity Node counts nearby entities");
            entities.links.add(new Part.Link(h.getLevel().dimension().identifier().toString(),h.absolutePos(new BlockPos(5,1,2)),Direction.UP,UUID.randomUUID(),null));
        });
        h.runAtTickTime(90,()->{h.assertTrue(entities.rows.isEmpty(),"Linking an entity must clear the stale nearby count");h.succeed();});
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void partsReplaceGrassInsteadOfFloatingAboveIt(GameTestHelper h){
        BlockPos grass=new BlockPos(2,2,2);h.setBlock(grass.below(),Blocks.DIRT);h.setBlock(grass,Blocks.SHORT_GRASS);
        var player=h.makeMockPlayer(net.minecraft.world.level.GameType.CREATIVE);var hand=net.minecraft.world.InteractionHand.MAIN_HAND;BlockPos at=h.absolutePos(grass);
        player.setPos(at.getX()+.5,at.getY()+2,at.getZ()+.5);
        ItemStack cable=new ItemStack(FoundationsPL4.PART_ITEMS.get(Kind.DATA_CABLE).get(),2);player.setItemInHand(hand,cable);
        cable.getItem().useOn(new net.minecraft.world.item.context.UseOnContext(player,hand,new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(at),Direction.UP,at,false)));
        h.assertTrue(h.getLevel().getBlockEntity(at) instanceof HostEntity,"Replaceable plants must be replaced like any vanilla placement");
        h.assertTrue(h.getLevel().isEmptyBlock(at.above()),"Nothing may be placed above the clicked plant");h.succeed();
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=200)
    public static void redstoneReceiverModesJudgeEachEmitter(GameTestHelper h){
        HostEntity one=host(h,new BlockPos(2,1,1),Kind.REDSTONE_EMITTER,Direction.WEST),two=host(h,new BlockPos(2,1,5),Kind.REDSTONE_EMITTER,Direction.WEST);
        h.setBlock(new BlockPos(1,1,1),Blocks.REDSTONE_BLOCK);
        int[][] expected={{15,15,0,0},{15,0,15,0},{0,15,0,15}};Part[] receivers=new Part[4];
        for(int mode=0;mode<4;mode++){
            Part receiver=host(h,new BlockPos(6,1,1+mode*2),Kind.REDSTONE_RECEIVER,Direction.DOWN).parts.get(Direction.DOWN.ordinal());receiver.receiverMode=mode;receivers[mode]=receiver;
            for(HostEntity emitter:List.of(one,two))receiver.links.add(new Part.Link(h.getLevel().dimension().identifier().toString(),emitter.getBlockPos(),Direction.WEST,null,emitter.parts.get(Direction.WEST.ordinal()).identity));
        }
        NetworkEngine.invalidate(h.getLevel());
        for(int step=0;step<3;step++){int row=step;h.runAtTickTime(45+step*45,()->{
            for(int mode=0;mode<4;mode++)h.assertTrue(receivers[mode].signal==expected[row][mode],"Receiver mode "+mode+" is wrong in step "+row+": "+receivers[mode].signal);
            if(row==0)h.setBlock(new BlockPos(1,1,5),Blocks.REDSTONE_BLOCK);
            if(row==1){h.setBlock(new BlockPos(1,1,1),Blocks.AIR);h.setBlock(new BlockPos(1,1,5),Blocks.AIR);}
            if(row==2)h.succeed();
        });}
    }
    @PortGameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void signallerFalseModesIgnoreMissingData(GameTestHelper h){
        var low=new net.foundations.pl4.core.SignalRules.Statement(UUID.randomUUID(),"","a",">",5);var high=new net.foundations.pl4.core.SignalRules.Statement(UUID.randomUUID(),"","b",">",5);
        var both=List.of(low,high);
        h.assertTrue(net.foundations.pl4.core.SignalRules.signal(both,false,true,9,s->s==low?1.0:8.0)==9,"ANY false matches one failed condition");
        h.assertTrue(net.foundations.pl4.core.SignalRules.signal(both,true,true,9,s->s==low?1.0:8.0)==0,"ALL false needs every condition to fail");
        h.assertTrue(net.foundations.pl4.core.SignalRules.signal(both,true,true,9,s->1.0)==9,"ALL false matches when every condition fails");
        h.assertTrue(net.foundations.pl4.core.SignalRules.signal(both,false,true,9,s->null)==0,"Missing data is not a false condition");h.succeed();
    }
}
