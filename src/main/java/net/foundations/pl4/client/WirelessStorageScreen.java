package net.foundations.pl4.client;

import java.util.*;
import net.foundations.pl4.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/** Server snapshots only: no client inventory mutation or remote coordinates in actions. */
public final class WirelessStorageScreen extends Screen {
    private record Row(int slot,String name,long count){}
    private final List<Row> rows=new ArrayList<>();
    private final net.foundations.pl4.core.FieldDrafts drafts=new net.foundations.pl4.core.FieldDrafts();
    private UUID token;private int page,slots,endpoints,left,top,w,panelHeight,rowPitch;private boolean limited;private String query="",sort="NAME";private EditBox search;private String status="";private boolean closed,busy;
    public WirelessStorageScreen(CompoundTag tag){super(Component.literal("Wireless Storage"));read(tag);}
    private void read(CompoundTag tag){
        status=tag.getString("status").orElse("");closed=tag.getBoolean("closed").orElse(false);busy=false;rows.clear();if(closed)return;
        token=UUID.fromString(tag.getString("token").orElse(""));page=tag.getInt("page").orElse(0);slots=tag.getInt("slots").orElse(0);endpoints=tag.getInt("endpoints").orElse(0);limited=tag.getBoolean("limited").orElse(false);query=tag.getString("query").orElse("");sort=tag.getString("sort").orElse("");
        ListTag list=tag.getList("storageRows").orElseGet(ListTag::new);for(int i=0;i<Math.min(WirelessStorage.PAGE_SIZE,list.size());i++){CompoundTag row=list.getCompound(i).orElseGet(CompoundTag::new);rows.add(new Row(row.getInt("slot").orElse(0),row.getString("name").orElse(""),row.getLong("count").orElse(0L)));}
    }
    public void update(CompoundTag tag){read(tag);rebuildWidgets();}
    @Override protected void init(){
        w=Math.min(420,width-12);left=(width-w)/2;panelHeight=Math.min(254,height-12);top=(height-panelHeight)/2;
        rowPitch=Math.min(23,Math.max(18,(panelHeight-114)/WirelessStorage.PAGE_SIZE));
        if(search!=null)drafts.capture("search",search.getValue());
        search=new EditBox(font,left+10,top+43,w-174,20,Component.literal("Search items"));search.setMaxLength(64);search.setValue(drafts.show("search",query));addRenderableWidget(search);
        button("Search",left+w-158,top+43,62,()->send("search",0,0));
        button(sort.equals("COUNT")?"By count":"By name",left+w-90,top+43,80,()->{sort=sort.equals("NAME")?"COUNT":"NAME";send("search",0,0);});
        for(int i=0;i<rows.size();i++){Row row=rows.get(i);int y=top+73+i*rowPitch;button("1",left+w-88,y,32,()->send("withdraw",row.slot(),1)).active=!closed&&row.count()>0;button("64",left+w-52,y,40,()->send("withdraw",row.slot(),64)).active=!closed&&row.count()>0;}
        button("<",left+10,top+panelHeight-40,24,()->send("page",page-1,0)).active=!closed&&page>0;
        button(">",left+38,top+panelHeight-40,24,()->send("page",page+1,0)).active=!closed&&(page+1)*WirelessStorage.PAGE_SIZE<slots;
        button("Refresh",left+68,top+panelHeight-40,62,()->send("refresh",0,0));
        button("Deposit offhand",left+136,top+panelHeight-40,108,()->send("deposit",0,0));
        button("Done",left+w-62,top+panelHeight-40,50,this::onClose).active=true;
    }
    private Button button(String label,int x,int y,int width,Runnable action){Button b=Button.builder(Component.literal(label),unused->action.run()).bounds(x,y,width,20).build();b.active=!closed;addRenderableWidget(b);return b;}
    private void send(String action,int index,int amount){if(closed||busy)return;busy=true;ClientPacketDistributor.sendToServer(new PLPackets.StorageRequest(token,action,index,amount,search.getValue(),sort));}
    @Override public boolean isPauseScreen(){return false;}
    @Override public void extractBackground(GuiGraphicsExtractor g,int mx,int my,float partial){
        super.extractBackground(g,mx,my,partial);g.fill(left,top,left+w,top+panelHeight,0xF21B2533);g.fill(left,top,left+w,top+25,0xFF293D56);
        g.text(font,title,left+10,top+8,0xFFE4F3FF,false);
        g.text(font,"Page "+(page+1)+" / "+Math.max(1,(slots+WirelessStorage.PAGE_SIZE-1)/WirelessStorage.PAGE_SIZE)+" · "+slots+" variants · "+endpoints+" inventories",left+10,top+29,0xFF8CAEC5,false);
        for(int i=0;i<rows.size();i++){Row row=rows.get(i);int y=top+79+i*rowPitch;g.text(font,font.plainSubstrByWidth((row.slot()+1)+". "+row.name()+" × "+row.count(),w-108),left+10,y,0xFFDBEFFF,false);}
        g.text(font,font.plainSubstrByWidth(status.isEmpty()?(limited?"Scan limit reached · narrow the network":"Main hand: tool · offhand: stack to deposit"):status,w-20),left+10,top+panelHeight-14,0xFF8CAEC5,false);
    }
}
