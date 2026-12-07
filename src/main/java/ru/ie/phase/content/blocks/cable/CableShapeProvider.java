package ru.ie.phase.content.blocks.cable;

import org.joml.Vector3f;
import ru.ie.phase.foundation.shapes.NeighborType;
import ru.ie.phase.foundation.shapes.ShapeProvider;

import java.util.ArrayList;
import java.util.List;

public class CableShapeProvider extends ShapeProvider {

    private final Cube CABLE = new Cube(new Vector3f(0.3f, 0.3f, 0), new Vector3f(0.4f, 0.4f, 0.5f), "cable");
    private final Cube BASE = new Cube(new Vector3f(0.3f, 0.3f, 0.3f), new Vector3f(0.4f, 0.4f, 0.4f), "base");
    private final Cube CONNECTOR = new Cube(new Vector3f(0.25f, 0.25f, 0), new Vector3f(0.5f, 0.5f, 0.35f), "connector");
    private final Cube CABLE_HIDER = new Cube(new Vector3f(0.295f, 0.295f, 0.295f), new Vector3f(0.41f, 0.41f, 0.4f), "hider");

    @Override
    protected List<Cube> getBase() {
        return List.of(BASE);
    }

    @Override
    protected void createShapes() {

        appendConnectionConf(NeighborType.CABLE, List.of(CABLE, CABLE_HIDER));
        appendConnectionConf(NeighborType.NODE, List.of(CABLE, CABLE_HIDER, CONNECTOR));
        appendConnectionConf(NeighborType.NONE, new ArrayList<>());

    }
}
