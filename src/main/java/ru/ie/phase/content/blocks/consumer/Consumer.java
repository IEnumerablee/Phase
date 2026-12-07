package ru.ie.phase.content.blocks.consumer;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;
import ru.ie.phase.content.blocks.generic.NodeBlock;
import ru.ie.phase.declaration.BlockEntities;
import ru.ie.phase.foundation.net.electrical.NetConsumer;

public class Consumer extends NodeBlock implements EntityBlock {

    public Consumer(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return simpleCodec(Consumer::new);
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos blockPos, BlockState blockState) {
        return new ConsumerEntity(BlockEntities.CINSUMER_ENTITY.get(), blockPos, blockState);
    }

    @Override
    public InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        InteractionResult result = super.useWithoutItem(state, level, pos, player, hitResult);
        if(level.isClientSide) return result;

        if(!(level.getBlockEntity(pos) instanceof NetConsumer consumer)) return result;

        String id = consumer.getId().toString();
        float voltage = consumer.getVoltage();
        float amperage = consumer.getAmperage();

        player.sendSystemMessage(Component.nullToEmpty("CONSUMER - %s".formatted(id)));
        player.sendSystemMessage(Component.nullToEmpty("voltage: %s".formatted(voltage)));
        player.sendSystemMessage(Component.nullToEmpty("amperage: %s".formatted(amperage)));
        player.sendSystemMessage(Component.nullToEmpty("power: %s".formatted(voltage * amperage)));

        return result;
    }

}
