package net.foundations.pl4.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.foundations.pl4.*;
import net.foundations.pl4.core.HammerMotion;

/** Original 176x143 container texture and slot positions; status text occupies the unused separator. */
public final class HammerScreen extends AbstractContainerScreen<HammerMenu> {
    private static final Identifier TEXTURE=FoundationsPL4.id("textures/gui/hammer.png");
    public HammerScreen(HammerMenu menu,Inventory inventory,Component title){
        super(menu,inventory,title,176,143);titleLabelY=6;
    }
    @Override public void extractContents(GuiGraphicsExtractor g,int mouseX,int mouseY,float partial){
        g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos,topPos,0,0,imageWidth,imageHeight,256,256);
        int pixels=HammerMotion.progressPixels(menu.progress(),menu.duration());
        if(pixels>0)g.blit(net.minecraft.client.renderer.RenderPipelines.GUI_TEXTURED,TEXTURE,leftPos+76,topPos+24,176,0,pixels,16,256,256);
        super.extractContents(g,mouseX,mouseY,partial);
    }
    @Override protected void extractLabels(GuiGraphicsExtractor g,int mouseX,int mouseY){
        g.text(font,title,(imageWidth-font.width(title))/2,6,0xFF404040,false);
        String key=switch(menu.status()){case 1->"working";case 2->"cooldown";case 3->"output_full";case 4->"headroom";case 5->"no_recipe";default->"idle";};
        Component status=Component.translatable("gui.foundations_pl4.hammer."+key);
        g.text(font,status,(imageWidth-font.width(status))/2,45,menu.status()==4?0xFF993333:0xFF404040,false);
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mouseX,int mouseY,float partial){
        // Native AbstractContainerScreen performs the background pass BEFORE extractBackground/slots.
        super.extractRenderState(g,mouseX,mouseY,partial);
        extractTooltip(g,mouseX,mouseY);
        if(mouseX>=leftPos+76&&mouseX<leftPos+100&&mouseY>=topPos+24&&mouseY<topPos+40)
            g.setTooltipForNextFrame(font,Component.literal(menu.cooldown()>0?"Cooldown: "+menu.cooldown()+" ticks":menu.progress()+" / "+menu.duration()+" ticks"),mouseX,mouseY);
    }
}
