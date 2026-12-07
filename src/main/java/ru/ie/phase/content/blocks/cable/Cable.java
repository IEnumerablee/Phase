package ru.ie.phase.content.blocks.cable;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import ru.ie.phase.Phase;
import ru.ie.phase.content.blocks.generic.AbstractNetBlock;
import ru.ie.phase.foundation.net.*;
import ru.ie.phase.foundation.net.electrical.CableAgent;
import ru.ie.phase.foundation.shapes.NeighborType;
import ru.ie.phase.foundation.shapes.ShapeMapper;
import ru.ie.phase.foundation.shapes.ShapeProvidersRegistry;

import javax.annotation.Nonnull;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class Cable extends AbstractNetBlock implements EntityBlock {

    private final float loss;

    private ShapeMapper<VoxelShape> shapeMapper;

    public static final EnumProperty<NeighborType> NORTH = EnumProperty.create("north", NeighborType.class);
    public static final EnumProperty<NeighborType> SOUTH = EnumProperty.create("south", NeighborType.class);
    public static final EnumProperty<NeighborType> WEST = EnumProperty.create("west", NeighborType.class);
    public static final EnumProperty<NeighborType> EAST = EnumProperty.create("east", NeighborType.class);
    public static final EnumProperty<NeighborType> UP = EnumProperty.create("up", NeighborType.class);
    public static final EnumProperty<NeighborType> DOWN = EnumProperty.create("down", NeighborType.class);

    public Cable(Properties properties, float loss){
        super(properties);
        this.loss = loss;
        initMapper();
    }

    // 1.21.1 made codec() abstract on BlockBehaviour. The registered cable
    // instance carries loss, so the codec captures it from this instance.
    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(properties -> new Cable(properties, loss));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(@NotNull BlockPos pos, @NotNull BlockState state) {
        return CableEntity.create(pos, state, loss);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        InteractionResult result = super.useWithoutItem(state, level, pos, player, hitResult);
        if(level.isClientSide) return result;

        CableAgent cable = (CableAgent) level.getBlockEntity(pos);

        BlockState currentState = level.getBlockState(pos);

        String id = cable.getId().toString();

        player.sendSystemMessage(Component.nullToEmpty("CABLE - %s".formatted(id)));
        player.sendSystemMessage(Component.nullToEmpty("Links: %s".formatted(cable.links().size())));
        player.sendSystemMessage(Component.nullToEmpty("Nodes: %s".formatted(cable.nodes().size())));

        player.sendSystemMessage(Component.nullToEmpty("Lossmap:"));
        cable.lossmap().forEach((uuid, aFloat) ->
                player.sendSystemMessage(Component.nullToEmpty("    %s - %s".formatted(aFloat, uuid)))
        );

        player.sendSystemMessage(Component.nullToEmpty(currentState.toString()));

        return result;
    }

    @Nonnull
    @Override
    public VoxelShape getShape(@NotNull BlockState state, @NotNull BlockGetter p_60556_, @NotNull BlockPos p_60557_, @NotNull CollisionContext p_60558_) {
        return createShape(state);
    }

    @Nonnull
    @Override
    public BlockState updateShape(@NotNull BlockState state, @Nonnull Direction direction, @Nonnull BlockState neighbourState,
                                           @Nonnull LevelAccessor level, @Nonnull BlockPos current, @Nonnull BlockPos offset) {
        return createState(level, current, state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.@NotNull Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(NORTH, SOUTH, WEST, EAST, UP, DOWN);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        return createState(level, pos, defaultBlockState());
    }

    @Override
    protected void connect(Level level, NetPort neighbor, NetPort me, ConnectDirection dir) {
        if(neighbor instanceof CableAgent)
            Phase.electrical(level).connectAgent2Agent(me.getId(), neighbor.getId(), dir);
        else if(neighbor instanceof NetNode)
            Phase.electrical(level).connectAgent2Node(me.getId(), neighbor.getId(), dir);
    }

    @Override
    protected void remove(Level level, NetPort me) {
        Phase.electrical(level).removeAgent(me.getId());
    }

    private NeighborType getNeighborType(LevelAccessor level, BlockPos thisPos, Direction dir) {
        BlockPos neighborPos = thisPos.relative(dir);
        BlockState state = level.getBlockState(neighborPos);
        Block block = state.getBlock();
        return getNeighborType(block, level.getBlockEntity(neighborPos));
    }

    private NeighborType getNeighborType(Block block, BlockEntity blockEntity){
        return NeighborType.getType(block, blockEntity);
    }

    private BlockState createState(LevelAccessor level, BlockPos pos, BlockState state) {
        NeighborType north = getNeighborType(level, pos, Direction.NORTH);
        NeighborType south = getNeighborType(level, pos, Direction.SOUTH);
        NeighborType west = getNeighborType(level, pos, Direction.WEST);
        NeighborType east = getNeighborType(level, pos, Direction.EAST);
        NeighborType up = getNeighborType(level, pos, Direction.UP);
        NeighborType down = getNeighborType(level, pos, Direction.DOWN);

        return state
                .setValue(NORTH, north)
                .setValue(SOUTH, south)
                .setValue(WEST, west)
                .setValue(EAST, east)
                .setValue(UP, up)
                .setValue(DOWN, down);
    }

    private VoxelShape combine(List<VoxelShape> shapes){
        VoxelShape mainShape = null;

        for(VoxelShape shape : shapes){
            if(mainShape == null){
                mainShape = shape;
                continue;
            }

            mainShape = Shapes.join(mainShape, shape, BooleanOp.OR);
        }

        return mainShape;
    }

    private VoxelShape createShape(BlockState state){
        Map<Direction, NeighborType> sidesMap = new HashMap<>();

        sidesMap.put(Direction.NORTH, state.getValue(Cable.NORTH));
        sidesMap.put(Direction.SOUTH, state.getValue(Cable.SOUTH));
        sidesMap.put(Direction.WEST, state.getValue(Cable.WEST));
        sidesMap.put(Direction.EAST, state.getValue(Cable.EAST));
        sidesMap.put(Direction.UP, state.getValue(Cable.UP));
        sidesMap.put(Direction.DOWN, state.getValue(Cable.DOWN));

        List<VoxelShape> shapes = new ArrayList<>(shapeMapper.get(sidesMap));
        return combine(shapes);
    }

    private void initMapper(){
        // ShapeProvider (M3) returns JOML vectors in 1.21.1. Keep the local
        // types inferred so this file does not hard-code the vector class.
        shapeMapper = new ShapeMapper<>(ShapeProvidersRegistry.get("cable"), (cube, context) ->{
                var pos = cube.pos();
                var size = cube.size();
                return Shapes.box(pos.x(), pos.y(), pos.z(), pos.x() + size.x(), pos.y() + size.y(), pos.z() + size.z());
        });
    }
}
