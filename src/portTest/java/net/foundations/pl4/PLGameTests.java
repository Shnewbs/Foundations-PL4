package net.foundations.pl4;

import java.util.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.Direction;
import net.foundations.pl4.compat.scenarios.BeforeBatch;
import net.foundations.pl4.compat.scenarios.GameTest;
import net.foundations.pl4.compat.scenarios.GameTestHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.block.Blocks;
import net.minecraft.tileentity.ChestTileEntity;
import net.minecraft.fluid.Fluids;
import net.foundations.pl4.compat.scenarios.RegisterGameTestsEvent;
import net.foundations.pl4.compat.scenarios.PrefixGameTestTemplate;
import net.foundations.pl4.compat.Capabilities;
import net.minecraftforge.fluids.FluidStack;

@PrefixGameTestTemplate(false)
public final class PLGameTests {
    /** CI-only isolation: transient test values must not race Forge's autosave file watcher.
     * Normal server configuration remains file-backed; no fixture assertions are relaxed. */
    @net.foundations.pl4.compat.scenarios.BeforeBatch(batch="defaultBatch")
    public static void isolatedConfig(net.minecraft.world.server.ServerWorld level){
        if(!Boolean.getBoolean("foundations_pl4.isolatedGameTestConfig"))return;
        var memory=com.electronwill.nightconfig.core.CommentedConfig.inMemory();
        PLConfig.SPEC.correct(memory);PLConfig.SPEC.setConfig(memory);
    }

    private static final UUID OWNER=UUID.fromString("aaaa0000-0000-0000-0000-000000000001");
    public static void register(RegisterGameTestsEvent e){e.register(PLGameTests.class);e.register(R5GameTests.class);e.register(R6GameTests.class);e.register(R7GameTests.class);e.register(R8GameTests.class);e.register(R9GameTests.class);e.register(R10GameTests.class);e.register(R11GameTests.class);e.register(R13GameTests.class);e.register(R16GameTests.class);e.register(PerformanceGameTests.class);e.register(EnergyIntegrationGameTests.class);e.register(VersionConfigGameTests.class);e.register(PortWorldgenGameTests.class);}
    private static HostEntity host(GameTestHelper h,BlockPos p,Kind kind,Direction face){
        h.setBlock(p,FoundationsPL4.HOST.get());HostEntity host=(HostEntity)h.getBlockEntity(p);host.parts.put(net.foundations.pl4.core.MultipartTopology.slot(kind,face.ordinal()),new Part(kind,face,OWNER));
        // R5 fixtures explicitly include a centre cable: adjacent face devices are not implicit wires.
        if(!kind.cable())host.parts.put(6,new Part(kind.redstone()?Kind.REDSTONE_CABLE:Kind.DATA_CABLE,Direction.DOWN,OWNER));
        host.changed();return host;
    }
    private static ChestTileEntity chest(GameTestHelper h,BlockPos p){h.setBlock(p,Blocks.CHEST);return (ChestTileEntity)h.getBlockEntity(p);}
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void hammerConservesItemsAndBlocksFullOutput(GameTestHelper h){
        BlockPos p=new BlockPos(1,1,1);h.setBlock(p,FoundationsPL4.HAMMER.get());HammerEntity hammer=(HammerEntity)h.getBlockEntity(p);
        hammer.inventory.setStackInSlot(0,new ItemStack(Blocks.STONE,2));
        for(int i=0;i<101;i++)HammerEntity.tick(h.getLevel(),h.absolutePos(p),hammer.getBlockState(),hammer);
        net.foundations.pl4.compat.PortAssertions.check(hammer.inventory.getStackInSlot(0).getCount()==1,"Hammer must consume exactly one stone");
        net.foundations.pl4.compat.PortAssertions.check(hammer.inventory.getStackInSlot(1).getCount()==4,"Hammer must produce four stone plates");
        hammer.inventory.setStackInSlot(1,new ItemStack(FoundationsPL4.item("stoneplate"),64));hammer.cooldown=0;
        for(int i=0;i<150;i++)HammerEntity.tick(h.getLevel(),h.absolutePos(p),hammer.getBlockState(),hammer);
        net.foundations.pl4.compat.PortAssertions.check(hammer.inventory.getStackInSlot(0).getCount()==1,"Full output must not consume input");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void hammerAutomationCannotExtractInput(GameTestHelper h){
        BlockPos p=new BlockPos(1,1,1);h.setBlock(p,FoundationsPL4.HAMMER.get());HammerEntity hammer=(HammerEntity)h.getBlockEntity(p);
        hammer.inventory.setStackInSlot(0,new ItemStack(Items.DIAMOND));
        var capability=net.foundations.pl4.compat.PortCapabilities.get(h.getLevel(),Capabilities.ItemHandler.BLOCK,h.absolutePos(p),Direction.UP);
        net.foundations.pl4.compat.PortAssertions.check(capability!=null,"Item capability must exist");
        net.foundations.pl4.compat.PortAssertions.check(capability.extractItem(0,1,false).isEmpty(),"Automation must not extract hammer input");
        net.foundations.pl4.compat.PortAssertions.check(capability.insertItem(1,new ItemStack(Items.DIAMOND),false).getCount()==1,"Automation must not insert output");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void persistentEscrowRoundTrip(GameTestHelper h){
        Part p=new Part(Kind.TRANSFER_NODE,Direction.WEST,OWNER);p.pendingItem=new ItemStack(Items.DIAMOND,17);p.pendingFluid=new FluidStack(Fluids.WATER,725);p.pendingEnergy=12345;p.transferMode=2;p.filter="#c:gems/diamond";
        p.links.add(new Part.Link("minecraft:overworld",new BlockPos(4,80,9),Direction.NORTH,null,UUID.randomUUID()));
        Part restored=Part.load(p.save(h.getLevel().registryAccess(),false),h.getLevel().registryAccess());
        net.foundations.pl4.compat.PortAssertions.check(restored.identity.equals(p.identity)&&restored.owner.equals(OWNER),"Identity and owner must persist");
        net.foundations.pl4.compat.PortAssertions.check(restored.pendingItem.getCount()==17&&restored.pendingFluid.getAmount()==725&&restored.pendingEnergy==12345,"All pending resources must persist");
        net.foundations.pl4.compat.PortAssertions.check(restored.links.equals(p.links)&&restored.transferMode==2&&restored.filter.equals(p.filter),"Links and settings must persist");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void transferItemsConservesSeventeenDiamonds(GameTestHelper h){
        ChestTileEntity from=chest(h,new BlockPos(1,1,1)),to=chest(h,new BlockPos(5,1,1));from.setItem(0,new ItemStack(Items.DIAMOND,17));
        HostEntity a=host(h,new BlockPos(2,1,1),Kind.TRANSFER_NODE,Direction.WEST),b=host(h,new BlockPos(4,1,1),Kind.TRANSFER_NODE,Direction.EAST);
        Part pa=a.parts.get(Direction.WEST.ordinal()),pb=b.parts.get(Direction.EAST.ordinal());pa.transferMode=2;pb.transferMode=1;
        TransferEngine.run(h.getLevel().getServer(),List.of(new NetworkEngine.Ref(a,pa),new NetworkEngine.Ref(b,pb)));
        net.foundations.pl4.compat.PortAssertions.check(from.getItem(0).isEmpty()&&(to.getItem(0).getItem()==Items.DIAMOND)&&to.getItem(0).getCount()==17,"Exactly seventeen diamonds must arrive");
        net.foundations.pl4.compat.PortAssertions.check(pa.pendingItem.isEmpty(),"Escrow must clear after successful delivery");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void fullDestinationDoesNotExtract(GameTestHelper h){
        ChestTileEntity from=chest(h,new BlockPos(1,1,1)),to=chest(h,new BlockPos(5,1,1));from.setItem(0,new ItemStack(Items.DIAMOND,17));for(int i=0;i<to.getContainerSize();i++)to.setItem(i,new ItemStack(Items.COBBLESTONE,64));
        HostEntity a=host(h,new BlockPos(2,1,1),Kind.TRANSFER_NODE,Direction.WEST),b=host(h,new BlockPos(4,1,1),Kind.TRANSFER_NODE,Direction.EAST);
        Part pa=a.parts.get(Direction.WEST.ordinal()),pb=b.parts.get(Direction.EAST.ordinal());pa.transferMode=2;pb.transferMode=1;
        TransferEngine.run(h.getLevel().getServer(),List.of(new NetworkEngine.Ref(a,pa),new NetworkEngine.Ref(b,pb)));
        net.foundations.pl4.compat.PortAssertions.check(from.getItem(0).getCount()==17&&pa.pendingItem.isEmpty(),"A full destination must not remove source contents");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void restoredEscrowRetriesWithoutReextracting(GameTestHelper h){
        ChestTileEntity from=chest(h,new BlockPos(1,1,1)),to=chest(h,new BlockPos(5,1,1));from.setItem(0,new ItemStack(Items.DIAMOND,11));
        HostEntity a=host(h,new BlockPos(2,1,1),Kind.TRANSFER_NODE,Direction.WEST),b=host(h,new BlockPos(4,1,1),Kind.TRANSFER_NODE,Direction.EAST);
        Part pa=a.parts.get(Direction.WEST.ordinal()),pb=b.parts.get(Direction.EAST.ordinal());pa.transferMode=2;pb.transferMode=1;pa.pendingItem=new ItemStack(Items.DIAMOND,6);
        TransferEngine.run(h.getLevel().getServer(),List.of(new NetworkEngine.Ref(a,pa),new NetworkEngine.Ref(b,pb)));
        net.foundations.pl4.compat.PortAssertions.check(from.getItem(0).getCount()==11&&to.getItem(0).getCount()==6&&pa.pendingItem.isEmpty(),"Retry must deliver only escrow without extracting again");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void readerCountsAndFilters(GameTestHelper h){
        ChestTileEntity chest=chest(h,new BlockPos(1,1,1));chest.setItem(0,new ItemStack(Items.DIAMOND,17));chest.setItem(1,new ItemStack(Items.IRON_INGOT,32));
        HostEntity host=host(h,new BlockPos(2,1,1),Kind.INVENTORY_READER,Direction.WEST);Part p=host.parts.get(Direction.WEST.ordinal());p.filter="minecraft:diamond";
        var ref=new NetworkEngine.Ref(host,p);var rows=DataSampler.sample(h.getLevel().getServer(),ref,List.of(ref.adjacent()),1);
        net.foundations.pl4.compat.PortAssertions.check(rows.size()==1&&rows.get(0).value()==17,"Reader must apply item filter and preserve count");
        p.whitelist=false;rows=DataSampler.sample(h.getLevel().getServer(),ref,List.of(ref.adjacent()),1);
        net.foundations.pl4.compat.PortAssertions.check(rows.size()==1&&rows.get(0).value()==32,"Exclusion filter must invert");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void networkUpdatesLiveDisplay(GameTestHelper h){
        ChestTileEntity chest=chest(h,new BlockPos(1,1,1));chest.setItem(0,new ItemStack(Items.DIAMOND,17));
        host(h,new BlockPos(2,1,1),Kind.NODE,Direction.WEST);host(h,new BlockPos(3,1,1),Kind.DATA_CABLE,Direction.DOWN);host(h,new BlockPos(4,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        HostEntity screen=host(h,new BlockPos(5,1,1),Kind.DISPLAY,Direction.DOWN);Part display=screen.parts.get(7+Direction.DOWN.ordinal());
        h.runAtTickTime(45,()->{net.foundations.pl4.compat.PortAssertions.check(display.rows.stream().anyMatch(r->r.key().equals("minecraft:diamond")&&r.value()==17),"Display must receive reader data across connected hosts");h.succeed();});
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void upstreamCraftingRecipesLoad(GameTestHelper h){
        String[] ids={"plguide","datacable","redstonecable","inforeader","inventoryreader","fluidreader","energyreader","networkreader","hammer","node","array","entitynode","transfernode","displayscreen","minidisplay","largedisplayscreen","holographicdisplay","advancedholographicdisplay","dataemitter","datareceiver","redstoneemitter","redstonereceiver","redstonenode","redstonesignaller","clock","operator","transceiver","entitytransceiver","wirelessstorage"};
        for(String id:ids)net.foundations.pl4.compat.PortAssertions.check(h.getLevel().getRecipeManager().byKey(FoundationsPL4.id(id)).isPresent(),"Missing original recipe: "+id);h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void wirelessOwnerLinkCarriesData(GameTestHelper h){
        chest(h,new BlockPos(1,1,1)).setItem(0,new ItemStack(Items.DIAMOND,17));host(h,new BlockPos(2,1,1),Kind.NODE,Direction.WEST);
        HostEntity emitter=host(h,new BlockPos(3,1,1),Kind.DATA_EMITTER,Direction.DOWN),receiver=host(h,new BlockPos(6,1,1),Kind.DATA_RECEIVER,Direction.DOWN),reader=host(h,new BlockPos(7,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        Part ep=emitter.parts.get(0),rp=receiver.parts.get(0),read=reader.parts.get(0);
        rp.links.add(new Part.Link(h.getLevel().dimension().location().toString(),emitter.getBlockPos(),Direction.DOWN,null,ep.identity));
        h.runAtTickTime(45,()->{net.foundations.pl4.compat.PortAssertions.check(read.rows.stream().anyMatch(r->r.value()==17),"Owned wireless link must carry reader data");h.succeed();});
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void wirelessRejectsDifferentOwner(GameTestHelper h){
        chest(h,new BlockPos(1,1,1)).setItem(0,new ItemStack(Items.DIAMOND,17));host(h,new BlockPos(2,1,1),Kind.NODE,Direction.WEST);
        HostEntity emitter=host(h,new BlockPos(3,1,1),Kind.DATA_EMITTER,Direction.DOWN),receiver=host(h,new BlockPos(6,1,1),Kind.DATA_RECEIVER,Direction.DOWN),reader=host(h,new BlockPos(7,1,1),Kind.INVENTORY_READER,Direction.DOWN);
        Part ep=emitter.parts.get(0),rp=receiver.parts.get(0),read=reader.parts.get(0);ep.owner=UUID.randomUUID();
        rp.links.add(new Part.Link(h.getLevel().dimension().location().toString(),emitter.getBlockPos(),Direction.DOWN,null,ep.identity));
        h.runAtTickTime(45,()->{net.foundations.pl4.compat.PortAssertions.check(read.rows.isEmpty(),"Forged cross-owner link must be ignored");h.succeed();});
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void readingUnloadedTargetDoesNotLoadChunk(GameTestHelper h){
        HostEntity host=host(h,new BlockPos(1,1,1),Kind.INVENTORY_READER,Direction.DOWN);Part p=host.parts.get(0);
        BlockPos distant=new BlockPos(1000000,80,1000000);net.foundations.pl4.compat.PortAssertions.check(!h.getLevel().hasChunkAt(distant),"Fixture must start unloaded");
        var rows=DataSampler.sample(h.getLevel().getServer(),new NetworkEngine.Ref(host,p),List.of(new Part.Link(h.getLevel().dimension().location().toString(),distant,Direction.UP,null,null)),1);
        net.foundations.pl4.compat.PortAssertions.check(rows.isEmpty()&&!h.getLevel().hasChunkAt(distant),"A read must never force-load a target chunk");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void removedNodeItemRetainsAllEscrow(GameTestHelper h){
        Part p=new Part(Kind.TRANSFER_NODE,Direction.DOWN,OWNER);p.pendingItem=new ItemStack(Items.DIAMOND,17);p.pendingFluid=new FluidStack(Fluids.WATER,500);p.pendingEnergy=1200;
        ItemStack drop=PartItem.stack(p,h.getLevel().registryAccess());
        Part restored=Part.load(net.foundations.pl4.compat.PortData.get(drop,net.foundations.pl4.compat.DataComponents.CUSTOM_DATA).copyTag().getCompound("pl_part"),h.getLevel().registryAccess());
        net.foundations.pl4.compat.PortAssertions.check(restored.pendingItem.getCount()==17&&restored.pendingFluid.getAmount()==500&&restored.pendingEnergy==1200,"Breaking a node must preserve item, fluid and energy escrow in its dropped item");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void internalForgingRecipesLoadAndMatchTags(GameTestHelper h){
        var type=net.foundations.pl4.core.CoreRecipes.HAMMER.get();
        net.foundations.pl4.compat.PortAssertions.check(h.getLevel().getRecipeManager().getAllRecipesFor(type).size()==6,"Six bundled forging recipes must load");
        Item[] inputs={FoundationsPL4.item("sapphire"),FoundationsPL4.ORE.get().asItem(),Blocks.STONE.asItem(),Items.DIAMOND,Items.REDSTONE,Items.ENDER_PEARL};
        String[] outputs={"sapphiredust","sapphiredust","stoneplate","etchedplate","signallingplate","wirelessplate"};int[] counts={1,2,4,4,4,4};
        for(int i=0;i<inputs.length;i++){
            var recipe=h.getLevel().getRecipeManager().getRecipeFor(type,new net.foundations.pl4.compat.SingleRecipeInput(new ItemStack(inputs[i])),h.getLevel());
            net.foundations.pl4.compat.PortAssertions.check(recipe.isPresent(),"Missing ingredient tag match: "+inputs[i]);
            var output=recipe.orElseThrow().value().result();
            net.foundations.pl4.compat.PortAssertions.check((output.getItem()==FoundationsPL4.item(outputs[i]))&&output.getCount()==counts[i],"Incorrect bundled forging result");
        }
        h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void internalRecipeCodecPreservesCountsAndComponents(GameTestHelper h){
        ItemStack output=new ItemStack(Items.EMERALD,4);net.foundations.pl4.compat.PortData.set(output,net.foundations.pl4.compat.DataComponents.CUSTOM_NAME,new net.minecraft.util.text.StringTextComponent("IRecipe codec fixture"));
        var recipe=new net.foundations.pl4.core.ForgingRecipe(net.minecraft.item.crafting.Ingredient.of(Items.DIAMOND),3,output,11,7);
        var codec=net.foundations.pl4.core.CoreRecipes.HAMMER_SERIALIZER.get().codec().codec();
        var ops=com.mojang.serialization.JsonOps.INSTANCE;
        var encoded=codec.encodeStart(ops,recipe).getOrThrow(false,message->{throw new IllegalArgumentException(message);});var decoded=codec.parse(ops,encoded).getOrThrow(false,message->{throw new IllegalArgumentException(message);});
        net.foundations.pl4.compat.PortAssertions.check(!decoded.matches(new net.foundations.pl4.compat.SingleRecipeInput(new ItemStack(Items.DIAMOND,2)),h.getLevel()),"Insufficient input count must not match");
        net.foundations.pl4.compat.PortAssertions.check(decoded.matches(new net.foundations.pl4.compat.SingleRecipeInput(new ItemStack(Items.DIAMOND,3)),h.getLevel()),"Required input count must match");
        net.foundations.pl4.compat.PortAssertions.check(decoded.processingTicks()==11&&decoded.cooldownTicks()==7&&net.foundations.pl4.compat.PortData.sameItem(decoded.result(),output),"IRecipe fields and result components must survive codec round trip");
        decoded.result().shrink(4);net.foundations.pl4.compat.PortAssertions.check(decoded.result().getCount()==4,"Returned result stacks must not mutate the recipe");
        encoded.getAsJsonObject().addProperty("input_count",0);net.foundations.pl4.compat.PortAssertions.check(codec.parse(ops,encoded).result().isEmpty(),"Zero-input forging recipes must be rejected");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void changingForgingRecipeResetsProgress(GameTestHelper h){
        BlockPos pos=new BlockPos(1,1,1);h.setBlock(pos,FoundationsPL4.HAMMER.get());HammerEntity hammer=(HammerEntity)h.getBlockEntity(pos);
        hammer.inventory.setStackInSlot(0,new ItemStack(Items.DIAMOND));for(int i=0;i<20;i++)HammerEntity.tick(h.getLevel(),h.absolutePos(pos),hammer.getBlockState(),hammer);
        net.foundations.pl4.compat.PortAssertions.check(hammer.progress==20,"Fixture must begin processing diamond recipe");
        hammer.inventory.setStackInSlot(0,new ItemStack(Items.REDSTONE));HammerEntity.tick(h.getLevel(),h.absolutePos(pos),hammer.getBlockState(),hammer);
        net.foundations.pl4.compat.PortAssertions.check(hammer.progress==1,"Changing recipe must reset elapsed work");
        for(int i=0;i<100;i++)HammerEntity.tick(h.getLevel(),h.absolutePos(pos),hammer.getBlockState(),hammer);
        net.foundations.pl4.compat.PortAssertions.check((hammer.inventory.getStackInSlot(1).getItem()==FoundationsPL4.item("signallingplate")),"Changed input must produce the new recipe result");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void creativeEntityTransceiverKeepsItsLink(GameTestHelper h){
        // Vanilla hands creative players' items over as a disposable copy.
        var player=net.minecraftforge.common.util.FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(OWNER,"PL4-Place-Test"));var hand=net.minecraft.util.Hand.MAIN_HAND;
        ItemStack held=new ItemStack(FoundationsPL4.item("entitytransceiver"));player.setItemInHand(hand,held);
        var stand=new net.minecraft.entity.item.ArmorStandEntity(h.getLevel(),0,64,0);
        held.getItem().interactLivingEntity(held.copy(),player,stand,hand);
        Part.Link link=ToolItem.link(player.getItemInHand(hand));
        net.foundations.pl4.compat.PortAssertions.check(link!=null&&stand.getUUID().equals(link.entity()),"Creative players must be able to bind an entity");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=200)
    public static void redstoneNodeOutputPowersThroughSolidBlocks(GameTestHelper h){
        h.setBlock(new BlockPos(1,1,1),Blocks.REDSTONE_BLOCK);h.setBlock(new BlockPos(5,1,1),Blocks.STONE);h.setBlock(new BlockPos(6,1,1),Blocks.REDSTONE_LAMP);
        host(h,new BlockPos(2,1,1),Kind.REDSTONE_NODE,Direction.WEST);host(h,new BlockPos(3,1,1),Kind.REDSTONE_CABLE,Direction.DOWN);
        HostEntity out=host(h,new BlockPos(4,1,1),Kind.REDSTONE_NODE,Direction.EAST);Part node=out.parts.get(Direction.EAST.ordinal());node.redstoneOutput=true;
        Part saved=Part.load(node.save(h.getLevel().registryAccess(),false),h.getLevel().registryAccess());
        net.foundations.pl4.compat.PortAssertions.check(saved.redstoneOutput,"Output mode must be saved");
        h.runAtTickTime(60,()->{
            net.foundations.pl4.compat.PortAssertions.check(node.signal==15,"A node must read the power source it is attached to");
            net.foundations.pl4.compat.PortAssertions.check(out.output(Direction.WEST)==15&&out.output(Direction.UP)==0,"An output node powers only its attached face");
            net.foundations.pl4.compat.PortAssertions.check(h.getLevel().getBlockState(h.absolutePos(new BlockPos(6,1,1))).getValue(net.minecraft.state.properties.BlockStateProperties.LIT)==true,"The lamp behind the stone must be lit");
            h.setBlock(new BlockPos(1,1,1),Blocks.AIR);
        });
        h.runAtTickTime(130,()->{
            net.foundations.pl4.compat.PortAssertions.check(node.signal==0,"Losing the source must clear the network");
            net.foundations.pl4.compat.PortAssertions.check(h.getLevel().getBlockState(h.absolutePos(new BlockPos(6,1,1))).getValue(net.minecraft.state.properties.BlockStateProperties.LIT)==false,"The lamp behind the stone must be off");h.succeed();
        });
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=200)
    public static void redstoneNetworkCannotLatchItselfOn(GameTestHelper h){
        // Input and output nodes share one stone block. Only the outside source may keep the network on.
        h.setBlock(new BlockPos(1,1,1),Blocks.STONE);h.setBlock(new BlockPos(1,1,2),Blocks.REDSTONE_BLOCK);
        HostEntity in=host(h,new BlockPos(2,1,1),Kind.REDSTONE_NODE,Direction.WEST);host(h,new BlockPos(2,2,1),Kind.REDSTONE_CABLE,Direction.DOWN);
        HostEntity out=host(h,new BlockPos(1,2,1),Kind.REDSTONE_NODE,Direction.DOWN);Part node=out.parts.get(Direction.DOWN.ordinal());node.redstoneOutput=true;
        h.runAtTickTime(60,()->{net.foundations.pl4.compat.PortAssertions.check(node.signal==15,"The outside source must turn the network on");h.setBlock(new BlockPos(1,1,2),Blocks.AIR);});
        h.runAtTickTime(130,()->{net.foundations.pl4.compat.PortAssertions.check(node.signal==0&&in.parts.get(6).signal==0,"A network must not read back its own output");h.succeed();});
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=100)
    public static void linkedDevicesReportTheirNetworkStatus(GameTestHelper h){
        Part receiver=host(h,new BlockPos(2,1,2),Kind.DATA_RECEIVER,Direction.DOWN).parts.get(0);
        Part entities=host(h,new BlockPos(5,1,2),Kind.ENTITY_NODE,Direction.DOWN).parts.get(0);
        h.runAtTickTime(45,()->{
            net.foundations.pl4.compat.PortAssertions.check(receiver.status.startsWith("Connected")&&entities.status.startsWith("Connected"),"Connected devices must not keep waiting for a network");
            net.foundations.pl4.compat.PortAssertions.check(!entities.rows.isEmpty(),"An unlinked Entity Node counts nearby entities");
            entities.links.add(new Part.Link(h.getLevel().dimension().location().toString(),h.absolutePos(new BlockPos(5,1,2)),Direction.UP,UUID.randomUUID(),null));
        });
        h.runAtTickTime(90,()->{net.foundations.pl4.compat.PortAssertions.check(entities.rows.isEmpty(),"Linking an entity must clear the stale nearby count");h.succeed();});
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void partsReplaceGrassInsteadOfFloatingAboveIt(GameTestHelper h){
        BlockPos grass=new BlockPos(2,2,2);h.setBlock(grass.below(),Blocks.DIRT);h.setBlock(grass,Blocks.GRASS);
        var player=net.minecraftforge.common.util.FakePlayerFactory.get(h.getLevel(),new com.mojang.authlib.GameProfile(OWNER,"PL4-Place-Test"));var hand=net.minecraft.util.Hand.MAIN_HAND;BlockPos at=h.absolutePos(grass);
        player.setPos(at.getX()+.5,at.getY()+2,at.getZ()+.5);
        ItemStack cable=new ItemStack(FoundationsPL4.PART_ITEMS.get(Kind.DATA_CABLE).get(),2);player.setItemInHand(hand,cable);
        cable.getItem().useOn(new net.minecraft.item.ItemUseContext(player,hand,new net.minecraft.util.math.BlockRayTraceResult(new net.minecraft.util.math.vector.Vector3d(at.getX()+.5,at.getY()+.5,at.getZ()+.5),Direction.UP,at,false)));
        net.foundations.pl4.compat.PortAssertions.check(h.getLevel().getBlockEntity(at) instanceof HostEntity,"Replaceable plants must be replaced like any vanilla placement");
        net.foundations.pl4.compat.PortAssertions.check(h.getLevel().isEmptyBlock(at.above()),"Nothing may be placed above the clicked plant");h.succeed();
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID,timeoutTicks=200)
    public static void redstoneReceiverModesJudgeEachEmitter(GameTestHelper h){
        HostEntity one=host(h,new BlockPos(2,1,1),Kind.REDSTONE_EMITTER,Direction.WEST),two=host(h,new BlockPos(2,1,5),Kind.REDSTONE_EMITTER,Direction.WEST);
        h.setBlock(new BlockPos(1,1,1),Blocks.REDSTONE_BLOCK);
        int[][] expected={{15,15,0,0},{15,0,15,0},{0,15,0,15}};Part[] receivers=new Part[4];
        for(int mode=0;mode<4;mode++){
            Part receiver=host(h,new BlockPos(6,1,1+mode*2),Kind.REDSTONE_RECEIVER,Direction.DOWN).parts.get(Direction.DOWN.ordinal());receiver.receiverMode=mode;receivers[mode]=receiver;
            for(HostEntity emitter:List.of(one,two))receiver.links.add(new Part.Link(h.getLevel().dimension().location().toString(),emitter.getBlockPos(),Direction.WEST,null,emitter.parts.get(Direction.WEST.ordinal()).identity));
        }
        NetworkEngine.invalidate(h.getLevel());
        for(int step=0;step<3;step++){int row=step;h.runAtTickTime(45+step*45,()->{
            for(int mode=0;mode<4;mode++)net.foundations.pl4.compat.PortAssertions.check(receivers[mode].signal==expected[row][mode],"Receiver mode "+mode+" is wrong in step "+row+": "+receivers[mode].signal);
            if(row==0)h.setBlock(new BlockPos(1,1,5),Blocks.REDSTONE_BLOCK);
            if(row==1){h.setBlock(new BlockPos(1,1,1),Blocks.AIR);h.setBlock(new BlockPos(1,1,5),Blocks.AIR);}
            if(row==2)h.succeed();
        });}
    }
    @GameTest(template="empty",templateNamespace=FoundationsPL4.ID)
    public static void signallerFalseModesIgnoreMissingData(GameTestHelper h){
        var low=new net.foundations.pl4.core.SignalRules.Statement(UUID.randomUUID(),"","a",">",5);var high=new net.foundations.pl4.core.SignalRules.Statement(UUID.randomUUID(),"","b",">",5);
        var both=List.of(low,high);
        net.foundations.pl4.compat.PortAssertions.check(net.foundations.pl4.core.SignalRules.signal(both,false,true,9,s->s==low?1.0:8.0)==9,"ANY false matches one failed condition");
        net.foundations.pl4.compat.PortAssertions.check(net.foundations.pl4.core.SignalRules.signal(both,true,true,9,s->s==low?1.0:8.0)==0,"ALL false needs every condition to fail");
        net.foundations.pl4.compat.PortAssertions.check(net.foundations.pl4.core.SignalRules.signal(both,true,true,9,s->1.0)==9,"ALL false matches when every condition fails");
        net.foundations.pl4.compat.PortAssertions.check(net.foundations.pl4.core.SignalRules.signal(both,false,true,9,s->null)==0,"Missing data is not a false condition");h.succeed();
    }
}
