package ru.ie.phase.foundation.shapes;

import org.joml.Vector3f;
import net.minecraft.core.Direction;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

public abstract class ShapeProvider {

    private List<Cube> base;

    private final Map<Direction, Map<NeighborType, List<Cube>>> shapesMap = new HashMap<>();

    void init(){
        initMap();
        base = getBase();
        createShapes();
    }

    List<Cube> base(){
        return base;
    }

    void forEachShapes(BiConsumer<Direction, Map<NeighborType, List<Cube>>> consumer){
        shapesMap.forEach(consumer);
    }

    protected abstract List<Cube> getBase();

    protected abstract void createShapes();

    protected final void appendConnectionConf(NeighborType type, List<Cube> shape)
    {

        for(Direction dir : Direction.values()) {
            List<Cube> currentShape = copyl(shape);
            currentShape.forEach(cube -> {
                rot(dir, cube.pos(),1);
                rot(dir, cube.size(),0);
                cube.fix();
            });
            shapesMap.get(dir).put(type, currentShape);
        }

    }

    private void initMap(){
        for(Direction dir : Direction.values())
            shapesMap.put(dir, new HashMap<>());
    }

    private List<Cube> copyl(List<Cube> list){
        List<Cube> newList = new ArrayList<>();
        list.forEach(cube -> newList.add(cube.copy()));
        return newList;
    }

    private void rot(Direction dir, Vector3f vec, float c)
    {
        switch(dir){
            case UP -> vec.set(vec.x(), c - vec.z(), vec.y());
            case DOWN -> vec.set(vec.x(), vec.z(), vec.y());
            case EAST -> vec.set(c - vec.z(), vec.y(), vec.x());
            case WEST -> vec.set(vec.z(), vec.y(), vec.x());
            case SOUTH -> vec.set(vec.x(), vec.y(), c - vec.z());
        }
    }

    public final static class Cube
    {
        private final String meta;

        private final Vector3f pos;
        private final Vector3f size;

        public Cube(Vector3f pos, Vector3f size, String meta){
            this.pos = pos;
            this.size = size;
            this.meta = meta;
        }

        public Vector3f pos(){
            return pos;
        }

        public Vector3f size(){
            return size;
        }

        public String meta(){
            return meta;
        }

        private void fix(){
            if(size.x < 0){
                pos.x += size.x;
                size.x = -size.x;
            }
            if(size.z < 0){
                pos.z += size.z;
                size.z = -size.z;
            }
            if(size.y < 0){
                pos.y += size.y;
                size.y = -size.y;
            }
        }

        private Cube copy(){
            return new Cube(new Vector3f(pos), new Vector3f(size), meta);
        }
    }

}
