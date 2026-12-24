package net.foundations.pl4;

import java.util.*;
import net.foundations.pl4.core.DisplayElements;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/** A face attachment or centre cable. Only the server mutates persistent state. */
public final class Part {
    public final Kind kind;
    public final Direction face;
    public UUID owner;
    public UUID identity = UUID.randomUUID();
    public String label = "", filter = "", selected = "", metric = "", mode = "LIST", comparison = ">=";
    public String inputFilter="",outputFilter="",inputFilterMode="INHERIT",outputFilterMode="INHERIT";
    public boolean resourceEscrow; // Sync-only summary; item/fluid contents stay server-side.
    public boolean routeEditable(){return !ResourceTransferSafety.blocked(this)&&!ItemTransferSafety.blocked(this)&&pendingItem.isEmpty()&&pendingFluid.isEmpty()&&energyRouteEditable()&&!resourceEscrow;}
    public final List<net.foundations.pl4.core.SignalRules.Statement> statements=new ArrayList<>();
    public boolean statementsAll=true;
    public int signalStrength=15;
    public boolean statementsFalse; // Signaller: match statements that are false.
    public int receiverMode; // Redstone Receiver: SignalRules.emitters.
    public boolean redstoneOutput; // Redstone Node direction; old saves stay inputs.
    // Old saves keep their inward front until explicitly flipped; no automatic controller/layout migration.
    public boolean displayOutward;
    public int hologramView = 3; // SOUTH for legacy floor/ceiling projectors; wall view is derived.
    public long layoutRevision; // Shared large-display edits; persisted so expansion/reload keeps the layout.
    public String energySystem = "AUTO";
    public String targetChannel = "", targetQuery = "", targetLabel = "";
    public int targetPage,targetCount;
    public final Map<String,String> channelNames=new LinkedHashMap<>();
    public final List<ReaderChoice> targetChoices=new ArrayList<>(); // Derived from this reader's network; sync-only.
    public String energyInput="FE",energyOutput="FE",pendingEnergyUnit="FE";
    public int energyVoltage=32,pendingEnergyJRate,pendingEnergyEURate,pendingEnergyEDRate;
    public long pendingEnergyCredits;
    public String energyTransferStatus="";
    public boolean energyConvert;
    public long energyCredits(){return pendingEnergyCredits>0?pendingEnergyCredits:(long)pendingEnergy*net.foundations.pl4.core.EnergyConversion.FE;}
    public void energyCredits(long value){pendingEnergyCredits=Math.max(0,value);pendingEnergy=(int)Math.min(Integer.MAX_VALUE,pendingEnergyCredits/net.foundations.pl4.core.EnergyConversion.FE);energyEscrow=pendingEnergyCredits>0;}
    public boolean energyEscrow;
    public boolean energyRouteEditable(){return !ResourceTransferSafety.blocked(this)&&energyCredits()==0&&!energyEscrow;}

    public DisplayElements.Mode displayMode=DisplayElements.Mode.AUTO_LIST;
    public int displayPage;
    public int layoutWidth=DisplayElements.WIDTH,layoutHeight=DisplayElements.HEIGHT; // Persisted logical coordinate space; R11 large canvases migrate proportionally.
    public final List<ReaderChoice> readerChoices=new ArrayList<>();
    public final Map<String,List<Row>> sourceRows=new LinkedHashMap<>(); // Only visible, explicitly bound sources; sync-only.
    public double threshold = 1;
    public int index, priority, signal, color = 0x79D3FF, transferMode; // 0 passive, 1 add, 2 remove, 3 both
    public boolean items = true, fluids = true, energy = true, descending = true, whitelist = true;
    public final List<String> pageNames=new ArrayList<>(java.util.Collections.nCopies(DisplayElements.MAX_PAGES,""));
    public String pageName(int page){String name=pageNames.get(Math.clamp(page,0,DisplayElements.MAX_PAGES-1));return name.isBlank()?"Page "+(page+1):name;}
    public String inputChannel="",outputChannel="";
    public int clockPulse,clockPhase;
    public boolean clockPaused;
    public long ticks;
    public int blockedFaces; // Six cable ports; zero preserves old saves.
    public int canvasWidth=1,canvasHeight=1,canvasColumn,canvasRow,canvasMask; // Derived, sync-only; no layout destruction on split. // Six cable ports; zero preserves old saves.
    public String resourceTransferFault="";
    public CompoundTag opaqueFluidEscrow;
    public String itemTransferFault="";
    public CompoundTag opaqueItemEscrow;
    public int itemEscrowCount;
    public ItemStack pendingItem = ItemStack.EMPTY;
    public FluidStack pendingFluid = FluidStack.EMPTY;
    public int pendingEnergy;
    public final List<Link> links = new ArrayList<>();
    public final List<Row> rows = new ArrayList<>();
    public final List<Element> elements = new ArrayList<>();
    public String status = "Waiting for network";

    public Part(Kind kind, Direction face, UUID owner) { this.kind = kind; this.face = face; this.owner = owner; }
    public boolean hologram(){return kind==Kind.HOLOGRAM||kind==Kind.ADVANCED_HOLOGRAM;}
    public record DisplaySettings(String label,String selected,String metric,int color,List<Element> elements,DisplayElements.Mode displayMode,int displayPage,int layoutWidth,int layoutHeight,List<String> pageNames) {
        public DisplaySettings { pageNames=normalizePageNames(pageNames);elements=List.copyOf(elements);layoutWidth=Math.clamp(layoutWidth,8,DisplayElements.MAX_CANVAS);layoutHeight=Math.clamp(layoutHeight,9,DisplayElements.MAX_CANVAS); }
        private static List<String> normalizePageNames(List<String> names){var result=new ArrayList<String>();for(int i=0;i<DisplayElements.MAX_PAGES;i++)result.add(DisplayElements.clean(i<names.size()?names.get(i):"",32));return List.copyOf(result);}
        public DisplaySettings(String label,String selected,String metric,int color,List<Element> elements,DisplayElements.Mode displayMode,int displayPage,int layoutWidth,int layoutHeight){this(label,selected,metric,color,elements,displayMode,displayPage,layoutWidth,layoutHeight,java.util.Collections.nCopies(DisplayElements.MAX_PAGES,""));}
        public DisplaySettings(String label,String selected,String metric,int color,List<Element> elements){this(label,selected,metric,color,elements,elements.isEmpty()?DisplayElements.Mode.AUTO_LIST:DisplayElements.Mode.CUSTOM,0,DisplayElements.WIDTH,DisplayElements.HEIGHT);}
        public boolean configured(){return !label.isBlank()||!selected.isBlank()||!metric.isBlank()||color!=0x79D3FF||!elements.isEmpty()||displayMode==DisplayElements.Mode.CUSTOM||pageNames.stream().anyMatch(n->!n.isBlank());}
    }
    public DisplaySettings displaySettings(){return new DisplaySettings(label,selected,metric,color,elements,displayMode,displayPage,layoutWidth,layoutHeight,pageNames);}
    public boolean applyDisplaySettings(DisplaySettings settings,long revision){
        if(displaySettings().equals(settings)&&layoutRevision==revision)return false;
        label=settings.label();selected=settings.selected();metric=settings.metric();color=settings.color();
        pageNames.clear();pageNames.addAll(settings.pageNames());elements.clear();elements.addAll(settings.elements());displayMode=settings.displayMode();displayPage=settings.displayPage();layoutWidth=settings.layoutWidth();layoutHeight=settings.layoutHeight();layoutRevision=revision;return true;
    }
    public Direction displayFront(){return Direction.from3DDataValue(net.foundations.pl4.core.DisplayFacing.front(face.ordinal(),displayOutward));}
    public int slot() { return net.foundations.pl4.core.MultipartTopology.slot(kind,face.ordinal()); }
    public boolean canExtract() { return transferMode == 2 || transferMode == 3; }
    public boolean canInsert() { return transferMode == 1 || transferMode == 3; }
    public String title() { return label.isBlank() ? kind.id : label; }

    public record Link(String dimension, BlockPos pos, Direction side, UUID entity, UUID part) {
        public CompoundTag save() {
            CompoundTag t = new CompoundTag(); t.putString("dimension", dimension); t.putLong("pos", pos.asLong()); t.putInt("side", side.ordinal());
            if (entity != null) t.store("entity",net.minecraft.core.UUIDUtil.CODEC, entity); if (part != null) t.store("part",net.minecraft.core.UUIDUtil.CODEC, part); return t;
        }
        public static Link load(CompoundTag t) {
            return new Link(t.getString("dimension").orElse(""), BlockPos.of(t.getLong("pos").orElse(0L)), Direction.from3DDataValue(t.getInt("side").orElse(0)), t.read("entity",net.minecraft.core.UUIDUtil.CODEC).isPresent() ? t.read("entity",net.minecraft.core.UUIDUtil.CODEC).orElseThrow() : null, t.read("part",net.minecraft.core.UUIDUtil.CODEC).isPresent() ? t.read("part",net.minecraft.core.UUIDUtil.CODEC).orElseThrow() : null);
        }
    }
    public record ReaderChoice(String id,String name,String kind) {}
    /** Preview stacks are normalized to one and bounded by VisualSamples; quantities remain numeric. */
    public record Row(String key,String name,double value,double capacity,String unit,ItemStack item,FluidStack fluid,CompoundTag previewItem,CompoundTag previewFluid) implements DisplayElements.Sample {
        public Row(String key,String name,double value,double capacity,String unit){this(key,name,value,capacity,unit,ItemStack.EMPTY,FluidStack.EMPTY,new CompoundTag(),new CompoundTag());}
        public boolean hasItem(){return !item.isEmpty();}public boolean hasBlock(){return hasItem()&&item.getItem() instanceof net.minecraft.world.item.BlockItem;}public boolean hasFluid(){return !fluid.isEmpty();}
        public String itemId(){return hasItem()?net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem()).toString():"";}
        public String fluidId(){return hasFluid()?net.minecraft.core.registries.BuiltInRegistries.FLUID.getKey(fluid.getFluid()).toString():"";}
        public String text(){return name+": "+number(value)+(capacity>0?" / "+number(capacity):"")+(unit.isEmpty()?"":" "+unit);}
        public static String number(double d){return DisplayElements.number(d,false);}
        public CompoundTag save(){CompoundTag t=new CompoundTag();t.putString("key",key);t.putString("name",name);t.putDouble("value",value);t.putDouble("capacity",capacity);t.putString("unit",unit);if(!previewItem.isEmpty())t.put("item",previewItem.copy());if(!previewFluid.isEmpty())t.put("fluid",previewFluid.copy());return t;}
        public static Row load(CompoundTag t){return new Row(t.getString("key").orElse(""),t.getString("name").orElse(""),t.getDouble("value").orElse(0.0),t.getDouble("capacity").orElse(0.0),t.getString("unit").orElse(""));}
        public static Row load(CompoundTag t,HolderLookup.Provider registry){
            ItemStack item=net.foundations.pl4.NbtStacks.item(registry,t.getCompound("item").orElseGet(CompoundTag::new));FluidStack fluid=net.foundations.pl4.NbtStacks.fluid(registry,t.getCompound("fluid").orElseGet(CompoundTag::new));
            return new Row(t.getString("key").orElse(""),t.getString("name").orElse(""),t.getDouble("value").orElse(0.0),t.getDouble("capacity").orElse(0.0),t.getString("unit").orElse(""),item,fluid,t.getCompound("item").orElseGet(CompoundTag::new),t.getCompound("fluid").orElseGet(CompoundTag::new));
        }
    }
    public record Element(DisplayElements.Spec spec) {
        public Element(String text,String reader,String key,int x,int y,int color,boolean bar){this(new DisplayElements.Spec(UUID.randomUUID(),bar?DisplayElements.Type.BAR:DisplayElements.Type.TEXT,text,reader,key,"",new DisplayElements.Rect(x,y,Math.max(8,248-x),bar?18:12),color,true,false,8,0,0,false,false));}
        public UUID id(){return spec.id();} public String text(){return spec.text();}public String reader(){return spec.reader();}public String key(){return spec.key();}
        public int x(){return spec.bounds().x();}public int y(){return spec.bounds().y();}public int color(){return spec.color();}public boolean bar(){return spec.type()==DisplayElements.Type.BAR;}
        public CompoundTag save(){
            CompoundTag t=new CompoundTag();t.store("id",net.minecraft.core.UUIDUtil.CODEC,id());t.putString("type",spec.type().name());t.putString("text",text());t.putString("reader",reader());t.putString("key",key());t.putString("asset",spec.asset());
            t.putInt("x",x());t.putInt("y",y());t.putInt("w",spec.bounds().width());t.putInt("h",spec.bounds().height());t.putInt("color",color());t.putBoolean("bar",bar());
            t.putBoolean("count",spec.count());t.putBoolean("names",spec.names());t.putInt("columns",spec.columns());t.putInt("offset",spec.offset());t.putInt("page",spec.page());t.putBoolean("vertical",spec.vertical());t.putBoolean("compact",spec.compact());
            t.putString("textAlign",spec.textAlign().name());t.putBoolean("wrap",spec.wrap());t.putFloat("textScale",spec.textScale());t.putString("group",spec.options().group());t.putBoolean("locked",spec.options().locked());t.putBoolean("hidden",spec.options().hidden());t.putInt("background",spec.options().background());t.putInt("border",spec.options().border());t.putInt("actionPage",spec.options().actionPage());return t;
        }
        public static Element load(CompoundTag t){
            boolean legacy=!t.contains("type");DisplayElements.Type type=legacy?(t.getBoolean("bar").orElse(false)?DisplayElements.Type.BAR:DisplayElements.Type.TEXT):DisplayElements.Type.parse(t.getString("type").orElse(""));
            UUID id=t.read("id",net.minecraft.core.UUIDUtil.CODEC).isPresent()?t.read("id",net.minecraft.core.UUIDUtil.CODEC).orElseThrow():UUID.nameUUIDFromBytes(t.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
            return new Element(new DisplayElements.Spec(id,type,t.getString("text").orElse(""),t.getString("reader").orElse(""),t.getString("key").orElse(""),t.getString("asset").orElse(""),
                new DisplayElements.Rect(t.getInt("x").orElse(0),t.getInt("y").orElse(0),legacy?248-t.getInt("x").orElse(0):t.getInt("w").orElse(0),legacy?(type==DisplayElements.Type.BAR?18:12):t.getInt("h").orElse(0)),
                t.getInt("color").orElse(0),legacy||t.getBoolean("count").orElse(false),t.getBoolean("names").orElse(false),legacy?8:t.getInt("columns").orElse(0),t.getInt("offset").orElse(0),t.getInt("page").orElse(0),t.getBoolean("vertical").orElse(false),t.getBoolean("compact").orElse(false),
                DisplayElements.TextAlign.parse(t.getString("textAlign").orElse("")),t.getBoolean("wrap").orElse(false),t.contains("textScale")?t.getFloat("textScale").orElse(0f):1F,new DisplayElements.Options(t.getString("group").orElse(""),t.getBoolean("locked").orElse(false),t.getBoolean("hidden").orElse(false),t.getInt("background").orElse(-1),t.getInt("border").orElse(-1),t.getInt("actionPage").orElse(-1))));
        }
    }
    public CompoundTag save(HolderLookup.Provider registry, boolean sync) {
        CompoundTag t = new CompoundTag(); t.putString("kind",kind.id);for(int page=0;page<DisplayElements.MAX_PAGES;page++)if(!pageNames.get(page).isEmpty())t.putString("pageName"+page,pageNames.get(page));t.putInt("clockPulse",clockPulse);t.putInt("clockPhase",clockPhase);t.putBoolean("clockPaused",clockPaused);t.putString("inputChannel",inputChannel);t.putString("outputChannel",outputChannel); t.putInt("face",face.ordinal()); t.store("identity",net.minecraft.core.UUIDUtil.CODEC,identity);
        if (owner != null) t.store("owner",net.minecraft.core.UUIDUtil.CODEC,owner);
        t.putString("displayMode",displayMode.name());t.putInt("displayPage",displayPage);t.putInt("layoutWidth",layoutWidth);t.putInt("layoutHeight",layoutHeight);
        t.putInt("hologramView",hologramView);t.putLong("layoutRevision",layoutRevision);
        t.putBoolean("displayOutward",displayOutward);t.putString("energySystem",energySystem);
        t.putString("targetChannel",targetChannel);t.putString("targetQuery",targetQuery);t.putInt("targetPage",targetPage);
        ListTag aliases=new ListTag();for(var entry:channelNames.entrySet()){CompoundTag c=new CompoundTag();c.putString("id",entry.getKey());c.putString("name",entry.getValue());aliases.add(c);}t.put("channelNames",aliases);
        t.putString("inputFilter",inputFilter);t.putString("outputFilter",outputFilter);t.putString("inputFilterMode",inputFilterMode);t.putString("outputFilterMode",outputFilterMode);
        t.putString("resourceTransferFault",resourceTransferFault);
        t.putString("itemTransferFault",itemTransferFault);
        t.putBoolean("resourceEscrow",ResourceTransferSafety.blocked(this)||ItemTransferSafety.blocked(this)||!pendingItem.isEmpty()||!pendingFluid.isEmpty()||energyCredits()>0);
        t.putBoolean("statementsAll",statementsAll);t.putInt("signalStrength",signalStrength);t.putBoolean("redstoneOutput",redstoneOutput);t.putBoolean("statementsFalse",statementsFalse);t.putInt("receiverMode",receiverMode);
        ListTag statementTags=new ListTag();for(var statement:statements){CompoundTag s=new CompoundTag();s.putString("id",statement.id().toString());s.putString("reader",statement.reader());s.putString("key",statement.key());s.putString("operator",statement.operator());s.putDouble("threshold",statement.threshold());statementTags.add(s);}t.put("statements",statementTags);
        t.putString("label",label); t.putString("filter",filter); t.putString("selected",selected); t.putString("metric",metric); t.putString("mode",mode);
        t.putString("comparison",comparison); t.putDouble("threshold",threshold); t.putInt("index",index); t.putInt("priority",priority); t.putInt("signal",signal);
        t.putInt("color",color); t.putInt("transferMode",transferMode); t.putBoolean("items",items); t.putBoolean("fluids",fluids); t.putBoolean("energy",energy);
        t.putBoolean("energyConvert",energyConvert);t.putString("energyInput",energyInput);t.putString("energyOutput",energyOutput);t.putInt("energyVoltage",energyVoltage);
        // Amount remains server-only; the boolean prevents editing a route while escrow exists.
        t.putBoolean("energyEscrow",energyCredits()>0);
        t.putInt("blockedFaces",blockedFaces & 63); t.putBoolean("descending",descending); t.putBoolean("whitelist",whitelist); t.putLong("ticks",ticks);
        if (!sync) {
            if(opaqueItemEscrow!=null)t.put("pendingItem",opaqueItemEscrow.copy());
            else if(!pendingItem.isEmpty()){ItemStack itemForSave=pendingItem.copy();itemForSave.setCount(Math.min(pendingItem.getCount(),64));t.put("pendingItem",net.foundations.pl4.NbtStacks.save(itemForSave,registry));}
            t.putInt("itemEscrowCount",pendingItem.isEmpty()?itemEscrowCount:pendingItem.getCount());
            if(opaqueFluidEscrow!=null)t.put("pendingFluid",opaqueFluidEscrow.copy());
            else if (!pendingFluid.isEmpty()) t.put("pendingFluid",net.foundations.pl4.NbtStacks.save(pendingFluid,registry));
            t.putInt("pendingEnergy",pendingEnergy);t.putLong("pendingEnergyCredits",energyCredits());
            t.putString("pendingEnergyUnit",pendingEnergyUnit);t.putInt("pendingEnergyJRate",pendingEnergyJRate);t.putInt("pendingEnergyEURate",pendingEnergyEURate);t.putInt("pendingEnergyEDRate",pendingEnergyEDRate);
        }
        ListTag l = new ListTag(); links.forEach(a -> l.add(a.save())); t.put("links",l);
        ListTag e = new ListTag(); elements.forEach(a -> e.add(a.save())); t.put("elements",e);
        if (sync) {
            t.putInt("canvasWidth",canvasWidth);t.putInt("canvasHeight",canvasHeight);t.putInt("canvasColumn",canvasColumn);t.putInt("canvasRow",canvasRow);t.putInt("canvasMask",canvasMask);
            ListTag r = new ListTag(); rows.forEach(a -> r.add(a.save())); t.put("rows",r); t.putString("status",status);
            ListTag choices=new ListTag();for(var choice:readerChoices){CompoundTag c=new CompoundTag();c.putString("id",choice.id());c.putString("name",choice.name());c.putString("kind",choice.kind());choices.add(c);}t.put("readerChoices",choices);
            t.putString("targetLabel",targetLabel);t.putInt("targetCount",targetCount);
            ListTag channels=new ListTag();for(var choice:targetChoices){CompoundTag c=new CompoundTag();c.putString("id",choice.id());c.putString("name",choice.name());c.putString("kind",choice.kind());channels.add(c);}t.put("targetChoices",channels);
            ListTag sources=new ListTag();for(var entry:sourceRows.entrySet()){CompoundTag c=new CompoundTag();c.putString("id",entry.getKey());ListTag data=new ListTag();entry.getValue().forEach(row->data.add(row.save()));c.put("data",data);sources.add(c);}t.put("sources",sources);
        }
        return t;
    }
    public static Part load(CompoundTag t, HolderLookup.Provider registry) {
        Kind k = Kind.byId(t.getString("kind").orElse("")); if (k == null) return null;
        Part p = new Part(k, Direction.from3DDataValue(t.getInt("face").orElse(0)), t.read("owner",net.minecraft.core.UUIDUtil.CODEC).isPresent() ? t.read("owner",net.minecraft.core.UUIDUtil.CODEC).orElseThrow() : null);
        if (t.read("identity",net.minecraft.core.UUIDUtil.CODEC).isPresent()) p.identity = t.read("identity",net.minecraft.core.UUIDUtil.CODEC).orElseThrow();
        p.hologramView=net.foundations.pl4.core.HologramProjection.view(p.face.ordinal(),t.contains("hologramView")?t.getInt("hologramView").orElse(0):3);
        p.layoutRevision=Math.max(0,t.getLong("layoutRevision").orElse(0L));
        p.displayOutward=t.getBoolean("displayOutward").orElse(false);p.energySystem=net.foundations.pl4.core.EnergyValues.system(t.getString("energySystem").orElse(""));
        p.targetChannel=ReaderChannels.sanitize(t.getString("targetChannel").orElse(""));
        p.targetQuery=ReaderChannels.clean(t.getString("targetQuery").orElse(""));p.targetLabel=t.getString("targetLabel").orElse("");
        p.targetPage=Math.clamp(t.getInt("targetPage").orElse(0),0,65535);p.targetCount=Math.max(0,t.getInt("targetCount").orElse(0));
        ListTag aliases=t.getList("channelNames").orElseGet(ListTag::new);for(int i=0;i<Math.min(64,aliases.size());i++){CompoundTag c=aliases.getCompound(i).orElseGet(CompoundTag::new);String id=ReaderChannels.sanitize(c.getString("id").orElse(""));String label=ReaderChannels.clean(c.getString("name").orElse(""));if(!id.isEmpty()&&!label.isBlank())p.channelNames.put(id,label);}
        p.inputFilter=DisplayElements.clean(t.getString("inputFilter").orElse(""),256);p.outputFilter=DisplayElements.clean(t.getString("outputFilter").orElse(""),256);
        p.inputFilterMode=TransferFilters.mode(t.getString("inputFilterMode").orElse(""));p.outputFilterMode=TransferFilters.mode(t.getString("outputFilterMode").orElse(""));
        p.resourceEscrow=!t.contains("pendingEnergy")&&t.getBoolean("resourceEscrow").orElse(false);
        p.statementsFalse=t.getBoolean("statementsFalse").orElse(false);p.receiverMode=Math.max(0,Math.min(3,t.getInt("receiverMode").orElse(0)));p.redstoneOutput=t.getBoolean("redstoneOutput").orElse(false);p.statementsAll=!t.contains("statementsAll")||t.getBoolean("statementsAll").orElse(false);p.signalStrength=t.contains("signalStrength")?Math.clamp(t.getInt("signalStrength").orElse(0),0,15):15;
        ListTag statementTags=t.getList("statements").orElseGet(ListTag::new);for(int i=0;i<Math.min(statementTags.size(),net.foundations.pl4.core.SignalRules.MAX_STATEMENTS);i++){CompoundTag s=statementTags.getCompound(i).orElseGet(CompoundTag::new);try{var statement=new net.foundations.pl4.core.SignalRules.Statement(UUID.fromString(s.getString("id").orElse("")),s.getString("reader").orElse(""),s.getString("key").orElse(""),s.getString("operator").orElse(""),s.getDouble("threshold").orElse(0.0));if(p.statements.stream().noneMatch(old->old.id().equals(statement.id())))p.statements.add(statement);}catch(IllegalArgumentException ignored){}}
        p.label=t.getString("label").orElse(""); p.filter=t.getString("filter").orElse(""); p.selected=t.getString("selected").orElse(""); p.metric=t.getString("metric").orElse(""); p.mode=t.getString("mode").orElse("");
        p.comparison=t.getString("comparison").orElse(""); p.threshold=t.getDouble("threshold").orElse(0.0); p.index=t.getInt("index").orElse(0); p.priority=t.getInt("priority").orElse(0); p.signal=t.getInt("signal").orElse(0);
        p.color=t.getInt("color").orElse(0); p.transferMode=t.getInt("transferMode").orElse(0); p.items=t.getBoolean("items").orElse(false); p.fluids=t.getBoolean("fluids").orElse(false); p.energy=t.getBoolean("energy").orElse(false);
        p.energyConvert=t.getBoolean("energyConvert").orElse(false);p.energyInput=net.foundations.pl4.core.EnergyConversion.unit(t.getString("energyInput").orElse(""));p.energyOutput=net.foundations.pl4.core.EnergyConversion.unit(t.getString("energyOutput").orElse(""));
        p.energyVoltage=t.contains("energyVoltage")?Math.clamp(t.getInt("energyVoltage").orElse(0),1,1048576):32;
        p.pendingEnergyUnit=net.foundations.pl4.core.EnergyConversion.unit(t.getString("pendingEnergyUnit").orElse(""));
        p.pendingEnergyJRate=Math.max(0,t.getInt("pendingEnergyJRate").orElse(0));p.pendingEnergyEURate=Math.max(0,t.getInt("pendingEnergyEURate").orElse(0));p.pendingEnergyEDRate=Math.max(0,t.getInt("pendingEnergyEDRate").orElse(0));
        p.pendingEnergyCredits=Math.max(0,t.getLong("pendingEnergyCredits").orElse(0L));p.energyEscrow=!t.contains("pendingEnergy")&&t.getBoolean("energyEscrow").orElse(false);
        for(int page=0;page<DisplayElements.MAX_PAGES;page++)p.pageNames.set(page,DisplayElements.clean(t.getString("pageName"+page).orElse(""),32));
        p.clockPulse=Math.clamp(t.getInt("clockPulse").orElse(0),0,24000);p.clockPhase=Math.clamp(t.getInt("clockPhase").orElse(0),0,23999);p.clockPaused=t.getBoolean("clockPaused").orElse(false);
        p.inputChannel=DisplayElements.clean(t.getString("inputChannel").orElse(""),48);p.outputChannel=DisplayElements.clean(t.getString("outputChannel").orElse(""),48);
        p.blockedFaces=t.getInt("blockedFaces").orElse(0) & 63; p.descending=t.getBoolean("descending").orElse(false); p.whitelist=t.getBoolean("whitelist").orElse(false); p.ticks=t.getLong("ticks").orElse(0L);
        p.resourceTransferFault=t.getString("resourceTransferFault").orElse("");
        if(p.resourceTransferFault.length()>512)p.resourceTransferFault=p.resourceTransferFault.substring(0,512);
        p.itemTransferFault=t.getString("itemTransferFault").orElse("");
        if(p.itemTransferFault.length()>512)p.itemTransferFault=p.itemTransferFault.substring(0,512);
        p.itemEscrowCount=Math.max(0,t.getInt("itemEscrowCount").orElse(0));
        CompoundTag itemPayload=t.getCompound("pendingItem").orElseGet(CompoundTag::new);
        try{p.pendingItem=net.foundations.pl4.NbtStacks.item(registry,itemPayload);}catch(RuntimeException invalid){p.pendingItem=ItemStack.EMPTY;}
        if(t.contains("pendingItem")&&p.pendingItem.isEmpty()){p.opaqueItemEscrow=itemPayload.copy();p.itemTransferFault="Unresolved saved item escrow; manual inspection required";}
        else if(!p.pendingItem.isEmpty()&&p.itemEscrowCount>0)p.pendingItem.setCount(p.itemEscrowCount);
        CompoundTag fluidPayload=t.getCompound("pendingFluid").orElseGet(CompoundTag::new);
        try{p.pendingFluid=net.foundations.pl4.NbtStacks.fluid(registry,fluidPayload);}catch(RuntimeException invalid){p.pendingFluid=FluidStack.EMPTY;}
        if(t.contains("pendingFluid")&&p.pendingFluid.isEmpty()){p.opaqueFluidEscrow=fluidPayload.copy();p.resourceTransferFault="Unresolved saved fluid escrow; manual inspection required";}
        p.pendingEnergy=Math.max(0,t.getInt("pendingEnergy").orElse(0));
        ListTag links=t.getList("links").orElseGet(ListTag::new); for(int i=0;i<Math.min(links.size(),64);i++) p.links.add(Link.load(links.getCompound(i).orElseGet(CompoundTag::new)));
        ListTag elements=t.getList("elements").orElseGet(ListTag::new); for(int i=0;i<Math.min(elements.size(),32);i++){Element e=Element.load(elements.getCompound(i).orElseGet(CompoundTag::new));UUID original=e.id();if(p.elements.stream().anyMatch(old->old.id().equals(original)))e=new Element(e.spec().identity(UUID.randomUUID()));p.elements.add(e);}
        p.displayMode=t.contains("displayMode")?DisplayElements.Mode.parse(t.getString("displayMode").orElse("")):(p.elements.isEmpty()?DisplayElements.Mode.AUTO_LIST:DisplayElements.Mode.CUSTOM);p.displayPage=Math.clamp(t.getInt("displayPage").orElse(0),0,7);p.layoutWidth=t.contains("layoutWidth")?Math.clamp(t.getInt("layoutWidth").orElse(0),8,DisplayElements.MAX_CANVAS):DisplayElements.WIDTH;p.layoutHeight=t.contains("layoutHeight")?Math.clamp(t.getInt("layoutHeight").orElse(0),9,DisplayElements.MAX_CANVAS):DisplayElements.HEIGHT;
        ListTag rows=t.getList("rows").orElseGet(ListTag::new); for(int i=0;i<Math.min(rows.size(),256);i++) p.rows.add(Row.load(rows.getCompound(i).orElseGet(CompoundTag::new),registry));
        ListTag choices=t.getList("readerChoices").orElseGet(ListTag::new);for(int i=0;i<Math.min(64,choices.size());i++){CompoundTag c=choices.getCompound(i).orElseGet(CompoundTag::new);p.readerChoices.add(new ReaderChoice(c.getString("id").orElse(""),c.getString("name").orElse(""),c.getString("kind").orElse("")));}
        ListTag sources=t.getList("sources").orElseGet(ListTag::new);int budget=256;for(int i=0;i<Math.min(8,sources.size());i++){CompoundTag c=sources.getCompound(i).orElseGet(CompoundTag::new);ListTag data=c.getList("data").orElseGet(ListTag::new);List<Row> list=new ArrayList<>();for(int n=0;n<Math.min(64,data.size())&&budget>0;n++,budget--)list.add(Row.load(data.getCompound(n).orElseGet(CompoundTag::new),registry));p.sourceRows.put(c.getString("id").orElse(""),List.copyOf(list));}
        ListTag channels=t.getList("targetChoices").orElseGet(ListTag::new);for(int i=0;i<Math.min(64,channels.size());i++){CompoundTag c=channels.getCompound(i).orElseGet(CompoundTag::new);p.targetChoices.add(new ReaderChoice(c.getString("id").orElse(""),c.getString("name").orElse(""),c.getString("kind").orElse("")));}
        p.status=t.getString("status").orElse("");
        p.canvasWidth=Math.clamp(t.getInt("canvasWidth").orElse(0),1,16);p.canvasHeight=Math.clamp(t.getInt("canvasHeight").orElse(0),1,16);
        p.canvasColumn=Math.clamp(t.getInt("canvasColumn").orElse(0),0,p.canvasWidth-1);p.canvasRow=Math.clamp(t.getInt("canvasRow").orElse(0),0,p.canvasHeight-1);p.canvasMask=t.getInt("canvasMask").orElse(0)&15;
        return p;
    }
}
