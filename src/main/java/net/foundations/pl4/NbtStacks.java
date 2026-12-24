package net.foundations.pl4;

import net.minecraft.core.HolderGetter;
import net.minecraft.nbt.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/** Registry-aware codec persistence, preserving the existing escrow tag layout. */
public final class NbtStacks {
    public static Tag save(ItemStack stack,HolderGetter.Provider registry){return ItemStack.CODEC.encodeStart(registry.createSerializationContext(NbtOps.INSTANCE),stack).getOrThrow();}
    public static Tag save(FluidStack stack,HolderGetter.Provider registry){return FluidStack.CODEC.encodeStart(registry.createSerializationContext(NbtOps.INSTANCE),stack).getOrThrow();}
    public static ItemStack item(HolderGetter.Provider registry,CompoundTag tag){return ItemStack.CODEC.parse(registry.createSerializationContext(NbtOps.INSTANCE),tag).result().orElse(ItemStack.EMPTY);}
    public static FluidStack fluid(HolderGetter.Provider registry,CompoundTag tag){return FluidStack.CODEC.parse(registry.createSerializationContext(NbtOps.INSTANCE),currentFluid(tag)).result().orElse(FluidStack.EMPTY);}
    /** 26.4 merged the flowing fluid types into their sources; without this, older saved stacks would load as empty. */
    private static CompoundTag currentFluid(CompoundTag tag){
        String current=switch(tag.getString("id").orElse("")){case "minecraft:flowing_water"->"minecraft:water";case "minecraft:flowing_lava"->"minecraft:lava";default->null;};
        if(current==null)return tag;
        CompoundTag migrated=tag.copy();migrated.putString("id",current);return migrated;
    }
    private NbtStacks(){}
}
