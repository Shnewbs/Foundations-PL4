package net.foundations.pl4;

import net.foundations.pl4.core.*;
import net.minecraft.entity.player.ServerPlayerEntity;

/** Server-resolved page links. Sneak-use always opens the editor instead. */
final class DisplayActions {
    static boolean activate(ServerPlayerEntity player,HostEntity anchor,Part clicked){
        if(!player.getLevel().mayInteract(player,anchor.getBlockPos())||player.isShiftKeyDown()||player.isSpectator()||!clicked.kind.display()||!anchor.canEdit(player)||player.distanceToSqr(net.minecraft.util.math.vector.Vector3d.atCenterOf(anchor.getBlockPos()))>64)return false;
        var controller=DisplayNetworks.controller(anchor,clicked);var host=controller.host();var p=controller.part();
        if(p.displayMode!=DisplayElements.Mode.CUSTOM||p.layoutRevision==Long.MAX_VALUE||!DisplayNetworks.canEditCanvas(player,anchor,clicked))return false;
        var eye=player.getEyePosition(1.0F).subtract(host.getBlockPos().getX(),host.getBlockPos().getY(),host.getBlockPos().getZ());
        var look=player.getLookAngle();DisplayFacing.Frame frame;double ox,oy,oz;
        if(p.hologram()){
            var projection=HologramProjection.forCamera(p.face.ordinal(),p.hologramView,p.kind==Kind.ADVANCED_HOLOGRAM,new HologramProjection.Point(eye.x,eye.y,eye.z));
            frame=projection.frame();ox=projection.centre().x();oy=projection.centre().y();oz=projection.centre().z();
        }else{
            frame=DisplayFacing.frame(p.face.ordinal(),p.displayOutward);double offset=DisplayFacing.planeOffset(p.displayOutward);
            ox=.5+p.face.getStepX()*offset;oy=.5+p.face.getStepY()*offset;oz=.5+p.face.getStepZ()*offset;
        }
        double scale=p.kind==Kind.MINI_DISPLAY?.0018F:.0035F;double halfW=124,halfH=60;
        if(p.kind==Kind.LARGE_DISPLAY){
            var space=DynamicCanvasLayout.large(p.canvasWidth,p.canvasHeight);scale=(float)space.scale();halfW=space.width()/2.0;halfH=space.height()/2.0;
            double right=(p.canvasWidth-1)/2.0,down=(p.canvasHeight-1)/2.0;
            ox+=frame.right().x()*right-frame.up().x()*down;oy+=frame.right().y()*right-frame.up().y()*down;oz+=frame.right().z()*right-frame.up().z()*down;
        }
        double denominator=dot(look.x,look.y,look.z,frame.normal());if(denominator>=-1e-8)return false;
        double distance=dot(ox-eye.x,oy-eye.y,oz-eye.z,frame.normal())/denominator;if(distance<0||distance>8)return false;
        double x=eye.x+look.x*distance-ox,y=eye.y+look.y*distance-oy,z=eye.z+look.z*distance-oz;
        double u=halfW+dot(x,y,z,frame.right())/scale,v=halfH-dot(x,y,z,frame.up())/scale;
        if(u<0||v<0||u>=p.layoutWidth||v>=p.layoutHeight)return false;
        for(int i=p.elements.size()-1;i>=0;i--){var e=p.elements.get(i).spec();
            if(e.page()!=p.displayPage||e.options().hidden()||!e.bounds().contains(u,v))continue;
            // Frontmost visible element owns the hit, even if it has no action.
            int page=e.options().actionPage();if(page<0){
                var pager=DisplayElements.pager(e,rows(p,e));
                if(pager==null||!pager.strip().contains(u,v))return items(player,p,e,u,v)||fluids(player,p,e,u,v);
                int offset=pager.click(u);if(offset==e.offset())return true;
                var elements=new java.util.ArrayList<>(p.elements);elements.set(i,new Part.Element(e.offset(offset)));var d=p.displaySettings();
                DisplayNetworks.applyLayout(host,p,new Part.DisplaySettings(d.label(),d.selected(),d.metric(),d.color(),elements,d.displayMode(),d.displayPage(),d.layoutWidth(),d.layoutHeight(),d.pageNames()),DisplayNetworks.nextLayoutRevision(p));
                return true;
            }
            var s=p.displaySettings();DisplayNetworks.applyLayout(host,p,new Part.DisplaySettings(s.label(),s.selected(),s.metric(),s.color(),s.elements(),s.displayMode(),page,s.layoutWidth(),s.layoutHeight(),s.pageNames()),DisplayNetworks.nextLayoutRevision(p));
            return true;
        }
        return false;
    }
    /** PL2 storage screens: an empty hand takes the clicked stack, a held stack is put into the network. */
    private static boolean items(ServerPlayerEntity player,Part p,DisplayElements.Spec e,double u,double v){
        if(e.type()!=DisplayElements.Type.INVENTORY&&e.type()!=DisplayElements.Type.ITEM||!e.asset().trim().isEmpty())return false;
        Part reader=DisplayNetworks.source(p,e.reader());if(reader==null||reader.kind!=Kind.INVENTORY_READER)return false;
        var rows=rows(p,e);
        var wanted=net.minecraft.item.ItemStack.EMPTY;
        for(var draw:DisplayElements.plan(e,rows).draws())if(draw instanceof DisplayElements.Icon icon&&icon.rect().contains(u,v)){wanted=rows.get(icon.sample()).item();break;}
        var held=player.getMainHandItem();
        // A single-item picture accepts only that item; the grid accepts anything the network does.
        if(held.isEmpty()?wanted.isEmpty():e.type()==DisplayElements.Type.ITEM&&(wanted.isEmpty()||held.getItem()!=wanted.getItem()))return false;
        var binding=WirelessStorage.displayBinding(player,reader);if(binding==null)return false;
        player.displayClientMessage(new net.minecraft.util.text.StringTextComponent(WirelessStorage.displayClick(player,binding,held,wanted)),true);
        return true;
    }
    private static java.util.List<Part.Row> rows(Part p,DisplayElements.Spec e){return e.reader().trim().isEmpty()?p.rows:p.sourceRows.getOrDefault(e.reader(),java.util.List.of());}
    private static boolean fluids(ServerPlayerEntity player,Part p,DisplayElements.Spec e,double u,double v){
        if(e.type()!=DisplayElements.Type.FLUID_GRID&&e.type()!=DisplayElements.Type.FLUID||!e.asset().trim().isEmpty()||!DisplayFluids.handles(player.getMainHandItem()))return false;
        Part reader=DisplayNetworks.source(p,e.reader());if(reader==null||reader.kind!=Kind.FLUID_READER)return false;
        var rows=rows(p,e);
        for(var draw:DisplayElements.plan(e,rows).draws())if(draw instanceof DisplayElements.Liquid liquid&&liquid.rect().contains(u,v)){
            player.displayClientMessage(new net.minecraft.util.text.StringTextComponent(DisplayFluids.click(player,reader,rows.get(liquid.sample()).fluid())),true);
            return true;
        }
        if(player.getMainHandItem().getItem()==net.minecraft.item.Items.BUCKET)return false;
        player.displayClientMessage(new net.minecraft.util.text.StringTextComponent(DisplayFluids.click(player,reader,net.minecraftforge.fluids.FluidStack.EMPTY)),true);
        return true;
    }
    private static double dot(double x,double y,double z,DisplayFacing.Vector v){return x*v.x()+y*v.y()+z*v.z();}
    private DisplayActions(){}
}
