package dev.sculk.analyzer;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

final class OrientedShapes {
    static Map<Direction,VoxelShape> fromNorth(double[]... boxes) {
        var result=new EnumMap<Direction,VoxelShape>(Direction.class);
        Direction[] directions={Direction.NORTH,Direction.EAST,Direction.SOUTH,Direction.WEST};
        for(int turn=0;turn<4;turn++){
            VoxelShape shape=Shapes.empty();
            for(double[] b:boxes){
                double x0=b[0],z0=b[2],x1=b[3],z1=b[5];
                for(int i=0;i<turn;i++){
                    double a=16-z1,c=16-z0;
                    z0=x0;z1=x1;x0=a;x1=c;
                }
                shape=Shapes.or(shape,Shapes.box(x0/16,b[1]/16,z0/16,x1/16,b[4]/16,z1/16));
            }
            result.put(directions[turn],shape);
        }
        return result;
    }
}
