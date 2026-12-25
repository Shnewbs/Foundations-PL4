package net.foundations.pl4.client;
import net.minecraft.nbt.CompoundTag;

import java.util.*;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;
import net.foundations.pl4.*;
import net.foundations.pl4.core.*;

/** PL2-style editing directly on the world display. Only final gestures are transmitted.
 * Identity is anchored to the clicked tile; joined-canvas roots may be elsewhere. */
public final class DisplayEditorScreen extends Screen {
    final BlockPos pos;final UUID clickedIdentity;final int clickedSlot;final boolean editable;
    Part part;UUID selected;private final LinkedHashSet<UUID> selectedIds=new LinkedHashSet<>();private List<DisplayElements.Spec> clipboard=List.of(),dragSpecs=List.of(),draftSpecs=List.of();private DisplayPicking.Point boxStart,boxEnd;private boolean additiveBox;private DisplayElements.Spec draft,start;private DisplayPicking.Point dragStart;private long dragRevision;
    private double[] inverse;private long captureTime;private boolean snap=true,pending;private int waitTicks;
    private EditorChrome.Corner resizeCorner=EditorChrome.Corner.NONE,hoveredCorner=EditorChrome.Corner.NONE;private int hoveredTool=-1;
    String message="";
    final Map<String,List<Part.Row>> inspected=new HashMap<>();
    private static final int MAX_HISTORY=20;
    private final Deque<List<DisplayElements.Spec>> undoStack=new ArrayDeque<>(),redoStack=new ArrayDeque<>();
    private static final String[] TOOLS={"+","E","X","C","^","v","#","?"};
    private static final String[] HELP={"Add element","Edit selected element","Delete selected element","Duplicate selected element","Bring forward","Send backward","Toggle 4-pixel snap","Data / settings"};
    int spaceW(){return Math.max(8,part.layoutWidth);}int spaceH(){return Math.max(9,part.layoutHeight);}
    public DisplayEditorScreen(BlockPos pos,Part part,boolean editable){super(Component.literal("PL4 Display Editor"));this.pos=pos;this.part=part;this.editable=editable;clickedIdentity=part.identity;clickedSlot=part.slot();}
    public UUID identity(){return clickedIdentity;}
    static DisplayEditorScreen active(){Screen s=Minecraft.getInstance().gui.screen();if(s instanceof DisplayEditorScreen e)return e;if(s instanceof DisplayPagesScreen p)return p.parent;if(s instanceof DisplayLayersScreen p)return p.parent;if(s instanceof DisplayArrangementScreen p)return p.parent;if(s instanceof DisplayPropertiesScreen p)return p.parent;if(s instanceof DisplayPickerScreen p)return p.parent.parent;return null;}
    public void receive(PLPackets.Open packet,Part p){
        if(p.layoutRevision>=part.layoutRevision)part=p;
        if(!packet.tag().contains("previewReader")){pending=false;waitTicks=0;message=packet.tag().getString("layoutError").orElse("");settleHistory(!message.isEmpty());}
        if(packet.tag().contains("previewReader")){
            String id=packet.tag().getString("previewReader").orElse("");List<Part.Row> rows=new ArrayList<>();var tags=packet.tag().getList("previewRows").orElseGet(net.minecraft.nbt.ListTag::new);
            for(int i=0;i<Math.min(64,tags.size());i++)rows.add(Part.Row.load(tags.getCompound(i).orElseGet(CompoundTag::new),minecraft.level.registryAccess()));if(inspected.size()>=8)inspected.clear();inspected.put(id,List.copyOf(rows));
        }
        selectedIds.removeIf(id->part.elements.stream().noneMatch(e->e.id().equals(id)&&e.spec().page()==part.displayPage));selected=selectedIds.stream().findFirst().orElse(null);
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override protected void init(){
        var arrange=addRenderableWidget(Button.builder(Component.literal("Arrange [A]"),b->arrangementScreen()).bounds(8,46,104,20).build());
        arrange.active=editable;
        addRenderableWidget(Button.builder(Component.literal("Pages [P]"),b->pagesScreen()).bounds(8,94,104,20).build());
        addRenderableWidget(Button.builder(Component.literal("Layouts"),b->templatesScreen()).bounds(8,118,104,20).build());
        addRenderableWidget(Button.builder(Component.literal("Layers [L]"),b->layersScreen()).bounds(8,70,104,20).build());
    }
    @Override public void extractBackground(GuiGraphicsExtractor g,int x,int y,float partial){} // World, not a blurred menu.
    public boolean matches(HostEntity host,Part p){
        if(minecraft==null||minecraft.level==null||!(minecraft.level.getBlockEntity(pos) instanceof HostEntity anchor))return false;
        Part hit=anchor.parts.get(clickedSlot);if(hit==null||!hit.identity.equals(clickedIdentity))return false;
        BlockPos root=hit.kind==Kind.LARGE_DISPLAY?pos.relative(DisplayNetworks.right(hit),-hit.canvasColumn).relative(DisplayNetworks.up(hit),hit.canvasRow):pos;
        return root.equals(host.getBlockPos())&&p.slot()==clickedSlot&&p.kind==hit.kind;
    }
    public List<Part.Element> preview(Part live){
        if(!draftSpecs.isEmpty()){var edits=new HashMap<UUID,DisplayElements.Spec>();for(var e:draftSpecs)edits.put(e.id(),e);return live.elements.stream().map(e->edits.containsKey(e.id())?new Part.Element(edits.get(e.id())):e).toList();}
        if(draft==null)return live.elements;
        List<Part.Element> result=new ArrayList<>();for(var e:live.elements)result.add(e.id().equals(draft.id())?new Part.Element(draft):e);return result;
    }
    public void capture(Matrix4f localPose){
        var camera=Minecraft.getInstance().gameRenderer.mainCamera();var eye=camera.position();
        var matrix=camera.getViewRotationProjectionMatrix(new Matrix4f()).translate((float)(pos.getX()-eye.x),(float)(pos.getY()-eye.y),(float)(pos.getZ()-eye.z)).mul(localPose);
        float[] values=new float[16];matrix.get(values);double[] m=new double[16];for(int i=0;i<16;i++)m[i]=values[i];
        inverse=DisplayPicking.inverse(m).orElse(null);captureTime=System.nanoTime();
    }
    private Optional<DisplayPicking.Point> point(double x,double y){if(System.nanoTime()-captureTime>300_000_000L)return Optional.empty();return DisplayPicking.hit(inverse,x,y,width,height);}
    void drawOnMonitor(DisplayCanvas canvas,Part live){
        for(int i=0;i<TOOLS.length;i++){
            var r=EditorChrome.toolRect(i);int accent=editable?EditorChrome.toolColor(i,i==6&&snap,i==hoveredTool):0xFF606060;
            canvas.rect(r.x(),r.y(),r.width(),r.height(),0xE6080B0D,5);
            canvas.outline(r,accent,6);
            if(i==hoveredTool)canvas.rect(r.x()+1,r.y()+1,1.2,r.height()-2,accent,8);
            canvas.text(TOOLS[i],r.x()+4,r.y()+2,10,editable?accent:0x808080,false,7);
        }
        int pageY=Math.max(EditorChrome.TOOLBAR_Y,spaceH()-14);var page=new DisplayElements.Rect(EditorChrome.TOOLBAR_X,pageY,EditorChrome.TOOLBAR_W,EditorChrome.TOOLBAR_H);
        canvas.rect(page.x(),page.y(),page.width(),page.height(),0xE6080B0D,5);canvas.outline(page,0xFF67DCE6,6);canvas.text(Integer.toString(live.displayPage+1),page.x()+4,page.y()+2,10,0xFF67DCE6,false,7);
        canvas.text("<",20,pageY+2,8,0xFFFFC45C,false,7);canvas.text(">",Math.max(28,spaceW()-10),pageY+2,8,0xFFFFC45C,false,7);
        if(boxStart!=null&&boxEnd!=null)canvas.outline(EditorSelection.box(boxStart.x(),boxStart.y(),boxEnd.x(),boxEnd.y(),spaceW(),spaceH()),0xFF73D86B,8);
        var visible=preview(live);
        var elem=draft!=null?draft:selectedElement();
        for(var id:selectedIds){var marked=visible.stream().filter(e->e.id().equals(id)).map(Part.Element::spec).findFirst().orElse(null);if(marked!=null&&marked.page()==live.displayPage)canvas.outline(marked.bounds(),id.equals(selected)?0xFF73D86B:0xFF4D8D94,6);}
        if(elem!=null&&elem.page()==live.displayPage){
            boolean pulse=minecraft!=null&&minecraft.level!=null&&((minecraft.level.getGameTime()/6)&1)==0;
            for(var corner:new EditorChrome.Corner[]{EditorChrome.Corner.NW,EditorChrome.Corner.NE,EditorChrome.Corner.SW,EditorChrome.Corner.SE}){
                var h=EditorChrome.handleRect(elem.bounds(),corner);int c=corner==hoveredCorner?0xFFFFFF66:(pulse?0xFF7DF4FF:0xFF4DB8C8);
                // Full 10x10 hit target, but render it as a PL4 cyan corner bracket instead of a bulky square.
                if(corner==EditorChrome.Corner.NW||corner==EditorChrome.Corner.NE)canvas.rect(h.x(),h.y(),h.width(),2,c,8);
                else canvas.rect(h.x(),h.bottom()-2,h.width(),2,c,8);
                if(corner==EditorChrome.Corner.NW||corner==EditorChrome.Corner.SW)canvas.rect(h.x(),h.y(),2,h.height(),c,8);
                else canvas.rect(h.right()-2,h.y(),2,h.height(),c,8);
                if(corner==hoveredCorner)canvas.rect(h.x()+2,h.y()+2,Math.max(1,h.width()-4),Math.max(1,h.height()-4),0x401DE7FF,7);
            }
        }
    }
    private void drawHudHelp(GuiGraphicsExtractor g){
        if(!editable)return;
        int x=8,y=8,w=Math.min(width-16,420),h=34;
        g.fill(x,y,x+w,y+h,0xD0141B20);g.fill(x,y,x+3,y+h,0xFF62C7D6);
        String line=hoveredTool>=0?HELP[hoveredTool]:(hoveredCorner!=EditorChrome.Corner.NONE?"Resize from this corner":"Box: drag empty space • Shift: toggle • RMB back • side tools stay active");
        g.text(font,font.plainSubstrByWidth(line,w-12),x+8,y+5,0xFFE3F2F4,false);
        int kx=x+8,ky=y+18;kx=hudKey(g,kx,ky,"E",0xFF63C7FF);kx=hudKey(g,kx+4,ky,"DEL",0xFFFF6B6B);kx=hudKey(g,kx+4,ky,"G",0xFF75E56B);kx=hudKey(g,kx+4,ky,"ESC",0xFFFFC45C);hudKey(g,kx+4,ky,"CTRL+Z",0xFFAA88FF);
    }
    private int hudKey(GuiGraphicsExtractor g,int x,int y,String key,int color){int w=Math.max(14,font.width(key)+8);g.fill(x,y,x+w,y+12,0xE6263238);g.fill(x,y,x+2,y+12,color);g.text(font,key,x+5,y+2,color,false);return x+w;}
    DisplayElements.Spec selectedElement(){return selected==null?null:part.elements.stream().filter(e->e.id().equals(selected)&&e.spec().page()==part.displayPage).map(Part.Element::spec).findFirst().orElse(null);}
    void inspect(String reader){if(!reader.isEmpty()&&!inspected.containsKey(reader))net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PLPackets.Edit(pos,clickedSlot,clickedIdentity,"preview_reader",reader));}
    List<Part.Row> source(String reader){return reader.isBlank()?part.rows:inspected.getOrDefault(reader,part.sourceRows.getOrDefault(reader,List.of()));}
    void commit(String action,DisplayElements.Spec spec,String value,long revision){
        if(!editable||pending)return;
        if(action.equals("delete")&&spec==null&&selection().isEmpty()){message="Select elements first.";return;}
        if(action.equals("page_copy")||action.equals("page_clear")||action.equals("add")||action.equals("update")||action.equals("delete")||action.equals("forward")||action.equals("backward")||action.equals("clear"))pushUndo();
        UUID id=spec==null?(selected==null?new UUID(0,0):selected):spec.id();
        if(spec!=null)value=ElementJson.encode(spec);else if(action.equals("delete")&&!selection().isEmpty())value=String.join(",",selection().stream().map(e->e.id().toString()).toList());pending=true;waitTicks=0;message="Saving...";
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PLPackets.LayoutEdit(pos,clickedSlot,clickedIdentity,revision,action,id,value));
    }
    private List<DisplayElements.Spec> snapshot(){return part.elements.stream().map(Part.Element::spec).toList();}
    int selectionCount(){return (int)part.elements.stream().filter(e->selectedIds.contains(e.id())&&e.spec().page()==part.displayPage).count();}
    private void arrangementScreen(){if(editable&&!pending)minecraft.gui.setScreen(new DisplayArrangementScreen(this));}
    void arrange(String action){
        if(!editable||pending)return;
        var ids=part.elements.stream().filter(e->selectedIds.contains(e.id())&&e.spec().page()==part.displayPage).map(Part.Element::id).toList();
        var before=new LayoutTransactions.State(snapshot(),part.displayMode,part.displayPage,part.layoutRevision);
        var preview=LayoutTransactions.applyArrange(before,part.layoutRevision,action,ids,spaceW(),spaceH());
        if(!preview.accepted()){message=preview.message();return;}
        pushUndo();pending=true;waitTicks=0;message="Saving...";
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PLPackets.LayoutEdit(pos,clickedSlot,clickedIdentity,part.layoutRevision,action,new UUID(0,0),String.join(",",ids.stream().map(UUID::toString).toList())));
    }
    LayoutTemplate exportLayout(){var elements=snapshot();return new LayoutTemplate(Math.max(spaceW(),elements.stream().mapToInt(e->e.bounds().right()).max().orElse(8)),Math.max(spaceH(),elements.stream().mapToInt(e->e.bounds().bottom()).max().orElse(9)),elements);}
    void importLayout(LayoutTemplate template,boolean fit,boolean clearReaders,long revision){
        if(!editable||pending){message="Not ready.";return;}
        if(revision!=part.layoutRevision){message="Screen changed; load the preview again.";return;}
        var elements=template.prepare(spaceW(),spaceH(),fit,clearReaders);
        for(var e:elements)if(!e.reader().isEmpty()&&part.readerChoices.stream().noneMatch(c->c.id().equals(e.reader()))&&part.readerChoices.stream().filter(c->c.name().equals(e.reader())).count()!=1){message="Reader unavailable; select Readers: Auto or reconnect it.";return;}
        var check=LayoutTransactions.applyReplace(new LayoutTransactions.State(snapshot(),part.displayMode,part.displayPage,part.layoutRevision),part.layoutRevision,elements);
        if(!check.accepted()){message=check.message();return;}
        pushUndo();selectedIds.clear();selected=null;commitReplace(elements);
    }
    void templatesScreen(){if(!pending)minecraft.gui.setScreen(new DisplayTemplatesScreen(this));}
    void pagesScreen(){if(!pending)minecraft.gui.setScreen(new DisplayPagesScreen(this));}
    int pageElementCount(int page){return (int)part.elements.stream().filter(e->e.spec().page()==page).count();}
    void pageAction(String action,String value){
        if(!editable||pending)return;
        var before=new LayoutTransactions.State(snapshot(),part.displayMode,part.displayPage,part.layoutRevision);
        var result=LayoutTransactions.apply(before,part.layoutRevision,action,new UUID(0,0),null,value);
        if(!result.accepted()){message=result.message();return;}
        commit(action,null,value,part.layoutRevision);
    }
    void layersScreen(){if(!pending)minecraft.gui.setScreen(new DisplayLayersScreen(this));}
    List<DisplayElements.Spec> pageLayers(){return selectionOnPage().reversed();}
    boolean layerSelected(UUID id){return selectedIds.contains(id);}
    boolean layoutPending(){return pending;}
    void selectLayer(UUID id,boolean additive){
        if(pending||selectionOnPage().stream().noneMatch(e->e.id().equals(id)))return;
        if(!additive)selectedIds.clear();
        if(additive&&selectedIds.contains(id))selectedIds.remove(id);else selectedIds.add(id);
        selected=selectedIds.contains(id)?id:selectedIds.stream().findFirst().orElse(null);
    }
    void selectAllLayers(){if(pending)return;selectedIds.clear();selectionOnPage().forEach(e->selectedIds.add(e.id()));selected=selectedIds.stream().findFirst().orElse(null);}
    void layer(String action){
        if(!editable||pending)return;
        var ids=selection().stream().map(DisplayElements.Spec::id).toList();
        var before=new LayoutTransactions.State(snapshot(),part.displayMode,part.displayPage,part.layoutRevision);
        var result=LayoutTransactions.applyLayers(before,part.layoutRevision,action,ids);
        if(!result.accepted()){message=result.message();return;}
        pushUndo();pending=true;waitTicks=0;message="Saving...";
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PLPackets.LayoutEdit(pos,clickedSlot,clickedIdentity,part.layoutRevision,action,new UUID(0,0),String.join(",",ids.stream().map(UUID::toString).toList())));
    }
    void organize(String action){
        if(!editable||pending)return;
        var ids=selection().stream().map(DisplayElements.Spec::id).toList();
        var result=LayoutTransactions.applyOrganization(new LayoutTransactions.State(snapshot(),part.displayMode,part.displayPage,part.layoutRevision),part.layoutRevision,action,ids);
        if(!result.accepted()){message=result.message();return;}
        pushUndo();pending=true;waitTicks=0;message="Saving...";
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PLPackets.LayoutEdit(pos,clickedSlot,clickedIdentity,part.layoutRevision,action,new UUID(0,0),String.join(",",ids.stream().map(UUID::toString).toList())));
    }
    private void expandGroups(){
        var groups=selection().stream().map(e->e.options().group()).filter(g->!g.isEmpty()).collect(java.util.stream.Collectors.toSet());
        selectionOnPage().stream().filter(e->groups.contains(e.options().group())).forEach(e->selectedIds.add(e.id()));
    }
    /** History as it was before the edit in flight, so a rejected edit leaves no empty undo step. */
    private List<List<DisplayElements.Spec>> undoBefore=null,redoBefore=null;
    private void rememberHistory(){undoBefore=new ArrayList<>(undoStack);redoBefore=new ArrayList<>(redoStack);}
    private void settleHistory(boolean rejected){
        if(rejected&&undoBefore!=null){undoStack.clear();undoStack.addAll(undoBefore);redoStack.clear();redoStack.addAll(redoBefore);}
        undoBefore=null;redoBefore=null;
    }
    private void pushUndo(){rememberHistory();undoStack.addLast(snapshot());if(undoStack.size()>MAX_HISTORY)undoStack.removeFirst();redoStack.clear();}
    private void undo(){
        if(!editable||pending){message="Not ready.";return;}
        if(undoStack.isEmpty()){message="Nothing to undo.";return;}
        rememberHistory();redoStack.addLast(snapshot());if(redoStack.size()>MAX_HISTORY)redoStack.removeFirst();
        var previous=undoStack.removeLast();selectedIds.clear();selected=null;commitReplace(previous);
    }
    private void redo(){
        if(!editable||pending){message="Not ready.";return;}
        if(redoStack.isEmpty()){message="Nothing to redo.";return;}
        rememberHistory();undoStack.addLast(snapshot());if(undoStack.size()>MAX_HISTORY)undoStack.removeFirst();
        var next=redoStack.removeLast();selectedIds.clear();selected=null;commitReplace(next);
    }
    /** Restores a whole-layout snapshot for undo/redo; bypasses commit()'s own history tracking. */
    private void commitReplace(List<DisplayElements.Spec> elements){
        pending=true;waitTicks=0;message="Saving...";
        net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PLPackets.LayoutEdit(pos,clickedSlot,clickedIdentity,part.layoutRevision,"replace",new UUID(0,0),ElementJson.encodeList(elements)));
    }
    void properties(boolean add){if(!editable||pending)return;var spec=add?DisplayElements.create(DisplayElements.Type.ITEM,part.displayPage,spaceW(),spaceH()):selectedElement();if(spec!=null&&spec.options().locked()){message="Unlock the element in Layers first.";return;}if(spec!=null)minecraft.gui.setScreen(new DisplayPropertiesScreen(this,spec,add));else message="Select an element first.";}
    private void tool(int id){if(pending)return;switch(id){
        case 0->properties(true);case 1->properties(false);case 2->commit("delete",null,"",part.layoutRevision);
        case 3->duplicateSelected();
        case 4->layer("layer_forward");case 5->layer("layer_backward");
        case 6->snap=!snap;case 7->minecraft.gui.setScreen(new PartScreen(pos,anchoredPart(),editable));default->{}
    }}
    private List<DisplayElements.Spec> selectionOnPage(){return snapshot().stream().filter(e->e.page()==part.displayPage).toList();}
    private List<DisplayElements.Spec> selection(){return part.elements.stream().map(Part.Element::spec).filter(e->e.page()==part.displayPage&&selectedIds.contains(e.id())).toList();}
    private void duplicateSelected(){if(selection().isEmpty()){message="Select elements first.";return;}copySelected();pasteSelected();}
    private void copySelected(){var picks=selection();if(!picks.isEmpty()){clipboard=List.copyOf(picks);message=picks.size()+" element(s) copied.";}else message="Select elements first.";}
    private void pasteSelected(){
        if(!editable||pending)return;
        if(clipboard.isEmpty()){message="Copy elements first.";return;}
        try{
            var groups=new HashMap<String,String>();
            var copies=EditorSelection.move(clipboard,4,4,spaceW(),spaceH()).stream().map(e->e.identity(UUID.randomUUID()).onPage(part.displayPage)).map(e->{var o=e.options();return e.options(o.organization(o.group().isEmpty()?"":groups.computeIfAbsent(o.group(),k->UUID.randomUUID().toString()),false,o.hidden()));}).toList();
            var before=new LayoutTransactions.State(snapshot(),part.displayMode,part.displayPage,part.layoutRevision);
            var result=LayoutTransactions.applyPaste(before,part.layoutRevision,copies,spaceW(),spaceH());
            if(!result.accepted()){message=result.message();return;}
            pushUndo();pending=true;waitTicks=0;message="Saving...";
            selectedIds.clear();copies.forEach(e->selectedIds.add(e.id()));selected=copies.getLast().id();
            net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PLPackets.LayoutEdit(pos,clickedSlot,clickedIdentity,part.layoutRevision,"paste",new UUID(0,0),ElementJson.encodeList(copies)));
        }catch(IllegalArgumentException ex){message=ex.getMessage();}
    }
    Part anchoredPart(){var p=Part.load(part.save(minecraft.level.registryAccess(),true),minecraft.level.registryAccess());p.identity=clickedIdentity;return p;}
    @Override public void tick(){
        if(minecraft.level==null||minecraft.player==null||minecraft.player.distanceToSqr(net.minecraft.world.phys.Vec3.atCenterOf(pos))>64||!(minecraft.level.getBlockEntity(pos) instanceof HostEntity host)){onClose();return;}
        var anchor=host.parts.get(clickedSlot);if(anchor==null||!anchor.identity.equals(clickedIdentity)){onClose();return;}
        BlockPos root=anchor.kind==Kind.LARGE_DISPLAY?pos.relative(DisplayNetworks.right(anchor),-anchor.canvasColumn).relative(DisplayNetworks.up(anchor),anchor.canvasRow):pos;
        if(minecraft.level.getBlockEntity(root) instanceof HostEntity h){Part live=h.parts.get(clickedSlot);if(live!=null&&live.layoutRevision>=part.layoutRevision)part=live;}
        if(pending&&++waitTicks==60){pending=false;message="No acknowledgement; refresh requested. Review before retrying.";net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PLPackets.Edit(pos,clickedSlot,clickedIdentity,"refresh",""));}
    }
    private static int toolAt(DisplayPicking.Point p){return EditorChrome.toolAt(p.x(),p.y(),TOOLS.length);}
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float partial){
        super.extractRenderState(g,mx,my,partial);hoveredTool=-1;hoveredCorner=EditorChrome.Corner.NONE;var hit=point(mx,my);
        if(hit.isPresent()){var p=hit.get();hoveredTool=toolAt(p);if(hoveredTool<0){var e=selectedElement();if(e!=null&&e.page()==part.displayPage)hoveredCorner=EditorChrome.cornerAt(e.bounds(),p.x(),p.y());}}
        drawHudHelp(g);
        if(!message.isBlank()){int w=Math.min(width-20,font.width(message)+12);g.fill(6,height-20,6+w,height-4,0xCC080808);g.text(font,font.plainSubstrByWidth(message,w-8),10,height-16,0xFFECECEC,false);}
    }
    @Override public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event,boolean doubleClick){double x=event.x(),y=event.y();int button=event.button();
        if(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT){onClose();return true;}
        if(super.mouseClicked(event,doubleClick))return true;
        if(button!=com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT||pending)return super.mouseClicked(event,doubleClick);var hit=point(x,y);if(hit.isEmpty()){message="Aim at the visible screen; move closer if necessary.";return false;}
        var p=hit.get();int toolbarTool=toolAt(p);if(toolbarTool>=0){tool(toolbarTool);return true;}
        if(p.x()<0||p.y()<0||p.x()>=spaceW()||p.y()>=spaceH())return false;
        if(p.y()>=spaceH()-16&&p.y()<spaceH()&&((p.x()>=18&&p.x()<30)||p.x()>=spaceW()-14)){commit("page",null,Integer.toString(Math.floorMod(part.displayPage+(p.x()<30?-1:1),8)),part.layoutRevision);return true;}
        UUID hitId=null;for(int i=part.elements.size()-1;i>=0;i--){var e=part.elements.get(i).spec();if(e.page()==part.displayPage&&!e.options().hidden()&&!e.options().locked()&&e.bounds().contains(p.x(),p.y())){hitId=e.id();break;}}
        if(hitId==null){
            additiveBox=net.minecraft.client.Minecraft.getInstance().hasShiftDown();if(!additiveBox){selectedIds.clear();selected=null;}
            boxStart=p;boxEnd=p;return true;
        }
        if(net.minecraft.client.Minecraft.getInstance().hasShiftDown()){
            if(!selectedIds.remove(hitId))selectedIds.add(hitId);
            selected=selectedIds.contains(hitId)?hitId:selectedIds.stream().findFirst().orElse(null);return true;
        }
        if(!selectedIds.contains(hitId)){selectedIds.clear();selectedIds.add(hitId);}selected=hitId;expandGroups();
        var e=selectedElement();if(e!=null&&editable&&selection().stream().noneMatch(s->s.options().locked())){start=e;draft=e;dragStart=p;dragRevision=part.layoutRevision;resizeCorner=EditorChrome.cornerAt(e.bounds(),p.x(),p.y());dragSpecs=resizeCorner==EditorChrome.Corner.NONE?selection():List.of();}
        return true;
    }
    @Override public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event,double dx,double dy){double x=event.x(),y=event.y();int button=event.button();
        if(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&boxStart!=null){point(x,y).ifPresent(p->boxEnd=p);return true;}
        if(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&start!=null&&dragStart!=null){point(x,y).ifPresent(p->{
            double sx=p.x()-dragStart.x(),sy=p.y()-dragStart.y();
            if(resizeCorner==EditorChrome.Corner.NONE){
                int step=snap?4:1,tx=(int)Math.round(sx/step)*step,ty=(int)Math.round(sy/step)*step;
                try{draftSpecs=EditorSelection.move(dragSpecs,tx,ty,spaceW(),spaceH());draft=draftSpecs.stream().filter(e->e.id().equals(start.id())).findFirst().orElse(start);}catch(IllegalArgumentException ex){message=ex.getMessage();draftSpecs=List.of();draft=start;}
            }else draft=EditorChrome.resize(start,resizeCorner,sx,sy,snap,spaceW(),spaceH());
        });return true;}return super.mouseDragged(event,dx,dy);
    }
    @Override public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event){double x=event.x(),y=event.y();int button=event.button();
        if(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&boxStart!=null){
            point(x,y).ifPresent(p->boxEnd=p);var box=EditorSelection.box(boxStart.x(),boxStart.y(),boxEnd.x(),boxEnd.y(),spaceW(),spaceH());
            if(!additiveBox)selectedIds.clear();selectedIds.addAll(EditorSelection.inBox(snapshot(),part.displayPage,box));expandGroups();selected=selectedIds.stream().findFirst().orElse(null);boxStart=null;boxEnd=null;message=selectionCount()+" element(s) selected.";return true;
        }
        if(button==com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT&&start!=null){
            var result=draft;var original=start;boolean changed=result!=null&&!result.equals(original);boolean move=resizeCorner==EditorChrome.Corner.NONE;var ids=dragSpecs.stream().map(DisplayElements.Spec::id).toList();long revision=dragRevision;
            start=null;draft=null;dragStart=null;dragSpecs=List.of();draftSpecs=List.of();resizeCorner=EditorChrome.Corner.NONE;
            if(changed&&move){
                int dx=result.bounds().x()-original.bounds().x(),dy=result.bounds().y()-original.bounds().y();
                var before=new LayoutTransactions.State(snapshot(),part.displayMode,part.displayPage,part.layoutRevision);var check=LayoutTransactions.applyMove(before,revision,ids,dx,dy,spaceW(),spaceH());
                if(!check.accepted()){message=check.message();return true;}
                pushUndo();pending=true;waitTicks=0;message="Saving...";
                net.neoforged.neoforge.client.network.ClientPacketDistributor.sendToServer(new PLPackets.LayoutEdit(pos,clickedSlot,clickedIdentity,revision,"move_selection",new UUID(0,0),dx+";"+dy+";"+String.join(",",ids.stream().map(UUID::toString).toList())));
            }else if(changed)commit("update",result,"",revision);return true;
        }return super.mouseReleased(event);
    }
    @Override public boolean keyPressed(net.minecraft.client.input.KeyEvent event){int key=event.key(),scan=event.keycode(),mods=event.modifiers();
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_ESCAPE){onClose();return true;}if(key==com.mojang.blaze3d.platform.InputConstants.KEY_E){properties(false);return true;}if(key==com.mojang.blaze3d.platform.InputConstants.KEY_DELETE){commit("delete",null,"",part.layoutRevision);return true;}
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_C&&net.minecraft.client.Minecraft.getInstance().hasControlDown()){copySelected();return true;}if(key==com.mojang.blaze3d.platform.InputConstants.KEY_V&&net.minecraft.client.Minecraft.getInstance().hasControlDown()){pasteSelected();return true;}
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_D&&net.minecraft.client.Minecraft.getInstance().hasControlDown()){duplicateSelected();return true;}if(key==com.mojang.blaze3d.platform.InputConstants.KEY_G){snap=!snap;return true;}
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_A&&net.minecraft.client.Minecraft.getInstance().hasControlDown()){selectedIds.clear();selectionOnPage().forEach(e->selectedIds.add(e.id()));selected=selectedIds.stream().findFirst().orElse(null);return true;}
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_P){pagesScreen();return true;}
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_L){layersScreen();return true;}
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_A&&!net.minecraft.client.Minecraft.getInstance().hasControlDown()){arrangementScreen();return true;}
        if(key==com.mojang.blaze3d.platform.InputConstants.KEY_Z&&net.minecraft.client.Minecraft.getInstance().hasControlDown()){if(net.minecraft.client.Minecraft.getInstance().hasShiftDown())redo();else undo();return true;}if(key==com.mojang.blaze3d.platform.InputConstants.KEY_Y&&net.minecraft.client.Minecraft.getInstance().hasControlDown()){redo();return true;}
        return super.keyPressed(event);
    }
    @Override public void removed(){inverse=null;boxStart=null;boxEnd=null;dragSpecs=List.of();draftSpecs=List.of();draft=null;start=null;dragStart=null;resizeCorner=EditorChrome.Corner.NONE;hoveredCorner=EditorChrome.Corner.NONE;hoveredTool=-1;super.removed();}
}
