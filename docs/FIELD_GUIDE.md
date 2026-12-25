# Foundations PL4 Field Guide

Minecraft 1.21.1 / NeoForge / Foundations PL4 0.2.0-rc.1-dev

## Welcome to Foundations PL4

Start with one chest. Turn its contents into a useful live monitor.

### WELCOME

Foundations PL4 helps you see what is happening inside your storage and machines. Connect a target, read its data, then choose how a monitor should present it. A simple chest counter is enough to learn the whole loop.

### CONNECT  /  READ  /  DISPLAY

A Node touches the target. Data Cables carry the connection. A Reader turns the target into inventory, fluid, energy or information samples. A Display presents those samples as text, item or block pictures, grids, fluid tanks or bars.

### BEGIN HERE

Use the Tutorial > button below in two-page mode, or open First inventory monitor in the chapter list. The walkthrough uses a chest, 17 stone and 3 dirt, with a check after every stage. Nothing in the guide moves items, places blocks or changes your layout for you.

### BUILD AT YOUR PACE

After the first monitor, try From list to block icon, Your first energy monitor, Grow a large display, Hologram walkthrough and Hammer walkthrough. Network, Display and Reference tabs explain the individual components in more detail.

### THIS EDITION

This guide covers Foundations PL4 on Minecraft 1.21.1 / NeoForge. Practical Logistics 2 is the visual reference; the unfinished PL3 project is not the feature checklist. Some original GSI interactions and integrations are still pending. See Port status and credits for the boundaries.

### THE GUIDE ITEM

Craft one Minecraft book with one sapphire accepted by c:gems/sapphire. Right-click the resulting Field Guide in the air. The existing foundations_pl4:plguide ID, recipe and saved bookmarks are retained.

## First inventory monitor

A chest, two test stacks and a compact reader/display pair.

### 1  /  WHAT YOU NEED

For the first build, keep it simple: grab a chest, a Node, a few Data Cables, an Inventory Reader, one normal Display Screen and an Operator. A Large Display works too, but one panel is easier to learn on. Put exactly 17 stone and 3 dirt in the otherwise empty chest; those numbers give you an easy sanity check later.

### 2  /  HOOK UP THE CHEST

Place the Node on an exposed face of the chest, then click the Node with a Data Cable so the cable centre shares the same multipart host. Run the cable a short distance away. You should see the Node still facing the chest with a visible connector leading into the cable.

### 3  /  GIVE THE NETWORK A READER

Mount the Inventory Reader on the data network and leave its outward face clear for the screen. Before covering it, right-click the reader and name it chest_demo. Open Data and confirm it can already see 17 stone and 3 dirt. If those numbers are wrong, fix the Node/cable side before touching the display.

### 4  /  SNAP ON THE SCREEN

Click the reader's outward face with the Display Screen. The screen uses its own display slot, so it does not need a separate cable branch. Normal right-click edits the screen; empty-hand Shift-right-click still reaches the reader underneath.

### 5  /  POINT IT AT chest_demo

Open the screen editor, use ? for Data / Settings, and select chest_demo as the Reader. Leave View on AUTO_LIST for this first test. Close the editor and you should see the same 17 stone and 3 dirt that were visible in the reader Data tab.

### 6  /  MAKE SURE IT IS LIVE

Drop five more stone into the chest. After the normal sampling delay, the display should move from 17 stone to 22 stone. Remove one dirt and it should fall from 3 dirt to 2 dirt. That proves you are looking at live reader data rather than a static item picture.

### NOT WORKING YET?

Return to the reader Data tab first. Empty data points to the Node, machine side or cable ports. Correct reader data but an empty monitor points to reader selection, display view/page or facing. Use the Operator to check disabled ports. See Reader + display and Troubleshooting before rebuilding the entire network.

## From list to block icon

Replace automatic text with a real stone model and live quantity.

### 1  /  OPEN THE SCREEN EDITOR

Use the working chest_demo screen from the last tutorial. Right-click the monitor, then press + on its left toolbar. The toolbar stays on the screen while the help/key hints stay on your own HUD, so you can work close to the panel without your hand hiding the instructions. Right-click is Back throughout the editor stack.

### 2  /  PICK A BLOCK PICTURE

Choose Block model, select chest_demo as the Reader, then Pick the stone row. Leave Static resource blank so the element stays tied to the live reader entry. If the source is an ingot or tool rather than a block item, use Item icon instead.

### 3  /  PLACE IT ON THE CANVAS

Leave Quantity enabled and add the element. The screen switches to CUSTOM and opens the page that received the new element. You should now see a stone block with its live count instead of the old text-only inventory list. If the server rejects the edit, your existing layout stays untouched.

### 4  /  MOVE AND RESIZE IT

Click the block picture to select it. Drag the element itself to move it, or grab any bright corner bracket to resize while the opposite corner remains anchored. G toggles snapping and E opens Properties. Change the chest contents once more and make sure the quantity follows.

### 5  /  TRY A SMALL GRID

Add an Inventory grid with chest_demo as the Reader. New grids start at 3 columns, which is a useful size for most panels. Columns changes the real grid and the Properties screen previews the result; Offset skips earlier rows. Put it on another page if you want to compare layouts without overlap.

### VIEW IS NOT READER MODE

Reader data modes decide what is measured. Display View decides AUTO_LIST versus CUSTOM. Element Type decides the actual renderer. Switching to AUTO_LIST keeps the custom elements saved; switch back to CUSTOM to see them again. Saving an element to another page now reveals that page automatically.

## Your first energy monitor

Use the correct reader, machine face and unit before drawing a bar.

### 1  /  START WITH KNOWN POWER

Pick a charged machine or battery whose own GUI shows stored energy and capacity. Put a Node on a side that actually exposes energy; multiblocks often require a controller or power port rather than any random casing. Note the machine's numbers before you connect PL4.

### 2  /  ADD AN ENERGY READER

Connect an Energy Reader to the same data network and name it power_demo. AUTO is a good first choice, or choose FE, EU or J when you specifically want that provider. Compare the Reader's Data tab with the machine GUI before building a fancy screen.

### 3  /  KEEP THE UNIT HONEST

FE, Mekanism Joules and GTCEu EU are reported in their own units. PL4 does not silently convert them into one made-up number. A blocked side or unsupported machine should give you a diagnostic instead of pretending the battery is empty.

### 4  /  TURN IT INTO A BAR

On a display, choose power_demo and add a Progress / energy bar using a row that has both a current value and a capacity. Keep Quantity on if you want the number over the bar. The fill should match the percentage shown by the machine itself.

### 5  /  WATCH IT MOVE

Charge or drain the machine and wait for the next sample. Both the number and the bar should follow. Remember that stored/capacity is not the same thing as generation or transfer rate; use separate data when a machine exposes those values.

## Grow a large display

Extend an edge without turning the new panel sideways or losing its layout.

### 1  /  BUILD ONE WORKING TILE

Start with a single Large Display that already shows one custom element. It is much easier to prove expansion works when you know the original tile, reader selection and layout are healthy first.

### 2  /  EXTEND FROM AN EDGE

Hold another Large Display and click a thin side edge of the existing panel, or click near that edge on the front. The new tile should extend in the same plane and facing. Clicking the middle does not guess a direction; sneak-place if you deliberately want an independent panel.

### 3  /  FILL THE RECTANGLE

Joined displays form filled rectangles. A 2 by 2 screen needs all four positions; one extra tile beside a taller display is only an L-shape until the missing cell is filled. The supported maximum is 16 by 16 tiles. PL4 never spends extra panels automatically to complete a row.

### 4  /  CHECK THE LAYOUT SURVIVED

Extend left or upward so the logical top-left controller has to change, then check your original element. The shared layout should remain where you put it. Splitting a joined board leaves the pieces with the last shared settings rather than resurrecting old hidden per-tile layouts.

### 5  /  RELOAD IT ONCE

Save and reopen a copied world. Facing, reader selection, pages and custom positions should survive. Joining screens is visual only; it must not bridge otherwise separate machine or transfer networks.

## Hologram walkthrough

Place a projector, choose its view, then bind a real data element.

### 1  /  START WITH WORKING DATA

Mount a normal or Advanced Holographic Display on a supported visual connection and bind it to a reader you already know works. That way, if the projection looks wrong, you are debugging the projector rather than wondering whether the network is empty.

### 2  /  AIM THE PROJECTOR

For floor or ceiling mounts, Settings > View rotates the readable projection north, east, south or west. Wall projectors derive their direction from the mounting face. The flat-screen Front inward/outward option is not the hologram direction control.

### 3  /  GIVE IT SOMETHING OBVIOUS

Add a short Text / value or Item icon first. A simple, obvious element makes orientation and spacing easier to judge than a busy page. R17 measures projection clearance from the emitter hardware itself: normal and Advanced holograms leave a 0.04-block gap between the canvas edge and the emitter. Floor and wall panels sit directly above the emitter; ceiling panels sit below it.

### 4  /  WALK AROUND THE PLANE

Look from the front, rear and a shallow side angle. Text should stay readable rather than mirror, floor/ceiling text should stay upright, and the projector/cables should no longer cut through the data plane. The projection is still a flat two-sided surface, not a volumetric object.

### SCOPE

Holograms stay independent rather than joining into Large Display rectangles. R17 fixes the projection origin and retains readable two-sided orientation, but it does not claim the complete historical advanced/volumetric GSI system. If something still looks wrong, report normal vs Advanced, mounting face and View direction.

## Hammer walkthrough

Use the three-block machine and its actual two-slot inventory.

### 1  /  GIVE IT ROOM TO SWING

Place the Forging Hammer with two clear air blocks above the base. Those upper cells belong to the hammer structure. If an older hammer is obstructed, it pauses instead of deleting the blocks above it.

### 2  /  OPEN THE HAMMER

Right-click the base or either upper piece. The GUI has a real input slot, output slot and your inventory; you do not need to hand-feed or hand-extract items the way the early port did.

### 3  /  TRY THE DEFAULT RECIPE

Put one item accepted by c:stones into the input. With the default datapack this produces four stone plates. Recipe counts, processing time and cooldown are data-driven, so a modpack or KubeJS script may intentionally change the result.

### 4  /  LET THE CYCLE FINISH

Watch the progress arrow and hammer head, then collect the output after the cycle. A full or incompatible output must stop processing without eating another input. Cooldown finishes before the next strike begins.

### 5  /  THEN AUTOMATE IT

Once the manual cycle works, try a hopper or your preferred supported pipe: automation inserts into input and extracts from output. Prove the simple route first before burying the hammer inside a larger logistics chain.

## Using the Field Guide

Search, tabs, bookmarks and readable pages.

### NAVIGATION

The four side tabs group chapters into Welcome and tutorials, Networks, Displays and Reference. A section click clears search/bookmark filters and selects a chapter in that section, so the right page cannot silently remain on an unrelated chapter. Select a chapter on the left; each pane scrolls separately. Welcome returns to the landing page; its Tutorial > button starts the inventory walkthrough. Home also returns to Welcome when search is not focused.

### SEARCH AND BOOKMARKS

Search matches chapter titles, summaries and body text across all chapters. Clear the search to return to the selected section. The star bookmarks the selected chapter; Bookmarks highlights when only saved chapters are shown. The last chapter and bookmarks are stored on this client only. Hover a chapter to read its summary below the list, without a tooltip covering either page.

### SMALL WINDOWS

At narrow GUI widths, Contents switches between the chapter list and reading page instead of shrinking the text. Drag a scrollbar thumb, click its track or use the mouse wheel. Escape closes the guide, including while Search has focus.

## Reader + display

A compact same-face assembly without a cable detour.

### MOUNT THE PANEL

Click the outward face of a reader with a normal, mini or large display. It uses a separate display slot, leaving the reader in place. The screen should be viewed from that outward side.

### ACCESS THE READER

Right-click opens the on-screen editor; ? opens Data / Settings. Shift-right-click with an empty hand opens the reader underneath. Sneak-use the Operator on the front panel to remove that component without deliberately breaking the entire host.

### INPUT IS NOT OUTPUT

A reader takes machine-network input behind it. Its front carries visual output. A cable on the front may feed remote displays, but is not a bridge for machine access or item/fluid/energy transfers.

### NO EXTRA BRANCH REQUIRED

A same-face reader/panel pair does not require a cable loop around its front. Place a Data Cable in the reader host centre to join its network input. A neighboring cable cannot supply a free lead through an empty endpoint cell.

## Nodes and targets

Attach the network to a real machine interface.

### MACHINE CONNECTION

A Node identifies the block on its mounted side as a data target. Attach it to the chest, tank, battery or machine face you intend to inspect, then connect the Node to Data Cable.

### SIDED ACCESS

The connected face matters. A modded machine may expose inventory, fluid or energy only on particular sides or ports. PL4 does not secretly scan every side or bypass a disabled side configuration.

### MULTIBLOCKS

Use a supported port or controller rather than an arbitrary casing. Two different casing blocks can expose the same underlying store; one Node at the authoritative port avoids double counting.

### UNLOADED TARGETS

PL4 observes loaded targets and does not force-load chunks. Restore the loaded connection before expecting live rows.

## Cables and ports

Directional multipart wiring and operator controls.

### TWO CABLE FAMILIES

Data Cable carries the machine data network. Redstone Cable carries its redstone network. The families do not connect interchangeably.

### LOCAL AND EXTERNAL PORTS

A compatible cable centre can share a host with face components. Place a cable in every cell of the run, including cells containing mounted Nodes or Readers. Endpoints do not extend neighboring cables through their own empty centre. Reader network input and visual output remain separate.

### OPERATOR

Right-click a cable arm with the Operator to disable or re-enable that port. When permitted, the corresponding neighbor cable port is toggled too. Sneak-right-click removes one selected component; its settings and pending transfer state stay with its dropped item. Sneak-right-click away from PL4 parts to switch to Info mode: clicks then show a part's network size, signal and status without changing anything.

### BLOCKING AND OWNERSHIP

An occupied face, disabled port, different cable family, overlapping part or protected position can reject placement or connection. Do not defeat this by routing a cable through the same blocked face.

## Inventory Reader

Counts, filters and inventory views.

### DATA FIRST

Open Data on the Inventory Reader before configuring a display. It lists supported item-handler inventories reached through Nodes. Click a data row to copy its key for a display element.

### SETTINGS

Name identifies this reader to a display. Filter IDs / tags accepts the port filter syntax; allow/exclude selects the filter direction. Sort chooses high or low values first. Data selects LIST, STACK, SLOT, POS, STORAGE or CHANNEL; index selects a slot or channel where applicable. This controls the data, not whether a display draws a block, item, grid or bar.

### CURRENT LIMITS

The sampler groups bounded visual component variants separately and includes a one-item picture with each sampled item row. Quantities remain separate from that picture. Nested container inventories and block-entity data are excluded. Oversized visual metadata falls back to the base item; this can merge those fallback variants. Multiple access points to a combined inventory may duplicate it; use one authoritative target when validating totals.

### PICTURES AND QUANTITIES

In the display editor choose Item icon, Block model or Inventory grid. Pick the reader and actual row key. A key with a variant suffix selects that specific visual variant; a plain item ID matches the first such variant. Block model requires an actual block item. A STORAGE row is numeric and has no item picture. Exact and compact quantities are optional overlays, not ItemStack sizes limited to 64.

## Fluid Reader

Read compatible tanks in millibuckets.

### CONNECT A TANK

Put a Node on the tank fluid-handler face. Connect a Fluid Reader to the data network and inspect Data. Tank amounts, capacity and fluid IDs are available when exposed by the target.

### FILTER AND DISPLAY

Filter by fluid IDs/tags as needed. Choose Fluid tank for a tinted still-texture fill, Fluid grid for one icon per sampled fluid, or Progress / energy bar for a numeric storage row. Tanks fill bottom-up from stored/capacity; grids show a fluid sample rather than a fullness meter. Per-fluid capacity sums the nonempty exposed tanks that contain that fluid; STORAGE includes all reported tank capacity. This is not a per-tank selection editor.

### READING IS NOT PUMPING

A Fluid Reader only observes. Actual movement requires configured Transfer Nodes and a source/destination that allow extraction/insertion. Real modded tank behavior still needs validation in your pack.

## Energy Reader

Keep FE, EU and Joules in their native units.

### SELECT ENERGY

Connect a Node to an exposed energy face. Add an Energy Reader, give it a unique name such as power_main, and inspect Data. Point the display Reader name to power_main; an Inventory Reader will not supply power values.

### PROVIDERS

AUTO prefers a usable optional native provider, then FE. FE uses the NeoForge storage capability. J queries an exposed Mekanism strict-energy handler. EU queries GTCEu energy information/container interfaces. Optional native providers are read-only and depend on the installed mod version.

### DATA KEYS

FE total: storage.
EU total: storage:eu.
Joule total: storage:j.
Totals are separate; PL4 does not add unlike energy units or assume conversion constants.

### CHECK THE MACHINE

A supported empty battery can report zero. Missing, unloaded, blocked or unsupported storage is not invented as a zero-capacity battery. Compare stored/capacity with the machine own GUI. These values are not generation or consumption per tick.

### BOUNDARIES

Transfer Nodes support FE and optional native Mekanism J, GregTech EU and Electrodynamics/Voltaic Joules, with explicit server-controlled conversion. This is not universal energy support: AE2-native grids, IC2-specific power and Create stress/RPM are not added here. Very large telemetry above 2^53 may lose integer precision.

### CREATE KINETICS

Use your existing Energy Reader and choose Energy: CREATE in its Settings. A Node must touch a loaded Create kinetic block entity. Rows show signed RPM, theoretical RPM, network stress/capacity in SU, and overstress. The reader switches to a brass gear-and-gauge model. This is read-only monitoring: it does not consume stress, transmit shafts, drive motors or convert torque to FE. Repeated machines can show the same network stress; those readings are not added into a battery total. Missing or unsupported APIs report unavailable rather than fake zero power.

### AE2 GRID ENERGY

Choose Energy: AE2 on an Energy Reader connected to an AE2 in-world grid-node host. PL4 reads the attached side and reports native AE storage/capacity, average usage/injection in AE/t and powered state. Multiple connected nodes belonging to the same grid are sampled once. A disconnected or hidden side is unsupported. AE is kept separate from FE and other units. The reader uses a purple grid-gauge model. This adapter does not insert or extract AE power; ordinary FE-exposing Energy Acceptors still use the existing FE transfer path.

### OPTIONAL ADAPTER POLICY

Servers can disable Create or AE2 monitoring in energyReader.createKinetics and energyReader.ae2GridEnergy. Both adapters are optional; PL4 starts without either mod. Create 1.21.1 API contracts were reviewed; a supported official Create 26.3 release has not been verified. The 26.3 PL4 jar carries the optional adapter, but this does not establish compatibility with a future Create port. See docs/INTEGRATION_STATUS.md for implemented, unfinished and version-blocked work.

## Info and Network Readers

World, entity and network information.

### INFO READER

On a CUSTOM display, right-click an item picture or grid with an empty hand to take that stack, or while holding items to store them. Click a fluid with an empty bucket to fill it, or with a full bucket to store it. Grids with Page buttons on show < and > when more fits than one page. Sneak-use opens settings instead. The current sampler covers selected numeric properties such as position, redstone, time/weather, hardness, growth and selected machine/entity values. Supported rows depend on the target. Not every mod property has a provider.

### NETWORK READER

Use the Network Reader for current host/component and target counts. It is a diagnostic view, not the full historical channel editor.

### DISPLAY A VALUE

Use Data to discover actual row keys. Copy the key, select this reader on your display, then add a text or bar element.

## Displays and the element editor

Choose actual item, block, grid, fluid, text or bar elements.

### CHOOSE A PANEL

Mini, normal and large flat panels use separate display mounting slots. Normal and mini displays stay individual. Large panels form a rectangular shared canvas. The same typed elements also draw on holographic displays. Joining screens does not join machine or transfer networks.

### OPEN THE EDITOR

Right-click a display to open its world-space editor. The left-edge tools remain visible while that local player is editing, but contextual tool help is shown in the player HUD rather than painted onto the monitor. This keeps the monitor readable up close and prevents the held hand from covering instructions. Right-click is Back throughout the display editor stack; Escape closes the editor. Empty-hand Shift-right-click a paired panel still opens the reader underneath.

### ADD A BLOCK OR ITEM

Click + on the left. Cycle Type to Block model or Item icon. Pick Reader (or keep the display default), then Pick the actual data key. Set position, size, caption and optional Quantity. Colour can be typed as hex or chosen from the visual Palette menu, which previews and fills the hex field. Add element saves the typed element and changes the display to CUSTOM. Block model requires a BlockItem, so an ingot cannot silently become a block. A missing or incompatible sample shows a diagnostic, not the old inventory list.

### PRESENTATION TYPES

Text / value draws a caption and optional live numeric row. Item icon uses the item GUI model. Block model draws the block default-state model. Inventory grid lays out actual item pictures; new grids default to 3 columns, and Columns changes the real grid count with an on-screen preview. Offset skips source rows. Fluid tank draws a tinted graphical fill. Fluid grid uses the same column control for fluid samples. Progress / energy bar draws a horizontal or vertical value/capacity fill. Numeric storage rows are intended for Text or Bar.

### READERS AND STATIC PICTURES

Each element may use the display reader or a specifically selected reader visible on that display network. The picker does not search private or unrelated networks. Up to eight explicit reader bindings are supported; explicit previews contain at most 64 rows each and 256 rows combined. An optional static item/fluid ID draws a fixed sample of one, not a live inventory quantity. Selecting a data key clears the static ID.

### MOVE RESIZE EDIT

Click an element to select it. Drag to move; drag any of the four bright corner brackets to resize while the opposite corner stays anchored. # or G toggles a four-pixel snap. E edits properties; X or Delete removes the selected element; C or Ctrl+D duplicates it. ^ and v reorder elements inside the icon/text layer categories. Large joined displays use their dynamic whole-board canvas; smaller displays keep their bounded logical canvas. Quantities remain above icons; editing controls remain above both.

### PAGES AND AUTOMATIC MODE

The bottom < and > controls select one of eight saved pages. Properties can assign an element to another page. Up to 32 elements are stored across all pages and up to 128 item/fluid pictures are drawn on one canvas at a time. ? opens Data / Settings; View switches between AUTO_LIST and CUSTOM. AUTO_LIST is an explicit top-aligned table with up to 24 rows when space permits, not a fallback. Its footer shows displayed and received row counts. An empty custom layout stays blank. Switching modes retains saved elements.

### SAFE SAVING

Drag updates are local until mouse release. The server checks the clicked tile, identity, edit permission, distance and canvas membership, then commits a revisioned change. A stale edit is rejected instead of overwriting another editor or a newer joined layout. Reopen properties after a conflict and review the latest settings. This is a bounded PL2-style editor pass, not the complete historical GSI action/container system.

### VIEWING FRONT

? then Settings > Front changes inward/outward viewing without moving mounting slots or cable ports. A new reader-mounted panel faces outward. Older panels retain their explicit front. For floor/ceiling holograms use View instead; their text remains upright and readable from either side.

### ORGANIZE AND LINK

Layers offers Group, Ungroup, Lock, Unlock, Hide and Show. World selection expands a group; unlock elements before moving or deleting them. Hidden elements stay in Layers. Properties adds background/border hex colours (blank = none) and a Click page destination. In CUSTOM view, right-click the visible element to change page. Only players allowed to edit the canvas can activate a link. Sneak-use bypasses links; on a covered reader it retains the existing reader shortcut. Pages lets you rename each slot. Names are not included in element-only undo or templates.

## Expand a large screen

Side-click extension that preserves plane and layout.

### EXTEND THE EDGE

Hold another Large Display and click the thin side edge of an existing Large Display. You can also aim near the rim of its front/back surface. The new tile is placed beside that edge with the same mounting face and viewing front.

### AIM AT THE RIM

A click in the centre is not an extension direction. Aim within the outer fifth of the panel, or at the physical side. Sneak-place to use ordinary independent placement instead of edge extension.

### JOIN RULES

Joined panels must share owner, type, plane, mount and viewing front. A complete rectangle may be at most 16 tiles wide and 16 high. There must be no holes. During an L-shaped intermediate build, tiles remain individually usable until the rectangle is complete.

### KEEP YOUR CONTENT

The active selection, colour and layout are mirrored to members of a valid canvas. Extending left/up, removing the old top-left controller, saving or reloading no longer intentionally replaces that layout with a blank tile. Split pieces keep the last shared settings.

### MERGING CONFIGURED SCREENS

When two configured canvases merge, the newest stored layout revision wins. Deterministic ties prefer an existing controller then the new top-left. Back up distinct layouts before joining; a canvas has one shared layout.

### REJECTED PLACEMENT

Solid blocks, conflicting host parts, ownership/protection, world limits and unloaded positions reject extension without consuming the display. A saved display item adopts the existing canvas plane/front/layout when used to extend it.

## Holographic displays

Readable projections instead of backwards flat-screen text.

### SEPARATE PROJECTOR AND TEXT

A holographic display is a projector, not a monitor skin glued to the base. R17 moves the readable canvas from the physical emitter hardware: directly above the normal projector's emitter bar or the Advanced emitter, with a 0.04-block edge gap. Ceiling panels project below the emitter.

### READ FROM EITHER SIDE

Walk around the projected plane and it should remain readable from either side. The rear uses its own right-handed frame instead of mirrored letters. The plane does not rotate to chase the camera; it simply has two readable sides.

### VIEW DIRECTION

Floor and ceiling projectors start from the placing player's direction. Settings > View steps through the four horizontal directions. Wall projectors use their mounting face. Changing View rotates the projection without dragging the projector base or cable connection around.

### DATA AND LIMITS

Use the same reader bindings and typed display elements as the other screens. Holograms do not join into Large Display rectangles. R17 improves emitter-relative spacing/orientation; full historical advanced hologram/GSI parity remains future work.

## Remote displays

Export reader telemetry without joining machine networks.

### VISUAL OUTPUT

The reader outward side can feed a separate compatible visual cable run. A display on that run can select the exporting reader. This is useful when the screen is not directly attached to the reader.

### ISOLATION

That visual export must not authorize an attached Transfer Node to access the source machine inventory, tank or power. It only exposes reader rows. Keep machine-network cabling and visual export intent distinct.

### NO ROWS

Check the reader Data tab, output direction, cable family and disabled ports. Check the display selected reader name. A larger screen with no supported source is still an empty screen.

## Forging Hammer

Three-block machine with a native inventory.

### PLACE THE MACHINE

Leave two clear air blocks above the base. The hammer occupies a three-block-tall structure. Placement must not replace a roof or other obstruction. An obstructed older hammer pauses and preserves inventory.

### USE THE INVENTORY

Right-click the base or either upper part. Put an ingredient in the left slot; collect the result at the right. Shift-click moves compatible stacks. The arrow shows processing progress; cooldown returns the hammer before another stroke.

### AUTOMATION AND REMOVAL

Automation inserts input and extracts output. The result slot rejects insertion. Removing an upper part dismantles the base; take normal precautions with machine inventory. The upper structure parts have no separate item drops.

### RECIPE TIMES

Bundled recipes use 100 processing ticks and 200 cooldown ticks. A datapack or KubeJS custom recipe can change those durations. The currently active recipe data is authoritative.

## Materials and recipes

Sapphires, plates and the guide recipe.

### SAPPHIRE

The port registers sapphire ore, sapphire and sapphire dust. Overworld generation is configured in its datapack world-generation resources; it is not a promise to match every historical vein rule.

### BUNDLED FORGING

1 tagged stone -> 4 Stone Plates.
1 tagged diamond -> 4 Etched Plates.
1 tagged redstone dust -> 4 Signalling Plates.
1 tagged ender pearl -> 4 Wireless Plates.
1 tagged sapphire -> 1 Sapphire Dust.
1 tagged sapphire ore -> 2 Sapphire Dust.

### FIELD GUIDE

Combine a book and a tagged sapphire gem in a crafting grid. The result is the Foundations PL4 Field Guide. Pack recipes can override these defaults; consult the active recipe data.

## Wireless links and Arrays

Bind explicit targets without an external core.

### EMITTER TO RECEIVER

Sneak-right-click one of your data emitters with a Transceiver to bind it, then right-click a matching receiver. Redstone emitters/receivers use their matching family. Ownership and configured wireless permissions still apply.

### ARRAY

Sneak-right-click a block target with a Transceiver to bind its position and side, then use the bound tool on an Array or choose Add held link in the Array settings. Up to eight validated block links are saved. Entity links belong on an Entity Node, not an Array. The original eight physical transceiver inventory slots are not reproduced.

### ENTITY LINK

Use the Entity Transceiver on a living entity to bind its identity, then add the held link to an Entity Node. Its settings also provide a searchable, paged list of nearby living-entity candidates. The server validates submitted identities before adding them. An unlinked Entity Node can supply a nearby-entity count.

### LOADED WORLDS

Cross-dimension wireless is configurable. Linked targets still need to be loaded; PL4 does not force-load them. Clear links through component Settings when replacing a target.

### WIRELESS STORAGE

Wireless Storage opens a searchable, combined item list for the physical data network containing its bound Node or Transfer Node. Bind by sneak-using your Node, then use the tool to browse, withdraw items or deposit the offhand stack. Existing reader/display bindings must be rebound. Different item components remain separate variants. See Wireless Storage inventory below for the complete workflow.

### MANAGE SAVED LINKS

Array, Entity Node and receiver settings show individual saved links. Scroll to inspect dimensions, positions and sides, then remove an unwanted entry without clearing the others. Receivers offer searchable emitter candidates and Entity Nodes offer nearby entity candidates, with 16 choices per page. Add held link accepts the appropriate bound Transceiver. The server checks the target type, ownership where applicable, dimension policy and duplicate links; client-supplied coordinates do not create arbitrary links.

### WIRELESS STORAGE INVENTORY

Sneak-use Wireless Storage on your Node or Transfer Node, then use the tool to open its dedicated screen. It combines accessible sided item inventories connected through Nodes and Transfer Nodes in the same physical data network, not visual-only reader connections. Browse six item variants per page, search names or resource IDs, and sort by name or quantity. Withdraw 1 or up to 64 items across matching sources, Refresh, or Deposit offhand across available inventories. Hold the tool in your main hand and the deposit stack in your offhand. Different item components stay separate. Target chunks must already be loaded; scans are bounded to 256 endpoints and 4096 slots. Each action rechecks ownership, tool binding, topology, server wireless/transfer settings and directional filters. Disconnecting a source or losing access removes it from the next action; stale requests are rejected. Older reader/display bindings must be rebound to a Node. This screen handles items, not fluid storage.

## Transfer Nodes

Move items, fluids and supported native energy through the data network with explicit optional conversion.

### THE SIMPLE PAIR

For the most explicit setup, put a Transfer Node on the source and set it to REMOVE / EXPORT. Put another Transfer Node on the destination and set it to ADD / IMPORT. Connect both to the same data network. The REMOVE side extracts; the ADD side accepts. Explicit ADD destinations are preferred over ordinary Nodes when priorities tie.

### NORMAL NODES ARE ENDPOINTS

R16 restores the useful PL2-style network pool. A normal Node attached to a chest, tank or FE machine can be a passive endpoint. An ADD Transfer Node can import from normal Nodes on its data network. A REMOVE Transfer Node can export into normal Nodes. Normal Node to normal Node never moves resources by itself; a Transfer Node must drive the operation.

### MODES

PASSIVE moves nothing. ADD / IMPORT fills the block attached to that Transfer Node from eligible network sources. REMOVE / EXPORT drains the attached block into eligible network destinations. ADD / REMOVE remains explicit-peer only in this beta because the old PL2 directional channel/filter editor is not fully restored; this avoids blind passive-network ping-pong.

### FILTERS, PRIORITY AND RATES

Items and fluids use the Transfer Node filter on the direction that node controls. Higher-priority explicit Transfer Nodes are considered first; equal-priority endpoints rotate deterministically. Default per-cycle caps remain 64 items, 1000 mB and 10000 FE. A full destination is simulated before extraction, so it should not consume the source.

### SAFETY AND ESCROW

If a real provider accepts less than simulation promised, the driving Transfer Node keeps the remainder in persistent escrow and retries later. Resources inserted during a transfer cycle are not immediately re-extracted in that same cycle. Operator removal preserves pending escrow. Items, compatible fluid handlers and FE are transportable; Energy Reader support remains read-only telemetry. R1.5 Transfer Nodes separately add native Mekanism J, GregTech EU and Electrodynamics Joules plus explicit Input/Output conversion, with server ratios and loss settings.

### NATIVE OR CONVERT

Scroll in Transfer Node Settings to Conversion Off/On and Input/Output. Off keeps both types equal. REMOVE reads Input from its machine and offers Output to the network; ADD expects Input from the network and sends Output to its machine. Source Output must match destination Input. Ordinary Nodes expose FE only. Mek J and ED Joules are separate providers; use server-controlled conversion to bridge them. EU insertion uses the configured packet voltage and rejects a receiver rated below it. Route settings lock until pending escrow drains. See docs/ENERGY_TRANSFER.md for pack ratios, loss and packet/cap limits.

### NAMED ROUTES AND FAIRNESS

Nodes and Transfer Nodes have Input channel and Output channel fields. A source output must exactly match a destination input, including letter case. Blank matches blank; named routes never enter the blank pool. Drain all escrow before changing channels. Existing item/fluid filters apply as before. Equal-priority drivers and destinations rotate each network cycle; buffered drivers run first within each transfer phase. ADD/REMOVE remains explicit-peer only.

### DIRECTIONAL FILTERS

Receive and Send each have an IDs / #tags field and INHERIT, ALLOW or DENY mode. INHERIT keeps the normal Transfer Node filter; a passive normal Node remains unrestricted. ALLOW permits matching resources, DENY rejects them, and blank accepts all. Both source Send and destination Receive must accept an item or fluid before extraction. These filters are separate from exact input/output channel names. Drain buffered items, fluids and energy before changing route settings. ADD / REMOVE remains explicit-peer only.

## Redstone and clocks

Signal networks and simple numeric conditions.

### SIGNAL NETWORK

Redstone Nodes and emitters read the block they are attached to, and power reaching it. Set a Redstone Node to Output in Settings and it powers its attached block from the cable network instead. Redstone Cable carries the signal; receivers output it on every side. A Redstone Receiver can emit when any or all of its linked emitters are on or off.

### SIGNALLER

The Redstone Signaller uses its Reader name, Data key, comparison and threshold as a single condition until statements are added. In Settings, fill those fields and choose Add statement from fields. Save up to 16 conditions, select Match ALL or ANY, true or false, and set Output strength from 0 to 15. Remove statements individually; the last removal restores the single-condition fields. Missing data and ambiguous reader names are false, including with !=. Bind by reader UUID for stable identity. Statement lists survive world saves.

### CLOCK

A clock uses the Interval setting in ticks. The port samples/pulses with the network update cadence; very short requested timing is bounded. World-time rows are not wall-clock time.

### CLOCK CONTROLS

Clock settings include interval, pulse width, phase offset, pause/resume and reset. Pulse 0 keeps the legacy one-sample pulse. Pulse width is capped at the interval. Changes are sampled on the configured server network tick, so pulses shorter than that sampling interval are not guaranteed to be observable. Pause forces output low and retains the cycle position.

## Troubleshooting

Start with data, then connections, then presentation.

### READER IS EMPTY

Check the Node target and exposed side. Inspect cable family, occupied faces, blocked ports and loaded chunks. Confirm the correct reader type. Test a simple chest or known FE battery before a complex multiblock.

### DISPLAY IS EMPTY

Read the reader Data tab first. Check Reader name or use automatic selection. Confirm the compact pair or correctly sided visual route. In CUSTOM mode check the selected page and element bindings; an empty custom layout intentionally stays blank. In AUTO_LIST mode only the automatic table is shown. Large-screen adjacency does not supply data by itself.

### SCREEN FACES THE WRONG WAY

For flat panels change Front in Settings. For floor/ceiling holograms use View. Do not rotate the entire cable network to compensate for a viewing-side setting.

### SCREEN WILL NOT EXPAND

Use a Large Display on the side/rim of another Large Display without sneaking. Match owner, plane and front. Complete the rectangle; remove holes. Stay within 16x16. A protected or occupied destination is intentionally rejected.

### HAMMER DOES NOTHING

Check two-block headroom, a valid active forging recipe, room in the output slot and cooldown. Recipe overrides can change ingredients, counts and processing time.

### REPORTING A BUG

Record PL4 revision, Minecraft/NeoForge versions, relevant other-mod versions and exact machine/side. Include a screenshot of the wiring, reader Data/Settings and the relevant log exception.

### WRONG DISPLAY TYPE

Reader Data mode chooses which rows are sampled. Display element Type chooses the graphical renderer. Use + > Type > Pick data > Add element, not just a reader mode change. Block model requires a block item; Item needs an item picture; Fluid needs a fluid sample; Bar requires positive capacity. STORAGE is numeric and cannot become an inventory picture. An unavailable selection is not silently replaced with an inventory list.

### EDIT REJECTED

A different player, screen expansion or settings change may advance the layout revision while properties are open. Close/reopen properties to review the newer layout before retrying. Disabled editing can also mean ownership, protection, distance, an unloaded or replaced tile, or a busy edit limit. No source/network access is granted by entering an arbitrary reader name.

## KubeJS and datapacks

Data recipes are supported; custom PL4 events are not.

### SUPPORTED LAYER

Registered items, tags, crafting JSON and the foundations_pl4:forging_hammer recipe codec can be configured through datapacks. KubeJS ServerEvents.recipes with event.custom can submit that same recipe JSON.

### HAMMER FIELDS

Use type, ingredient, input_count, result, processing_ticks and cooldown_ticks. In 1.21.1 the result uses id and count. The included examples/kubejs/server_scripts/pl4_recipes.js.example shows a deliberate recipe replacement.

### OPT IN

The updater does not install or enable KubeJS scripts. Copy and rename the example only when deliberately changing that instance/server recipe. Reload and test using your installed KubeJS version.

### NOT A PL4 SCRIPTING API

There is no PL4Events event group, scripted display controller, custom energy-provider registration API or dedicated recipe-builder DSL. Do not treat generic custom-recipe support as those missing integrations.

## Server configuration

Bounded sampling and optional providers.

### NETWORK

updateTicks sets the sample/transfer interval; default 20 ticks. maximumHosts defaults to 4096 and stops an oversized network safely. maximumRows defaults to 128 synchronized reader rows. The automatic world display shows up to 24 rows when the physical panel height permits; inspect Data for the full received list.

### TRANSFERS

Default per-cycle limits are 64 items, 1000 millibuckets and 10000 FE. The enabled option can disable transfers. These are caps, not measured throughput guarantees.

### OPTIONAL READERS

energyReader.mekanismJoules and energyReader.gregtechEU enable optional native read-only providers. maximumContainersPerHandler bounds a handler traversal; excessive providers are rejected rather than partially counted.

### GUIDE CONTENT

Client resource packs may replace assets/foundations_pl4/guide/en_us.json. Content is bounded and validated when the guide opens. A malformed replacement displays a recovery page and logs the error instead of crashing the screen.

### DISPLAY BUDGETS

Typed layouts are limited to 32 elements, eight pages, eight explicit visible reader bindings, and 128 rendered item/fluid pictures per canvas. Preview metadata excludes nested inventories and uses a 4096-byte per-picture and 32768-byte component budget per sampled reader, plus small base-ID fallback records. The limits are safety caps, not performance benchmark results. Different energy units remain separate; Energy Readers do not convert units. Transfer Nodes can explicitly transfer or convert supported native units under server policy.

## Port status and credits

PL2-style display restoration, current limits and credits.

### ALPHA IMPLEMENTATION

Foundations PL4 is an in-development port for Minecraft 1.21.1 / NeoForge. It bundles its own required core functionality. A separate Sonar Core or MCMultiPart runtime is not required.

### CURRENT BOUNDARY

This is not a completed stable 1:1 release. The port supplies typed item/block/fluid/bar renderers, a bounded world-space selection/move/resize/properties editor and eight pages. The full original GSI actions, nested containers, extraction controls, links, arbitrary large-screen shapes and historical integrations remain unfinished. Block pictures use the default block state, not a live remote block-entity renderer. Custom mod renderers still require pack-level visual acceptance.

### VALIDATION BOUNDARY

R11 retains the earlier connections, hammer, energy telemetry, typed display editor, expansion, hologram and onboarding work. Source checks do not prove a Minecraft build or in-game rendering. Test a copied world before committing important display layouts.

### CREDITS

Original Practical Logistics and relevant original assets: SonarSonic / Ollie Lansdell. Foundations PL4 port changes and Field Guide presentation are identified in the included NOTICE. Original MIT license notices remain in the source and built mod.

### R11 LARGE CANVAS

Joined Large Displays now use the whole connected monitor rectangle as their logical workspace instead of stretching one fixed 248-by-120 canvas. Existing typed layouts migrate proportionally when the rectangle changes so relative position and size are preserved. The world editor anchors its toolbar inside the visible screen edge and uses the expanded coordinate space. Native graphical acceptance is still required.

## Layout library and starter boards

Share complete display layouts, keep local templates and preview imports before applying.

### OPEN THE LIBRARY

Open a display editor and press Layouts. Copy JSON exports all eight page slots and their text, styles, bounds and reader bindings to your system clipboard. Paste preview reads a schema-1 layout document; it does not immediately change the display. Preview page cycles through all eight pages and shows element positions and colors rather than live reader data.

### NAMED LOCAL TEMPLATES

Use a name containing 1-48 letters, numbers, hyphens or underscores. Save current stores the display layout. Load preview reads that named file. Browse names cycles through up to 128 local templates. Save preview stores the imported or starter layout. Saving replaces a file with the same name; Delete named removes only that local template. Files are UTF-8 JSON in config/foundations_pl4/display_templates. Templates remain on your client and are not sent as server filesystem paths.

### FIT AND READER BINDINGS

Fit On scales bounds to the target canvas and preserves minimum element sizes. Fit Off keeps original bounds and rejects layouts that exceed the target. Reader Keep preserves explicit reader IDs/names and refuses unavailable sources. Reader Auto clears those explicit bindings; data keys remain unchanged, so review source selection and keys after import. All imported element IDs are fresh; page slots and layer order are preserved.

### APPLY AND UNDO

Apply all pages replaces the entire custom layout. It requires edit permission and uses the server revision checks. If the screen changed since loading the preview, load it again before applying. Ctrl+Z in the editor restores the previous elements. Imported layouts switch the display to custom mode. The server still validates ownership, visible readers, layout counts and packet identity.

### STARTER BOARDS

The Starter button cycles through item inventory, fluid overview and energy overview boards. Each has a styled title and an appropriate typed component. They need a canvas of at least 64 x 48 pixels. Load the starter, select Reader Auto if needed, Apply, then configure the data source. The energy starter uses the FE storage key; change it for native EU/J or other telemetry.

### FORMAT LIMITS

Only foundations_pl4:layout schema 1 is accepted. Documents have explicit canvas dimensions, a maximum of 32 elements and eight page slots, and a bounded payload. Unsupported schemas, duplicate IDs, invalid bounds, oversized files and arbitrary filename paths are rejected. Layout library work is implemented; server-provided templates, Operator item layout copying and richer template browsing remain future work.

## Reader targets and providers

Pin a reader to a stable endpoint, then choose what to show.

### PIN A TARGET

Open a Reader, select Settings, then click Target to cycle connected block faces and entities on the current page. Previous and Next browse pages of 64. Enter Target search and click Search targets to filter by name, dimension, coordinates or endpoint ID. All targets clears the pin. The selected endpoint remains visible in the Target label even when a search or another page hides its entry. A pin survives save/reload and target-list reordering; disconnected or unloaded targets never redirect to a different endpoint.

### NAME AND DIAGNOSE

Select an endpoint, enter Channel name, then Apply fields. Names belong to this reader and are searchable; up to 64 names are saved, and a blank name removes the selected alias. Network Readers report available and unloaded or missing endpoints, plus block/entity counts. A loaded target can still lack the requested capability. Search and paging do not change which endpoint is sampled.

### TARGET AND DATA MODE

Target selection is independent of LIST, STACK, SLOT, POS and STORAGE. SLOT uses a zero-based slot or tank number; POS uses the rank in the sorted aggregated list. Old CHANNEL plus index settings still work until you choose a target or All targets. Info Readers show the first available target; pin one to make the choice explicit.

### FILTER CONTROLS

Inventory Readers and Transfer Nodes can copy the held item ID into the filter field or clear it, then Apply fields. Separate multiple IDs or #tags with commas. Allow filter includes matches; Exclude filter omits them. These filters affect item/fluid lists. STORAGE deliberately reports the full selected target capacity and contents.

### EXTENDING INFORMATION

Info Readers now use a provider registry. Add-on developers can register read-only block or entity telemetry through InfoProviders. Vanilla data keys stay unchanged; add-on keys are namespaced. Providers have row and text limits, invalid numbers are rejected, and a failing provider loses its partial sample without suppressing healthy providers. This API does not itself add support for every machine mod.

### AVOID DOUBLE COUNTS

Repeated links, shared item/fluid handler objects and vanilla chest, barrel and shulker inventories are deduplicated per sample. Both halves of a vanilla double chest count as one combined inventory. Separate modded sided wrappers may expose overlapping or independent storage; PL4 does not guess from equal contents. Pin a single endpoint when a mod exposes ambiguous overlapping storage.

## Opaque item-journal export on legacy targets

On Minecraft 1.12.2 and experimental 1.6.4, `/pl4legacy journal-export [page]` lets an operator inspect original opaque journal bytes from their current server dimension. Ordinary owners keep `/pl4legacy journal x y z [page]` for scoped records; ownership cannot authenticate an opaque journal containing unrelated or malformed records. Export requires an in-dimension player with command permission level 2. The 1.6.4 identity model remains normalized legacy player names.

Each response has three lines: a format/dimension/byte-count/SHA-256 manifest, one numbered hexadecimal page, and an explicit uncertainty notice. There are at most 128 pages of 128 bytes, with a 16,384-byte uncompressed snapshot cap. Oversized or unencodable journals refuse the whole response; preserve an offline save copy for inspection instead. The command reads the current dimension's saved journal without loading chunks or inventories, invoking providers, writing export files or settling operations.

Capture every three-line response as a JSON array of blocks, each block containing those three exact strings. Run `python tools/verify_legacy_journal_export.py captured-chat-blocks.json` against the copied transcript. The verifier reconstructs the byte sequence and rejects missing, duplicate, changed, mixed-dimension or checksum-mismatched pages. If a journal changes between requests, preserve the separate snapshots and collect a complete current one.

The `native-nbt-uncompressed-v1` hash identifies the exact exported native serialization, including native tag names and scalar widths. It is separate from offline collector `pl4-parsed-value-v2` hashes; neither cross-format nor cross-version digest equality is assumed. The export represents the opaque journal payload, not a whole-save archive or authenticated provider history. Preserve the full original save alongside it. Original target/phase and provider outcomes remain unknown; all fences and sealed receipts remain in place. There is no recovery, redemption, replay or mint action.
