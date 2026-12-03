package net.modcrafters.minecraft.primalpottery.legacy.loading;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Forge 1.12 supplies only a constant output stack for a smelting recipe, including for hoppers.
 * Pass the input to the pottery recipe at the normal return sites of FurnaceRecipes#getSmeltingResult. */
public final class FurnaceResultTransformer implements IClassTransformer {
    private static final String STACK = "Lnet/minecraft/item/ItemStack;";
    private static final String HOOK = "net/modcrafters/minecraft/primalpottery/legacy/FirePotteryRecipe";

    public byte[] transform(String name, String mappedName, byte[] bytes) {
        if ("net.minecraft.tileentity.TileEntityFurnace".equals(mappedName)) return checkOutput(bytes);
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
                passInput.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "preserveProfile",
                        "(" + STACK + STACK + ")" + STACK, false));
                method.instructions.insertBefore(instruction, passInput);
            }
            method.maxStack++;
            ClassWriter writer = new ClassWriter(0);
            recipes.accept(writer);
            return writer.toByteArray();
        }
        throw new IllegalStateException("Missing Forge 1.12.2 furnace recipe lookup");
    }

    private byte[] checkOutput(byte[] bytes) {
        ClassNode furnace = new ClassNode();
        new ClassReader(bytes).accept(furnace, 0);
        for (MethodNode method : furnace.methods) {
            if (!(method.name.equals("canSmelt") || method.name.equals("func_145948_k")) || !method.desc.equals("()Z")) continue;
            for (AbstractInsnNode instruction : method.instructions.toArray()) {
                if (!(instruction instanceof MethodInsnNode)) continue;
                MethodInsnNode call = (MethodInsnNode) instruction;
                if ((call.name.equals("isItemEqual") || call.name.equals("func_77969_a")) && call.desc.equals("(" + STACK + ")Z")) {
                    method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "canCombine", "(" + STACK + STACK + ")Z", false));
                    ClassWriter writer = new ClassWriter(0);
                    furnace.accept(writer);
                    return writer.toByteArray();
                }
            }
        }
        throw new IllegalStateException("Missing Forge 1.12.2 furnace output comparison");
    }
}
