package net.modcrafters.minecraft.primalpottery.legacy.loading;

import net.minecraft.launchwrapper.IClassTransformer;
import java.util.*;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Forge 1.12 supplies only a constant output stack for a smelting recipe, including for hoppers.
 * Pass the input to the pottery recipe at the normal return sites of FurnaceRecipes#getSmeltingResult. */
public final class FurnaceResultTransformer implements IClassTransformer {
    private static final String STACK = "Lnet/minecraft/item/ItemStack;";
    private static final String HOOK = "net/modcrafters/minecraft/primalpottery/legacy/FirePotteryRecipe";
    /** Furnaces, and heaters for them, that only compare item types. They would merge different pots.
     * Ender IO's alloy smelter fires several inputs at once: its recipe must refuse different pots, and its slots must not take them together. */
    private static final Set<String> COMPARE_ITEMS = new HashSet<>(Arrays.asList(
            "blusunrize.immersiveengineering.api.tool.ExternalHeaterHandler$DefaultFurnaceAdapter",
            "com.blakebr0.mysticalagriculture.tileentity.furnace.TileEssenceFurnace",
            "com.progwml6.natura.nether.block.furnace.tile.TileEntityNetherrackFurnace",
            "crazypants.enderio.base.recipe.alloysmelter.VanillaSmeltingRecipe",
            "crazypants.enderio.machines.machine.alloy.TileAlloySmelter",
            "de.ellpeck.actuallyadditions.mod.tile.TileEntityFurnaceDouble",
            "nc.tile.processor.TileNuclearFurnace",
            "shetiphian.terraqueous.common.tileentity.TileEntityCrafting",
            "shetiphian.terraqueous.common.tileentity.TileEntitySFController",
            "techreborn.tiles.tier0.TileIronFurnace",
            "techreborn.tiles.tier1.TileElectricFurnace",
            "thebetweenlands.common.tile.TileEntityAbstractBLFurnace",
            "vazkii.botania.common.block.subtile.functional.SubTileExoflame",
            "WayofTime.bloodmagic.alchemyArray.AlchemyArrayEffectFurnaceFuel"));

    public byte[] transform(String name, String mappedName, byte[] bytes) {
        if ("net.minecraft.tileentity.TileEntityFurnace".equals(mappedName)) return checkOutput(bytes);
        if ("cofh.thermalexpansion.block.machine.TileFurnace".equals(mappedName)) return thermalFurnace(bytes);
        if (bytes != null && COMPARE_ITEMS.contains(mappedName)) return compareItems(bytes);
        if (bytes != null && "mrtjp.projectred.expansion.TileInductiveFurnace".equals(mappedName)) return inductiveFurnace(bytes);
        if (bytes != null && "mrtjp.projectred.expansion.InductiveFurnaceRecipeLib$".equals(mappedName)) return inductiveRecipes(bytes);
        if (bytes != null && "com.rwtema.extrautils2.recipes.SingleInputStackToStackRecipeCached".equals(mappedName)) return cachedResult(bytes);
        if (!"net.minecraft.item.crafting.FurnaceRecipes".equals(mappedName)) return bytes;
        ClassNode recipes = new ClassNode();
        new ClassReader(bytes).accept(recipes, 0);
        for (MethodNode method : recipes.methods) {
            if (!(method.name.equals("getSmeltingResult") || method.name.equals("func_151395_a"))
                    || !method.desc.equals("(" + STACK + ")" + STACK)) continue;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (instruction.getOpcode() != Opcodes.ARETURN) continue;
                InsnList passInput = new InsnList();
                passInput.add(new VarInsnNode(Opcodes.ALOAD, 1));
                passInput.add(preserveProfile());
                method.instructions.insertBefore(instruction, passInput);
            }
            method.maxStack++;
            return write(recipes);
        }
        throw new IllegalStateException("Missing Forge 1.12.2 furnace recipe lookup");
    }

    /** Thermal Expansion copies furnace recipes with a fixed output. Pass its input slot wherever the furnace reads that output.
     * Left alone if a version of it works differently, since the mod is optional. */
    private byte[] thermalFurnace(byte[] bytes) {
        ClassNode furnace = new ClassNode();
        new ClassReader(bytes).accept(furnace, 0);
        for (MethodNode method : furnace.methods) {
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (!(instruction instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) instruction;
                if (!call.owner.endsWith("FurnaceManager$FurnaceRecipe") || !call.name.equals("getOutput") || !call.desc.equals("()" + STACK)) continue;
                InsnList passInput = new InsnList();
                passInput.add(new VarInsnNode(Opcodes.ALOAD, 0));
                passInput.add(new FieldInsnNode(Opcodes.GETFIELD, furnace.name, "inventory", "[" + STACK));
                passInput.add(new InsnNode(Opcodes.ICONST_0));
                passInput.add(new InsnNode(Opcodes.AALOAD));
                passInput.add(preserveProfile());
                method.instructions.insert(call, passInput);
                method.maxStack += 2;
            }
        }
        return write(furnace);
    }

    private static boolean isItemEqual(AbstractInsnNode instruction) {
        if (!(instruction instanceof MethodInsnNode)) return false;
        MethodInsnNode call = (MethodInsnNode) instruction;
        return (call.name.equals("isItemEqual") || call.name.equals("func_77969_a")) && call.desc.equals("(" + STACK + ")Z");
    }

    private static MethodInsnNode canCombine() {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "canCombine", "(" + STACK + STACK + ")Z", false);
    }

    private static MethodInsnNode preserveProfile() {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "preserveProfile", "(" + STACK + STACK + ")" + STACK, false);
    }

    private static byte[] write(ClassNode node) {
        ClassWriter writer = new ClassWriter(0);
        node.accept(writer);
        return writer.toByteArray();
    }

    private static byte[] compareItems(byte[] bytes) {
        ClassNode furnace = new ClassNode();
        new ClassReader(bytes).accept(furnace, 0);
        for (MethodNode method : furnace.methods) {
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (isItemEqual(instruction)) method.instructions.set(instruction, canCombine());
            }
        }
        return write(furnace);
    }

    /** Project Red copies the furnace recipes with a fixed output. Its input is in local 1, which it uses up before it makes the output. */
    private static byte[] inductiveFurnace(byte[] bytes) {
        ClassNode furnace = new ClassNode();
        new ClassReader(bytes).accept(furnace, 0);
        for (MethodNode method : furnace.methods) {
            if (!method.name.equals("canStart") && !method.name.equals("produceResults")) continue;
            boolean copied = false;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (!(instruction instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) instruction;
                AbstractInsnNode next = call.getNext();
                if (call.name.equals("func_70301_a") && next instanceof VarInsnNode && next.getOpcode() == Opcodes.ASTORE && ((VarInsnNode) next).var == 1) {
                    method.instructions.insert(call, new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/item/ItemStack", "func_77946_l", "()" + STACK, false));
                    copied = true;
                } else if (copied && call.name.equals("createOutput") && call.desc.equals("()" + STACK)) {
                    InsnList passInput = new InsnList();
                    passInput.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    passInput.add(preserveProfile());
                    method.instructions.insert(call, passInput);
                    method.maxStack++;
                }
            }
        }
        return write(furnace);
    }

    /** Project Red only finds a recipe for exactly the same item, so a pot with a shape never matches. */
    private static byte[] inductiveRecipes(byte[] bytes) {
        ClassNode recipes = new ClassNode();
        new ClassReader(bytes).accept(recipes, 0);
        for (MethodNode method : recipes.methods) {
            if (!method.name.equals("getRecipeFor") || !method.desc.startsWith("(" + STACK + ")")) continue;
            InsnList ignoreShape = new InsnList();
            ignoreShape.add(new VarInsnNode(Opcodes.ALOAD, 1));
            ignoreShape.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "withoutProfile", "(" + STACK + ")" + STACK, false));
            ignoreShape.add(new VarInsnNode(Opcodes.ASTORE, 1));
            method.instructions.insert(ignoreShape);
        }
        return write(recipes);
    }

    /** Extra Utilities 2 remembers one result for each item, whatever the shape of the pot. */
    private static byte[] cachedResult(byte[] bytes) {
        ClassNode recipe = new ClassNode();
        new ClassReader(bytes).accept(recipe, 0);
        for (MethodNode method : recipe.methods) {
            if (!method.name.equals("getCachedResult") || !method.desc.equals("(" + STACK + ")" + STACK)) continue;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                // The other return is for no input, which may be null.
                if (instruction.getOpcode() != Opcodes.ARETURN || instruction.getPrevious().getOpcode() != Opcodes.CHECKCAST) continue;
                InsnList passInput = new InsnList();
                passInput.add(new VarInsnNode(Opcodes.ALOAD, 1));
                passInput.add(preserveProfile());
                method.instructions.insertBefore(instruction, passInput);
            }
            method.maxStack++;
        }
        return write(recipe);
    }

    private byte[] checkOutput(byte[] bytes) {
        ClassNode furnace = new ClassNode();
        new ClassReader(bytes).accept(furnace, 0);
        for (MethodNode method : furnace.methods) {
            if (!(method.name.equals("canSmelt") || method.name.equals("func_145948_k")) || !method.desc.equals("()Z")) continue;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (!isItemEqual(instruction)) continue;
                method.instructions.set(instruction, canCombine());
                return write(furnace);
            }
        }
        throw new IllegalStateException("Missing Forge 1.12.2 furnace output comparison");
    }
}
