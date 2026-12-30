package dev.sculk.analyzer;

import net.minecraft.entity.player.*;
import net.minecraft.inventory.*;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;

final class ChamberHandler extends ScreenHandler {
    final boolean microscope;
    private final Inventory inventory;
    ChamberHandler(int sync,PlayerInventory player){this(sync,player,new SimpleInventory(1));}
    ChamberHandler(int sync,PlayerInventory player,Inventory inventory){
        this(sync,player,inventory,false,null);
    }
    ChamberHandler(int sync,PlayerInventory player,Inventory inventory,boolean microscope,PlayerEntity observer){
        super(microscope ? Microscope.SCREEN : ContainmentChamber.SCREEN,sync);
        this.microscope=microscope;
        checkSize(inventory,1);this.inventory=inventory;
        addSlot(new Slot(inventory,0,22,44){
            @Override public boolean canInsert(ItemStack stack){return ContainmentChamber.type(stack)>=0;}
            @Override public int getMaxItemCount(){return 1;}
            @Override public void markDirty(){
                super.markDirty();
                if (microscope && observer != null) Microscope.observe(observer, specimen());
            }
        });
        if (microscope && observer != null) Microscope.observe(observer, specimen());
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(player,col+row*9+9,35+col*18,112+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(player,col,35+col*18,170));
    }
    ItemStack specimen(){return getSlot(0).getStack();}
    @Override public boolean canUse(PlayerEntity player){return inventory.canPlayerUse(player);}
    @Override public ItemStack quickMove(PlayerEntity player,int index){
        if(index<0 || index>=slots.size())return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.hasStack())return ItemStack.EMPTY;
        ItemStack moving=slot.getStack(),original=moving.copy();
        if(index==0){if(!insertItem(moving,1,37,true))return ItemStack.EMPTY;}
        else { if(getSlot(0).hasStack() || !getSlot(0).canInsert(moving))return ItemStack.EMPTY; getSlot(0).setStack(moving.split(1)); }
        if(moving.isEmpty())slot.setStack(ItemStack.EMPTY);else slot.markDirty();
        slot.onTakeItem(player,moving);
        return original;
    }
}
