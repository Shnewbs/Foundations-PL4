package net.foundations.pl4;

import net.minecraft.core.*;
import net.foundations.pl4.compat.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.foundations.pl4.compat.CustomData;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.foundations.pl4.compat.PacketDistributor;

public final class ToolItem extends Item {
    public enum Mode{OPERATOR,BLOCK_LINK,ENTITY_LINK,MONITOR,STORAGE,GUIDE}
    private final Mode mode;
    public ToolItem(Mode m,Properties p){super(p);mode=m;}
    static Part.Link link(ItemStack stack){var data=net.foundations.pl4.compat.PortData.get(stack,DataComponents.CUSTOM_DATA);return data==null||!data.contains("pl_link")?null:Part.Link.load(data.copyTag().getCompound("pl_link"));}
    /** The Wireless Monitor follows the same server switches as Wireless Storage. */
    static boolean monitorAllowed(ServerPlayer player,Part.Link link){
        return PLConfig.WIRELESS.get()&&(PLConfig.CROSS_DIMENSION.get()||player.level.dimension().location().toString().equals(link.dimension()));
    }
    /** PL2's Info mode: clicks describe a part and never change it. */
    static boolean infoMode(ItemStack stack){var data=net.foundations.pl4.compat.PortData.get(stack,DataComponents.CUSTOM_DATA);return data!=null&&data.contains("pl_info");}
    private static void toggleInfo(ItemStack stack){boolean on=!infoMode(stack);CustomData.update(DataComponents.CUSTOM_DATA,stack,t->{if(on)t.putBoolean("pl_info",true);else t.remove("pl_info");});}
    static String info(Part part,int[] network){
        String text=new ItemStack(FoundationsPL4.PART_ITEMS.get(part.kind).get()).getHoverName().getString()+(part.label.isEmpty()?"":" \""+part.label+"\"");
        // Displays read a network without belonging to one, so a size would always be their own.
        if(!part.kind.display())text+=" · "+(network[0]==0?"no network":network[0]+(network[0]==1?" block, ":" blocks, ")+network[1]+(network[1]==1?" part":" parts"));
        return text+(part.signal>0?" · signal "+part.signal:"")+(part.status.isEmpty()?"":" · "+part.status);
    }
    private static void save(ItemStack stack,Part.Link link){CustomData.update(DataComponents.CUSTOM_DATA,stack,t->t.put("pl_link",link.save()));}
    @Override public InteractionResult useOn(UseOnContext c){
        if(!(c.getPlayer() instanceof ServerPlayer player))return InteractionResult.SUCCESS;
        Level level=c.getLevel();BlockPos pos=c.getClickedPos();
        HostEntity host=level.getBlockEntity(pos) instanceof HostEntity h?h:null;
        Part part=host==null?null:host.hit(new BlockHitResult(c.getClickLocation(),c.getClickedFace(),pos,false));
        if(mode==Mode.OPERATOR&&host!=null&&part!=null){
            if(infoMode(c.getItemInHand())){player.displayClientMessage(new net.minecraft.network.chat.TextComponent(info(part,NetworkEngine.size(player.getServer(),part))),true);return InteractionResult.CONSUME;}
            if(!host.canEdit(player)||!level.mayInteract(player,pos))return InteractionResult.FAIL;
            if(player.isShiftKeyDown()){
                host.parts.remove(part.slot());Block.popResource(level,pos,PartItem.savedStack(part,level.registryAccess()));
                if(host.parts.isEmpty())level.removeBlock(pos,false);else {host.changed();if(part.signal>0)NetworkEngine.signalChanged(level,pos);}
            }else if(part.kind.cable()) {
                Direction side=host.cableDirection(new BlockHitResult(c.getClickLocation(),c.getClickedFace(),pos,false));
                part.blockedFaces=net.foundations.pl4.core.ConnectionRules.toggle(part.blockedFaces,side.ordinal());
                boolean blocked=net.foundations.pl4.core.ConnectionRules.blocked(part.blockedFaces,side.ordinal());
                BlockPos adjacent=pos.relative(side);
                if(level.hasChunkAt(adjacent)&&level.getBlockEntity(adjacent) instanceof HostEntity neighbor&&neighbor.canEdit(player)&&level.mayInteract(player,adjacent)) {
                    Part cable=neighbor.parts.get(6);
                    if(cable!=null&&cable.kind==part.kind) {
                        int bit=1<<side.getOpposite().ordinal();
                        cable.blockedFaces=blocked?cable.blockedFaces|bit:cable.blockedFaces&~bit;
                        neighbor.changed();
                    }
                }
                host.changed();
                player.displayClientMessage(new net.minecraft.network.chat.TextComponent(side.getName()+" cable port "+(blocked?"disconnected":"enabled")),true);
            }else PLPackets.open(player,host,part);
            return InteractionResult.CONSUME;
        }
        if(mode==Mode.STORAGE){
            if(player.isShiftKeyDown()){
                if(host==null||part==null||(part.kind!=Kind.NODE&&part.kind!=Kind.TRANSFER_NODE)||!host.canEdit(player)||!level.mayInteract(player,pos))return InteractionResult.FAIL;
                save(c.getItemInHand(),new Part.Link(level.dimension().location().toString(),pos,part.face,null,part.identity));
                player.displayClientMessage(new net.minecraft.network.chat.TextComponent("Wireless Storage bound to inventory Node"),true);
            }else WirelessStorage.open(player,c.getHand());
            return InteractionResult.CONSUME;
        }
        if(mode==Mode.BLOCK_LINK||mode==Mode.MONITOR||mode==Mode.ENTITY_LINK){
            if(player.isShiftKeyDown()){
                save(c.getItemInHand(),new Part.Link(level.dimension().location().toString(),pos,c.getClickedFace(),null,part==null?null:part.identity));
                player.displayClientMessage(new net.minecraft.network.chat.TextComponent("Linked "+pos.toShortString()+" in "+level.dimension().location()),true);return InteractionResult.CONSUME;
            }
            Part.Link link=link(c.getItemInHand());
            if(host!=null&&part!=null&&link!=null&&(part.kind==Kind.ARRAY||part.kind==Kind.ENTITY_NODE||part.kind.receiver())){
                if(!ComponentLinks.add(player,host,part,link)){player.displayClientMessage(new net.minecraft.network.chat.TextComponent("Link rejected: check type, owner, loaded target, dimension policy and free link slots."),true);return InteractionResult.FAIL;}
                host.changed();player.displayClientMessage(new net.minecraft.network.chat.TextComponent("Added link ("+part.links.size()+")"),true);return InteractionResult.CONSUME;
            }
        }
        return use(level,player,c.getHand()).getResult();
    }
    @Override public InteractionResult interactLivingEntity(ItemStack stack,Player player,LivingEntity entity,InteractionHand hand){
        if(mode!=Mode.ENTITY_LINK)return InteractionResult.PASS;
        if(!player.level.isClientSide){save(player.getItemInHand(hand),new Part.Link(entity.level.dimension().location().toString(),entity.blockPosition(),Direction.UP,entity.getUUID(),null));player.displayClientMessage(new net.minecraft.network.chat.TextComponent("Linked "+entity.getName().getString()),true);}return InteractionResult.sidedSuccess(player.level.isClientSide);
    }
    @Override public InteractionResultHolder<ItemStack> use(Level l,Player player,InteractionHand hand){
        ItemStack stack=player.getItemInHand(hand);
        if(player instanceof ServerPlayer sp){
            if(mode==Mode.OPERATOR&&player.isShiftKeyDown()){toggleInfo(stack);sp.displayClientMessage(new net.minecraft.network.chat.TextComponent(infoMode(stack)?"Operator: Info · click a part to read it":"Operator: Default"),true);}
            else if(mode==Mode.GUIDE){CompoundTag tag=new CompoundTag();tag.putBoolean("guide",true);PacketDistributor.sendToPlayer(sp,new PLPackets.Open(BlockPos.ZERO,-1,tag));}
            else if(mode==Mode.STORAGE)WirelessStorage.open(sp,hand);
            else if(mode==Mode.MONITOR){
                Part.Link link=link(stack);boolean opened=false;
                if(link!=null&&!monitorAllowed(sp,link))sp.displayClientMessage(new net.minecraft.network.chat.TextComponent("This server does not allow that wireless link"),true);
                else if(link!=null&&NetworkEngine.loaded(sp.getServer(),link)){
                    var world=NetworkEngine.level(sp.getServer(),link);
                    if(world.getBlockEntity(link.pos()) instanceof HostEntity host&&host.canEdit(player)){
                        Part target=host.parts.values().stream().filter(p->p.identity.equals(link.part())).findFirst().orElse(null);if(target!=null){PLPackets.open(sp,host,target);opened=true;}
                    }
                    if(!opened)sp.displayClientMessage(new net.minecraft.network.chat.TextComponent("No PL4 part at the linked target, or no permission"),true);
                }else sp.displayClientMessage(new net.minecraft.network.chat.TextComponent("Linked target is not loaded"),true);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack,l.isClientSide);
    }
}
