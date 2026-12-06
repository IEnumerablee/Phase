package ru.ie.phase.content.blocks.generic;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import ru.ie.phase.Phase;
import ru.ie.phase.foundation.net.NetElement;
import ru.ie.phase.foundation.net.electrical.NetGenerator;
import ru.ie.phase.foundation.net.electrical.VoltageLevel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@NetElement(netTypeId = "electrical")
public abstract class AbstractGenerator extends IndexedBlockEntity implements NetGenerator {

    protected float amperage;
    private float drop = 0;
    private VoltageLevel voltage;
    private float usedPower = 0;

    protected final Map<UUID, Float> consumerStatements = new HashMap<>();

    public AbstractGenerator(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected final void intStates(VoltageLevel voltage, float amperage){
        this.amperage = amperage;
        this.voltage = voltage;
    }

    @Override
    public void updatePowerStatement()
    {
        drop = 0;
        usedPower = 0;

        // D6: суммарная заявка не должна быть NaN/бесконечной.
        for(float p : consumerStatements.values()) {
            if(Float.isFinite(p) && p > 0f) usedPower += p;
        }
        if(!Float.isFinite(usedPower)) usedPower = 0f;

        float nominalVoltage = voltage != null ? voltage.getVoltage() : 0f;
        if(!Float.isFinite(nominalVoltage) || nominalVoltage < 0f) nominalVoltage = 0f;

        float capacity = nominalVoltage * amperage;

        // D6: при нулевом (или некорректном) токе падения не считаем,
        // иначе получаем Infinity/NaN.
        if(amperage > 0f && Float.isFinite(capacity) && usedPower > capacity) {
            drop = (usedPower - capacity) / amperage;
            if(!Float.isFinite(drop) || drop < 0f) drop = 0f;
            if(drop > nominalVoltage) drop = nominalVoltage;
        }

        if(level != null)
            consumerStatements.keySet().forEach(consumerId -> Phase.electrical(level).updateConsumerVoltage(consumerId));
    }

    @Override
    public void removeConsumer(UUID consumerId) {
        consumerStatements.remove(consumerId);
        updatePowerStatement();
    }

    @Override
    public void updateConsumer(UUID consumerId, float power) {
        consumerStatements.put(consumerId, power);
        updatePowerStatement();
    }

    @Override
    public void flushConsumers() {
        // D1: снимаем генератор. Сначала запоминаем потребителей, затем
        // очищаем заявки и пересчитываем собственное состояние. Только после
        // этого просим пространство пересчитать потребителей: они должны
        // найти оставшихся генераторов, а не этого.
        List<UUID> consumers = new ArrayList<>(consumerStatements.keySet());
        consumerStatements.clear();
        updatePowerStatement();

        if(level != null)
            consumers.forEach(consumerId -> Phase.electrical(level).updatePowerStatement(consumerId));
    }

    @Override
    public float getAmperage() {
        return amperage;
    }

    @Override
    public float getVoltage() {
        // P1-2: фактическое напряжение не уходит ниже нуля даже при
        // перегрузке, когда drop ограничен номиналом.
        float actual = getNominalVoltage() - drop;
        if(!Float.isFinite(actual) || actual < 0f) return 0f;
        return actual;
    }

    @Override
    public float getNominalVoltage() {
        return voltage.getVoltage();
    }

    protected final VoltageLevel voltage(){
        return voltage;
    }

    protected final float amperage(){
        return amperage;
    }

    protected final float drop(){
        return drop;
    }

    protected final float usedPower(){
        return usedPower;
    }

    // D7: drop/usedPower — вычисляемые значения. В NBT их не пишем,
    // после загрузки они восстанавливаются из сети.

    @Override
    protected void createId()
    {
        id = Phase.electrical(level).createNode(this);
    }

    @Override
    protected void registerId() {
        Phase.electrical(level).addNode(id, this);
    }
}
