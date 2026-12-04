package net.to0pa.npc_assembler.impl.item;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.ApiStatus;

//? if >=1.21 {
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
//?}

// Reads/writes an item stack's custom data: the custom_data component on 1.21.1, the stack tag on 1.20.1.
@ApiStatus.Internal
public final class ItemCustomData {
    private ItemCustomData() {}

    public static CompoundTag read(ItemStack stack) {
        //? if >=1.21 {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        //?} else {
        /*return stack.hasTag() ? stack.getTag().copy() : new CompoundTag();
         *///?}
    }

    public static void write(ItemStack stack, CompoundTag data) {
        //? if >=1.21 {
        if (data.isEmpty()) {
            stack.remove(DataComponents.CUSTOM_DATA);
        } else {
            stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        }
        //?} else {
        /*stack.setTag(data.isEmpty() ? null : data);
         *///?}
    }

    public static boolean has(ItemStack stack) {
        return !read(stack).isEmpty();
    }
}
