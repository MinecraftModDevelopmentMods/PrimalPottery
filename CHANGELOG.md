# Changelog

Each pull request adds its own bullets at the top of **Unreleased**, written for players. When a merge lands, the Discord message shows only the bullets that pull request added.

Push a version tag to publish. Alpha and beta releases use only **Unreleased**. Stable releases include those new notes under the tagged version, followed by every alpha/beta section since the previous stable release, newest first. The first stable release includes all earlier alpha/beta sections. The same notes go to CurseForge, Modrinth, and GitHub.

After publishing, the action commits the next development version and changelog update directly to **main**. It renames **Unreleased** to the tagged version and starts a new empty **Unreleased** above it; earlier sections stay in place without duplication. If the unpublished notes on main changed during the release, they are left untouched for manual reconciliation. A stable release with no new changes can publish the accumulated alpha/beta notes; its empty version heading still marks the cutoff for the next stable release. Concurrent pushes are never overwritten; rerun a rejected update after main advances. The action needs permission to push to main.

## Unreleased

## 0.0.4

- Servers with Mekanism on Minecraft 1.21.1, such as All the Mods 10, no longer crash on start.
- Raw pottery keeps its shape and dye when you fire it in Iron Furnaces, Mekanism's energized smelter and smelting factories, Thermal Expansion's redstone furnace, or a Create fan blowing through lava. This covers the versions of those mods for Minecraft 1.12.2, 1.20.1 and 1.21.1.
- The same goes for the furnaces of many other mods. On 1.21.1: Actually Additions, Ender IO, Extended Industrialization, Modern Industrialization, Nature's Aura, Neo Vitae, Oritech, PneumaticCraft, Railcraft and Steve's Carts. On 1.20.1: Blue Skies, Ender IO, GregTech, Jumbo Furnace, Nature's Aura, PneumaticCraft, Railcraft, Sophisticated Backpacks and Storage, and UtilitiX. On 1.12.2: Extra Utilities 2 and Project Red.
- Furnaces from other mods on 1.12.2 no longer merge a fired pot into a stack of a different pot. This covers Actually Additions, Betweenlands, Blood Magic, Botania, Ender IO, Immersive Engineering, Mystical Agriculture, Natura, NuclearCraft, Tech Reborn and Terraqueous.

## 0.0.3

- Primal Pottery now runs on Forge for Minecraft 1.12.2 and 1.20.1. Shape and fire pottery, paint it, fit lids, grow miniature trees, and serve meals on plates and platters.

- Craft a cutlery set with three iron nuggets above three sticks. Hold use to cut a serving into four bites, or set the utensils beside a small plate and eat with both hands empty. Right-click the utensils to take them back.

- Picking up a clay block or a clay ball unlocks the pottery wheel and both blank template recipes. A stamped template unlocks the recipe to turn it back into a blank of the same size.
- Hold fired pottery in your main hand and a flat item in your offhand to stamp its icon at the painting table. Each changed colored square uses 1 mL of matching dye. The table lists every missing color before spending paint.
- Older flower-painted pots now store their design as individual paint squares that you can edit at the painting table.
- Serve carrots, potatoes, and other edible crops on plates. A wide, shallow shape on the large template makes a serving platter with six wedges. Aim at a wedge to set down, eat, or take one portion. Crumbs rise from that serving while you eat.
- Shift-right-click an empty plate with an empty hand to pick it up. If the plate holds an item, the first click takes the item. Release and click again to take the plate.
- Hold right-click with an empty hand to eat from a plate. The food stays on the plate until you finish, and releasing early leaves it there. If you can’t eat the food, right-click picks it up. Shift-right-click takes any displayed item and leaves the plate in place, even when your hands are full. Plates need at least 80% of the small template’s radius and have no liquid capacity or lid.
- Large displays of matching pottery render faster. Filled pots reuse their liquid surface until the level changes, and wheels reuse their wooden guides until you change the blueprint.
- Use the new painting table while holding fired pottery. Paint one face and the pattern repeats around the vessel. Each square costs 1 mL of paint, and one matching dye refills 100 mL. You can erase squares or undo your last stroke.
- Shape a shallow, wide piece on a small template to make a plate. Paint from its center to its rim and place up to four plates along the edges of a block. Right-click a plate with a non-block item to display one. An empty hand picks up displayed non-food items.
- Shape and hollow clay directly on the template. Hover to see the ring you’re editing, adjust the height with − and +, and undo strokes before stamping the blueprint. The editor keeps clay around the hollow at narrow shoulders and shows how many mL it will hold. Drag the preview to see how four small pots or one large pot will sit on a block.
- A small template gives you 16 × 16 × 16 units of clay. Use a clay ball on the wheel to throw a vessel that holds up to 1,000 mL. Craft a clay block with a stick for a 32 × 32 × 32 large template. A large vessel takes a clay block, holds up to 4,000 mL, and has a lid fitted to its outer rim.
- New templates start as open-mouthed jugs. Thrown and placed pots have smoother curves, and capacity follows the hollow from floor to lip, even near the template’s size limit. Fired pots and lids have the reddish grain of a flower pot, with smoother lighting around the belly and shoulders. Dyed pottery keeps the grain in its chosen color.
- The pottery wheel has a pegged wooden frame and stone wheels. Its wooden guides follow the blueprint’s curve and stay still as the clay spins and throws off flecks.
- Fill an open, empty pot with dirt, a grass block, or sand. Small pots need at least 250 mL of capacity and large pots need 1,000 mL. Both sizes take short grass and vanilla flower-pot plants. A message explains when a pot can’t take soil. An empty hand removes the plant first, then the soil.
- Large planters also take tall flowers and grow miniature trees with their original bark and leaf textures. Each tree block is two texture pixels wide. Use the same sapling to reroll the tree for free. Its shape is saved between visits.
- Matching raw pieces and matching empty fired pieces stack to 16 small or 4 large. Filling a vessel or changing its lid affects one piece. Inventory icons show a fill gauge even with the lid on, and open pots show the liquid surface. When you inspect a pot, you can see the lid on the rim or beside it.
- Aim through an empty slot to fill or break the pot behind it, or aim at the slot floor to place another piece. In Creative, middle-click copies the targeted piece with its shape, dye, lid, and contents.

## 0.0.2

- The pottery wheel fills the block it stands on and the lower half of the block above. The outline is that whole shape, so nothing else can be placed there. Breaking either part drops one wheel, and a wheel from an older world grows the upper half when the space above it is empty.
- Right-click the table with a blueprint to set it on the wheel. That uses one blueprint, even in Creative. Right-click the table with an empty hand to take it back. Setting another blueprint returns the one that was there. Breaking the wheel in Survival drops the blueprint along with any clay still on it.
- The blueprint's shape stands on all four edges of the table.
- Editing a stack of raw templates saves the shape onto one blueprint and leaves the rest of the stack raw.
- The template editor says left-click shapes the outside and right-click creates the inside.
- Pottery on a shelf sits on the plank, a little larger than before, and shows the liquid inside.
- Placed pottery keeps an even shade from one layer of the shape to the next.
- A wide mouth is a Bowl, a narrow mouth is a Jug, and any other shape is Pottery. A raw piece is named Raw Bowl, Raw Jug, or Raw Pottery.
- The creative tab contains the pottery wheel and the raw pottery template.
- On NeoForge 1.20.6, pottery items render in the inventory.
- A raw or fired piece in your hand or inventory has the shape that was thrown. Raw clay looks like clay, painted clay and fired pottery use a bright dye, and a closed pot keeps its lid.
- Raw pottery's tooltip says it needs firing. Undyed clay also says it can be dyed, and a vessel says how many millilitres it will hold once it is fired.
- A clay ball on the wheel is used up. The wheel stops when the shape is finished. Take the piece off then and you get raw pottery of that shape. Take it off earlier and you get the shape it had reached.
- Undyed raw pottery can go back on the wheel and be reshaped toward another blueprint.
- Craft raw pottery with a dye to paint it. Smelt raw pottery, painted or plain, and it fires into a usable vessel with the same shape and colour.

## 0.0.1

- Picking up clay unlocks recipes for the pottery wheel and raw template. Mining either half of the wheel returns the wheel in Survival.
- Nearby players see the wheel spin together, and a wheel keeps its shaping progress when its chunk unloads.
- The liquid surface in a placed vessel rises as you pour. Placed lids can be changed only within reach.
- A jug, jar, or pot holds liquid, and you can see the liquid when you look inside. Use it on water or lava, flowing or still, or on another fluid, and it fills without using up the source. A waterlogged block or a bubble column does not fill it.
- The tooltip shows how many millilitres it holds, and the liquid and how full it is when there is some. Water's name is blue.
- Use a vessel in the air, or right-click a placed one with an empty hand, to look inside and put a lid on or take it off. The lid sits just above the rim, a little wider than the mouth, with a small handle.
- Shift-right-click a placed piece with an empty hand to pick that piece up. Breaking the block breaks only the piece you are looking at.
- Pour from one filled vessel into a placed vessel. A bucket does not pour or scoop. With the lid on, you cannot fill the vessel or pour.
- A placed vessel with the lid off lights the block when its liquid's source block does. Lava does. The lid puts the light out.
- NeoForge runs on Minecraft 1.20.6, 1.21.1, and 26.3. Fabric runs on 26.3.
- A pottery wheel spins when you use it with an empty hand. Use a clay ball on it and the clay forms toward the blueprint installed on the wheel. Take the piece off when you want it. The clay ball stays in your hand.
- Edit a raw pottery template. The left mouse button sets the outer radius and the right sets the inner. Saving turns it into a pottery blueprint. A blueprint can be edited again, set on the wheel, or crafted by itself back into a blank raw template.
- A sealed shape is a pot, a jar, or a jug from how wide the mouth is next to the widest point. Wider than nine tenths is a pot, under half is a jug, and between those is a jar. A blueprint's tooltip names the type and how many millilitres it holds. A shape that is not a vessel says Lump.
- Finished pottery can sit in four places in one block. Pick a piece back up.
