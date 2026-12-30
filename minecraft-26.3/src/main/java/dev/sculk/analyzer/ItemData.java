package dev.sculk.analyzer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
final class ItemData {
 static CompoundTag get(ItemStack stack){return stack.getOrDefault(DataComponents.CUSTOM_DATA,CustomData.EMPTY).copyTag();}
 static void update(ItemStack stack,java.util.function.Consumer<CompoundTag> c){CustomData.update(DataComponents.CUSTOM_DATA,stack,c);}
}
