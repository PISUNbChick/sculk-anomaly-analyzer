package dev.sculk.analyzer;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

final class ChamberHandler extends AbstractContainerMenu {
    final boolean microscope;
    private final Container inventory;
    ChamberHandler(int sync,Inventory player){this(sync,player,new SimpleContainer(1));}
    ChamberHandler(int sync,Inventory player,Container inventory){
        this(sync,player,inventory,false,null);
    }
    ChamberHandler(int sync,Inventory player,Container inventory,boolean microscope,Player observer){
        super(microscope ? Microscope.SCREEN : ContainmentChamber.SCREEN,sync);
        this.microscope=microscope;
        checkContainerSize(inventory,1);this.inventory=inventory;
        addSlot(new Slot(inventory,0,22,44){
            @Override public boolean mayPlace(ItemStack stack){return ContainmentChamber.type(stack)>=0;}
            @Override public int getMaxStackSize(){return 1;}
            @Override public void setChanged(){
                super.setChanged();
                if (microscope && observer != null) Microscope.observe(observer, specimen());
            }
        });
        if (microscope && observer != null) Microscope.observe(observer, specimen());
        for(int row=0;row<3;row++)for(int col=0;col<9;col++)addSlot(new Slot(player,col+row*9+9,35+col*18,112+row*18));
        for(int col=0;col<9;col++)addSlot(new Slot(player,col,35+col*18,170));
    }
    ItemStack specimen(){return getSlot(0).getItem();}
    @Override public boolean stillValid(Player player){return inventory.stillValid(player);}
    @Override public ItemStack quickMoveStack(Player player,int index){
        if(index<0 || index>=slots.size())return ItemStack.EMPTY;
        Slot slot=slots.get(index);if(!slot.hasItem())return ItemStack.EMPTY;
        ItemStack moving=slot.getItem(),original=moving.copy();
        if(index==0){if(!moveItemStackTo(moving,1,37,true))return ItemStack.EMPTY;}
        else { if(getSlot(0).hasItem() || !getSlot(0).mayPlace(moving))return ItemStack.EMPTY; getSlot(0).setByPlayer(moving.split(1)); }
        if(moving.isEmpty())slot.setByPlayer(ItemStack.EMPTY);else slot.setChanged();
        slot.onTake(player,moving);
        return original;
    }
}
