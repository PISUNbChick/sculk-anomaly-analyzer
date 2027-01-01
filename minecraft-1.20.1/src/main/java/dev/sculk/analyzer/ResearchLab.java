package dev.sculk.analyzer;
import java.util.ArrayList;
import java.util.Random;
import net.minecraft.structure.*;
import net.minecraft.structure.pool.*;
import net.minecraft.util.BlockRotation;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.*;
import net.minecraft.world.gen.structure.Structure;
/** Extends a newly generated Ancient City using an ordinary serializable template piece.
 * No tick scan or chunk loading. The existing city pieces are never replaced. */
public final class ResearchLab {
    static final int WIDTH=21, HEIGHT=9;
    static boolean selected(long seed,long chunk){long k=seed ^ Long.rotateLeft(chunk,23) ^ 0x4E43484F07A55L;
        k=(k^(k>>>30))*0xBF58476D1CE4E5B9L;
        k=(k^(k>>>27))*0x94D049BB133111EBL;
        return new Random(k^(k>>>31)).nextInt(100)<35;}
    public static StructureStart attach(StructureStart start,StructureTemplateManager templates,long seed) {
        if(!start.hasChildren())return start;
        var chunk=start.getPos();
        if(!selected(seed,chunk.toLong())||templates.getTemplate(new Identifier("sculk_analyzer","echo_laboratory")).isEmpty())return start;
        var children=new ArrayList<StructurePiece>(start.getChildren());
        int cx=chunk.getCenterX(),cz=chunk.getCenterZ();
        // Stay within the structure reference radius of the actual start chunk.
        int y=children.get(0).getBoundingBox().getMinY()+1;
        BlockPos best=null;int score=Integer.MAX_VALUE;
        var random=new Random(seed ^ chunk.toLong() ^ 0xE0700L);
        for(int dx=-96;dx<=96;dx+=4)for(int dz=-96;dz<=96;dz+=4){
            int x=cx+dx-10,z=cz+dz-10;
            var padded=new BlockBox(x-1,y,z-1,x+WIDTH,y+HEIGHT-1,z+WIDTH);
            boolean collision=false;int nearest=Integer.MAX_VALUE;
            for(var p:children){
                var bounds=p.getBoundingBox();
                if(bounds.intersects(padded)){collision=true;break;}
                int gapX=Math.max(0,Math.max(bounds.getMinX()-(x+WIDTH-1),x-bounds.getMaxX()));
                int gapZ=Math.max(0,Math.max(bounds.getMinZ()-(z+WIDTH-1),z-bounds.getMaxZ()));
                nearest=Math.min(nearest,gapX+gapZ);
            }
            if(collision || nearest>12)continue;
            int value=nearest*100+random.nextInt(100);
            if(value<score){score=value;best=new BlockPos(x,y,z);}
        }
        if(best==null)return start;
        var element=StructurePoolElement.ofSingle("sculk_analyzer:echo_laboratory").apply(StructurePool.Projection.RIGID);
        var bounds=element.getBoundingBox(templates,best,BlockRotation.NONE);
        children.add(new PoolStructurePiece(templates,element,best,0,BlockRotation.NONE,bounds));
        return new StructureStart(start.getStructure(),chunk,start.getReferences(),new StructurePiecesList(children));
    }
    private ResearchLab(){}
}
