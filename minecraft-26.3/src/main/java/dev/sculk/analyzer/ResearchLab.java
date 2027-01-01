package dev.sculk.analyzer;
import java.util.ArrayList;
import java.util.Random;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pools.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
/** Extends a newly generated Ancient City using an ordinary serializable template piece.
 * No tick scan or chunk loading. The existing city pieces are never replaced. */
public final class ResearchLab {
    static final int WIDTH=21, HEIGHT=9;
    static boolean selected(long seed,long chunk){long k=seed ^ Long.rotateLeft(chunk,23) ^ 0x4E43484F07A55L;
        k=(k^(k>>>30))*0xBF58476D1CE4E5B9L;
        k=(k^(k>>>27))*0x94D049BB133111EBL;
        return new Random(k^(k>>>31)).nextInt(100)<35;}
    public static StructureStart attach(StructureStart start,StructureTemplateManager templates,long seed) {
        if(!start.isValid())return start;
        var chunk=start.getChunkPos();
        if(!selected(seed,chunk.pack())||templates.get(Identifier.fromNamespaceAndPath("sculk_analyzer","echo_laboratory")).isEmpty())return start;
        var children=new ArrayList<StructurePiece>(start.getPieces());
        int cx=chunk.getMiddleBlockX(),cz=chunk.getMiddleBlockZ();
        // Stay within the structure reference radius of the actual start chunk.
        int y=children.get(0).getBoundingBox().minY()+1;
        BlockPos best=null;int score=Integer.MAX_VALUE;
        var random=new Random(seed ^ chunk.pack() ^ 0xE0700L);
        for(int dx=-96;dx<=96;dx+=4)for(int dz=-96;dz<=96;dz+=4){
            int x=cx+dx-10,z=cz+dz-10;
            var padded=new BoundingBox(x-1,y,z-1,x+WIDTH,y+HEIGHT-1,z+WIDTH);
            boolean collision=false;int nearest=Integer.MAX_VALUE;
            for(var p:children){
                var bounds=p.getBoundingBox();
                if(bounds.intersects(padded)){collision=true;break;}
                int gapX=Math.max(0,Math.max(bounds.minX()-(x+WIDTH-1),x-bounds.maxX()));
                int gapZ=Math.max(0,Math.max(bounds.minZ()-(z+WIDTH-1),z-bounds.maxZ()));
                nearest=Math.min(nearest,gapX+gapZ);
            }
            if(collision || nearest>12)continue;
            int value=nearest*100+random.nextInt(100);
            if(value<score){score=value;best=new BlockPos(x,y,z);}
        }
        if(best==null)return start;
        var element=StructurePoolElement.single("sculk_analyzer:echo_laboratory").apply(StructureTemplatePool.Projection.RIGID);
        var bounds=element.getBoundingBox(templates,best,Rotation.NONE);
        children.add(new PoolElementStructurePiece(templates,element,best,0,Rotation.NONE,bounds,LiquidSettings.IGNORE_WATERLOGGING));
        return new StructureStart(start.getStructure(),chunk,start.getReferences(),new PiecesContainer(children));
    }
    private ResearchLab(){}
}
