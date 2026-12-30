package dev.sculk.analyzer;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.block.entity.*;
import net.minecraft.client.render.model.json.ModelTransformationMode;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.RotationAxis;

final class ChamberRenderer implements BlockEntityRenderer<ContainmentChamber.Sample> {
    ChamberRenderer(BlockEntityRendererFactory.Context context){}
    @Override public boolean rendersOutsideBoundingBox(ContainmentChamber.Sample sample){return sample.getCachedState().get(ContainmentChamber.TALL);}
    @Override public void render(ContainmentChamber.Sample sample,float tickDelta,MatrixStack matrices,VertexConsumerProvider vertices,int light,int overlay){
        if(sample.specimen().isEmpty())return;
        matrices.push();
        matrices.translate(.5,sample.getCachedState().get(ContainmentChamber.TALL)?1.03:.53,.5);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180-sample.getCachedState().get(Properties.HORIZONTAL_FACING).asRotation()));
        matrices.translate(0,0,-.055);
        matrices.scale(.34f,.34f,.34f);
        MinecraftClient.getInstance().getItemRenderer().renderItem(sample.specimen(),ModelTransformationMode.NONE,light,overlay,matrices,vertices,sample.getWorld(),0);
        matrices.pop();
    }
}
