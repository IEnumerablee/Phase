package ru.ie.phase.foundation.net.electrical;

import ru.ie.phase.foundation.net.AbstractNetSpace;
import ru.ie.phase.foundation.net.ConnectDirection;
import ru.ie.phase.foundation.net.LinkType;
import ru.ie.phase.foundation.net.NetNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

public class ElectricalNetSpace extends AbstractNetSpace<CableAgent> {

    private static final System.Logger LOGGER = System.getLogger(ElectricalNetSpace.class.getName());

    @Override
    public void connectAgent2Agent(UUID a1, UUID a2, ConnectDirection dir)
    {
        CableAgent cable1 = agents.get(a1);
        CableAgent cable2 = agents.get(a2);

        if(cable1 == null || cable2 == null) return;

        cable1.createLink(a2, dir, LinkType.AGENT);
        cable2.createLink(a1, dir.invert(), LinkType.AGENT);

        for(UUID generatorId : new ArrayList<>(cable1.lossmap().keySet())){
            if(cable2.lossmap().containsKey(generatorId))
                partialRemapLosses(generatorId, a1, a2);
            else
                partialRemapLosses(generatorId, a1);
        }

        for(UUID generatorId : new ArrayList<>(cable2.lossmap().keySet())){
            if(cable1.lossmap().containsKey(generatorId)) continue;
            partialRemapLosses(generatorId, a2);
        }

        LOGGER.log(System.Logger.Level.DEBUG, "c2c %s - %s".formatted(a1, a2));
    }

    @Override
    public void connectAgent2Node(UUID agentId, UUID nodeId, ConnectDirection dir)
    {
        UUID existingAgentId = nodeJoints.get(nodeId);

        if(existingAgentId != null) {
            // D4: модель однопортовая. Другой кабель к тому же узлу
            // игнорируется с записью в лог; решение — мультипорт (T-004).
            if(!existingAgentId.equals(agentId)) {
                LOGGER.log(System.Logger.Level.DEBUG,
                        "node %s already jointed to %s; ignoring agent %s (single-port model)"
                                .formatted(nodeId, existingAgentId, agentId));
                return;
            }

            // D9: joint уже создан этим же кабелем, но при обратном
            // порядке onLoad узел мог быть ещё не зарегистрирован.
            // Его собственный onLoad приходит позже и должен довести
            // расчёт. Повторный вызов после этого идемпотентен.
            NetNode node = nodes.get(nodeId);
            if(node == null) return;

            CableAgent jointedCable = agents.get(agentId);
            if(jointedCable == null) return;

            if(node instanceof NetGenerator) {
                if(!jointedCable.lossmap().containsKey(nodeId))
                    remapLosses(nodeId, agentId);
            } else if(node instanceof NetConsumer) {
                updatePowerStatement(nodeId);
            }

            return;
        }

        CableAgent cable = agents.get(agentId);
        if(cable == null) return;

        cable.createLink(nodeId, dir, LinkType.NODE);
        nodeJoints.put(nodeId, agentId);

        if(nodes.get(nodeId) instanceof NetGenerator)
            remapLosses(nodeId, agentId);
        else
            updatePowerStatement(nodeId);

        LOGGER.log(System.Logger.Level.DEBUG, "c2n %s - %s".formatted(agentId, nodeId));
    }

    @Override
    public void removeAgent(UUID id)
    {
        CableAgent cable = agents.get(id);
        if(cable == null) return;

        // Отключаем узлы, пока связи и joints ещё доступны.
        for(UUID nodeId : new ArrayList<>(cable.nodes()))
            disconnect(nodeId);

        for(UUID nodeId : new ArrayList<>(cable.nodes()))
            nodeJoints.remove(nodeId);

        Set<UUID> generators = new HashSet<>(cable.lossmap().keySet());

        // Удаляем записи генераторов из оставшейся сети.
        for(UUID generatorId : generators){
            if(nodeJoints.containsKey(generatorId))
                clearGeneratorLosses(generatorId);
        }

        for(UUID linkId : new ArrayList<>(cable.links())){
            CableAgent linked = agents.get(linkId);
            if(linked != null) linked.removeLink(id);
        }

        // Пересчитываем оставшуюся сеть от каждого генератора.
        for(UUID generatorId : generators){
            if(nodeJoints.containsKey(generatorId))
                remapLosses(generatorId);
        }

        // D1: генераторы остаются в сети, поэтому их заявки надо
        // согласовать с новой топологией. flushConsumers очищает старые
        // заявки и просит всех бывших потребителей пересчитаться; кто
        // больше не достижим, заявку не восстановит.
        for(UUID generatorId : generators){
            if(nodes.get(generatorId) instanceof NetGenerator generator)
                generator.flushConsumers();
        }

        agents.remove(id);

        LOGGER.log(System.Logger.Level.DEBUG, "removed c %s".formatted(id));
    }

    @Override
    public void removeNode(UUID id)
    {
        UUID agentId = nodeJoints.get(id);

        if(agentId != null){
            CableAgent cable = agents.get(agentId);
            if(cable != null) cable.removeLink(id);
            disconnect(id);
            nodeJoints.remove(id);
        }

        nodes.remove(id);

        LOGGER.log(System.Logger.Level.DEBUG, "removed n %s".formatted(id));
    }

    public void updatePowerStatement(UUID consumerId)
    {
        if(!(nodes.get(consumerId) instanceof NetConsumer consumer)) return;

        UUID cableId = nodeJoints.get(consumerId);
        if(cableId == null) return;

        CableAgent cable = agents.get(cableId);
        if(cable == null) return;

        Map<UUID, Float> powerMap;
        float requestAmperage = consumer.getAmperage();

        // P1-1: нулевая, отрицательная или NaN нагрузка не создаёт заявок.
        if(!Float.isFinite(requestAmperage) || requestAmperage <= 0f) {
            powerMap = new HashMap<>();
        } else {
            Map<UUID, Float> voltageMap = applyVoltage(cable.lossmap(), true);
            float voltage = calculateVoltage(voltageMap);
            float request = requestAmperage * voltage;

            powerMap = (Float.isFinite(request) && request > 0f)
                    ? getBalancedPowerMap(cable, request)
                    : new HashMap<>();
        }

        // Копия ключей: обход не должен зависеть от изменений состояния
        // генераторов во время remove/update.
        for(UUID generatorId : new ArrayList<>(cable.lossmap().keySet())){
            if(!(nodes.get(generatorId) instanceof NetGenerator generator)) continue;

            Float power = powerMap.get(generatorId);
            if(power != null && Float.isFinite(power) && power >= 0f)
                generator.updateConsumer(consumerId, power);
            else
                generator.removeConsumer(consumerId);
        }
    }

    public void updateConsumerVoltage(UUID consumerId)
    {
        if(!(nodes.get(consumerId) instanceof NetConsumer consumer)) return;

        UUID cableId = nodeJoints.get(consumerId);
        if(cableId == null) return;

        CableAgent cable = agents.get(cableId);
        if(cable != null)
            updateConsumerVoltage(consumer, cable);
    }

    public void updateConsumerVoltage(NetConsumer consumer, CableAgent cable)
    {
        if(consumer == null || cable == null) return;

        consumer.updateVoltage(getCableVoltage(cable.getId()));
    }

    public float getCableVoltage(UUID cableId)
    {
        CableAgent cable = agents.get(cableId);
        if(cable == null) return 0f;

        Map<UUID, Float> voltageMap = applyVoltage(cable.lossmap(), false);
        return calculateVoltage(voltageMap);
    }

    private void clearGeneratorLosses(UUID generatorId)
    {
        UUID cableId = nodeJoints.get(generatorId);
        if(cableId != null)
            clearGeneratorLosses(generatorId, cableId);
    }

    private void clearGeneratorLosses(UUID generatorId, UUID cableId)
    {
        clearGeneratorLosses(generatorId, cableId, new HashSet<>());
    }

    private void clearGeneratorLosses(UUID generatorId, UUID cableId, HashSet<UUID> checked)
    {
        UUID current = cableId;

        for(;;){
            CableAgent cable = agents.get(current);
            if(cable == null || !checked.add(current))
                break;

            cable.lossmap().remove(generatorId);

            LOGGER.log(System.Logger.Level.DEBUG,
                    "removing generator %s losses at %s".formatted(generatorId, current));

            List<UUID> filtrateLinks = cable.links().stream()
                    .filter(Predicate.not(checked::contains))
                    .toList();

            if(filtrateLinks.isEmpty())
                break;
            else if(filtrateLinks.size() > 1)
                filtrateLinks.forEach(s -> clearGeneratorLosses(generatorId, s, checked));

            current = filtrateLinks.get(0);
        }
    }

    private void remapLosses(UUID generatorId)
    {
        UUID cableId = nodeJoints.get(generatorId);
        if(cableId != null)
            remapLosses(generatorId, cableId);
    }

    private void remapLosses(UUID generatorId, UUID cableId)
    {
        if(!agents.containsKey(cableId)) return;

        List<UUID> activeNodes = new ArrayList<>();
        activeNodes.add(cableId);
        initCableLoss(generatorId, cableId);
        remapLosses(generatorId, activeNodes, true);
    }

    private void partialRemapLosses(UUID generatorId, UUID... points)
    {
        remapLosses(generatorId, new ArrayList<>(List.of(points)), false);
    }

    private void remapLosses(UUID generatorId, List<UUID> activeNodes, boolean isFull)
    {
        LOGGER.log(System.Logger.Level.DEBUG, "remapping...");

        HashSet<UUID> checked;
        List<UUID> consumers = new ArrayList<>();

        if(isFull){
            checked = new HashSet<>(activeNodes);
        }else{
            checked = null;
        }

        while(!activeNodes.isEmpty()){

            UUID nearestCableId = activeNodes.stream()
                    .filter(agents::containsKey)
                    .filter(s -> agents.get(s).lossmap().containsKey(generatorId))
                    .min(Comparator.comparing(s -> agents.get(s).lossmap().get(generatorId)))
                    .orElse(null);

            if(nearestCableId == null)
                break;

            CableAgent nearestCable = agents.get(nearestCableId);

            for(UUID linkId : new ArrayList<>(nearestCable.links())){
                CableAgent cable = agents.get(linkId);
                if(cable == null) continue;

                // Q-14: вес ребра — потеря следующего кабеля.
                float loss = nearestCable.lossmap().get(generatorId) + cable.loss();
                if(
                        !cable.lossmap().containsKey(generatorId) ||
                         cable.lossmap().get(generatorId) > loss ||
                         (checked != null && !checked.contains(linkId))
                ) {
                    cable.lossmap().put(generatorId, loss);
                    activeNodes.add(linkId);
                    if(checked != null) checked.add(linkId);

                    for(UUID nodeId : new ArrayList<>(cable.nodes())){
                        if(nodes.get(nodeId) instanceof NetConsumer)
                            consumers.add(nodeId);
                    }

                    LOGGER.log(System.Logger.Level.DEBUG,
                            "%s updated loss to %f".formatted(linkId, loss));
                }
            }
            activeNodes.remove(nearestCableId);
        }
        consumers.forEach(this::updatePowerStatement);
    }

    private void initCableLoss(UUID generatorId, UUID cableId)
    {
        CableAgent cable = agents.get(cableId);
        if(cable != null)
            cable.lossmap().put(generatorId, cable.loss());
    }

    private Map<UUID, Float> applyVoltage(Map<UUID, Float> lossmap, boolean isNominal)
    {
        Map<UUID, Float> voltageMap = new HashMap<>();

        lossmap.forEach((uuid, loss) -> {
            if(!(nodes.get(uuid) instanceof NetGenerator generator)) return;

            float voltage;
            if(isNominal) voltage = generator.getNominalVoltage();
            else voltage = generator.getVoltage();

            // D5: битые значения не должны заражать карту напряжения.
            if(!Float.isFinite(voltage) || !Float.isFinite(loss)) return;

            voltageMap.put(uuid, Math.max(0f, voltage - loss));
        });

        return voltageMap;
    }

    private Map<UUID, Float> getBalancedPowerMap(CableAgent cable, float power)
    {
        Map<UUID, Float> powerMap = new HashMap<>();
        Map<UUID, Float> ratioMap = new HashMap<>();

        cable.lossmap().forEach((uuid, loss) -> {
            if(!(nodes.get(uuid) instanceof NetGenerator generator)) return;

            float available = (generator.getNominalVoltage() - loss) * generator.getAmperage();

            // D5: отрицательная, бесконечная или NaN доступная мощность
            // не участвует в балансе.
            if(!Float.isFinite(available) || available <= 0f) return;

            powerMap.put(uuid, available);
        });

        float absolutePower = 0f;
        for(float available : powerMap.values()) absolutePower += available;

        // Не делим на ноль/бесконечность: долей нет.
        if(!Float.isFinite(absolutePower) || absolutePower <= 0f) return ratioMap;

        // Некорректный запрос тоже не должен давать NaN/Infinity в долях.
        if(!Float.isFinite(power) || power <= 0f) return ratioMap;

        final float totalPower = absolutePower;
        powerMap.forEach((uuid, available) -> {
            float share = available / totalPower * power;
            if(Float.isFinite(share) && share >= 0f)
                ratioMap.put(uuid, share);
        });

        return ratioMap;
    }

    private float calculateVoltage(Map<UUID, Float> voltageMap)
    {
        return (float) voltageMap.values().stream()
                .mapToDouble(Float::floatValue)
                .max()
                .orElse(0f);
    }

    private void disconnect(UUID nodeId)
    {
        NetNode node = nodes.get(nodeId);
        if(node == null) return;

        UUID cableId = nodeJoints.get(nodeId);
        CableAgent cable = cableId != null ? agents.get(cableId) : null;

        if(node instanceof NetGenerator generator){
            clearGeneratorLosses(nodeId);
            generator.flushConsumers();
        }else if(node instanceof NetConsumer && cable != null){
            for(UUID generatorId : new ArrayList<>(cable.lossmap().keySet())){
                if(nodes.get(generatorId) instanceof NetGenerator generator)
                    generator.removeConsumer(nodeId);
            }
        }
    }
}
