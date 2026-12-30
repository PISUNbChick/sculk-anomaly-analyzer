package dev.sculk.analyzer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
final class ChamberRenderer implements BlockEntityRenderer<ContainmentChamber.Sample,ChamberRenderer.State> {
 static class State extends BlockEntityRenderState {
  final ItemStackRenderState item=new ItemStackRenderState();float angle;boolean tall,empty;
 }
 private final ItemModelResolver resolver;
 ChamberRenderer(BlockEntityRendererProvider.Context context){resolver=context.itemModelResolver();}
 public State createRenderState(){return new State();}
 public boolean shouldRenderOffScreen(){return true;}
 public void extractRenderState(ContainmentChamber.Sample sample,State state,float dt,Vec3 camera,ModelFeatureRenderer.CrumblingOverlay overlay){
  BlockEntityRenderer.super.extractRenderState(sample,state,dt,camera,overlay);
  state.empty=sample.specimen().isEmpty();state.tall=sample.getBlockState().getValue(ContainmentChamber.TALL);
  state.angle=180-sample.getBlockState().getValue(BlockStateProperties.HORIZONTAL_FACING).toYRot();
  resolver.updateForTopItem(state.item,sample.specimen(),ItemDisplayContext.NONE,sample.getLevel(),null,0);
 }
 public void submit(State s,PoseStack pose,SubmitNodeCollector out,CameraRenderState camera){
  if(s.empty)return;pose.pushPose();pose.translate(.5,s.tall?1.03:.53,.5);pose.mulPose(new org.joml.Matrix4f().rotation(Axis.YP.rotationDegrees(s.angle)));pose.translate(0,0,-.055);pose.scale(.34f,.34f,.34f);
  s.item.submit(pose,out,s.lightCoords,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,0);pose.popPose();
 }
}
