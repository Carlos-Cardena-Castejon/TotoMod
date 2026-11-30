package com.toto.persistence;

import com.toto.ai.TotoMLP;
import com.toto.ai.TotoMemory;
import com.toto.ai.TotoState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.UUID;

public class TotoPersistence {
    private static final String ROOT_TAG = "TotoModData";

    private TotoPersistence() {
    }

    public static void save(CompoundTag tag, TotoState state, TotoMemory memory, TotoMLP mlp) {
        CompoundTag data = new CompoundTag();

        // Estado interno
        CompoundTag stateTag = new CompoundTag();
        stateTag.putDouble("hambre", state.getHambre());
        stateTag.putDouble("enojo", state.getEnojo());
        stateTag.putDouble("energia", state.getEnergia());
        stateTag.putDouble("confianza", state.getConfianza());
        data.put("state", stateTag);

        // Vínculo de memoria
        if (memory.getBondedPlayerId() != null) {
            data.putUUID("bondedPlayerId", memory.getBondedPlayerId());
        }

        // Pesos y sesgos del MLP (5 -> 8 -> 4)
        CompoundTag mlpTag = new CompoundTag();
        mlpTag.put("biasH", doubleArrayToList(mlp.getBiasH()));
        mlpTag.put("biasO", doubleArrayToList(mlp.getBiasO()));

        ListTag weightsIHList = new ListTag();
        for (double[] row : mlp.getWeightsIH()) {
            weightsIHList.add(doubleArrayToList(row));
        }
        mlpTag.put("weightsIH", weightsIHList);

        ListTag weightsHOList = new ListTag();
        for (double[] row : mlp.getWeightsHO()) {
            weightsHOList.add(doubleArrayToList(row));
        }
        mlpTag.put("weightsHO", weightsHOList);

        data.put("mlp", mlpTag);
        tag.put(ROOT_TAG, data);
    }

    public static void load(CompoundTag tag, TotoState state, TotoMemory memory, TotoMLP mlp) {
        if (!tag.contains(ROOT_TAG, Tag.TAG_COMPOUND)) {
            return;
        }
        CompoundTag data = tag.getCompound(ROOT_TAG);

        if (data.contains("state", Tag.TAG_COMPOUND)) {
            CompoundTag stateTag = data.getCompound("state");
            state.setHambre(stateTag.getDouble("hambre"));
            state.setEnojo(stateTag.getDouble("enojo"));
            state.setEnergia(stateTag.getDouble("energia"));
            state.setConfianza(stateTag.getDouble("confianza"));
        }

        if (data.hasUUID("bondedPlayerId")) {
            UUID bonded = data.getUUID("bondedPlayerId");
            memory.setBondedPlayerId(bonded);
        }

        if (data.contains("mlp", Tag.TAG_COMPOUND)) {
            CompoundTag mlpTag = data.getCompound("mlp");
            copyIntoArray(mlpTag.getList("biasH", Tag.TAG_DOUBLE), mlp.getBiasH());
            copyIntoArray(mlpTag.getList("biasO", Tag.TAG_DOUBLE), mlp.getBiasO());

            ListTag weightsIHList = mlpTag.getList("weightsIH", Tag.TAG_LIST);
            double[][] weightsIH = mlp.getWeightsIH();
            for (int r = 0; r < Math.min(weightsIH.length, weightsIHList.size()); r++) {
                copyIntoArray(weightsIHList.getList(r), weightsIH[r]);
            }

            ListTag weightsHOList = mlpTag.getList("weightsHO", Tag.TAG_LIST);
            double[][] weightsHO = mlp.getWeightsHO();
            for (int r = 0; r < Math.min(weightsHO.length, weightsHOList.size()); r++) {
                copyIntoArray(weightsHOList.getList(r), weightsHO[r]);
            }
        }
    }

    private static ListTag doubleArrayToList(double[] array) {
        ListTag list = new ListTag();
        for (double v : array) {
            CompoundTag entry = new CompoundTag();
            entry.putDouble("v", v);
            list.add(entry);
        }
        return list;
    }

    private static void copyIntoArray(ListTag list, double[] target) {
        for (int i = 0; i < Math.min(target.length, list.size()); i++) {
            CompoundTag entry = list.getCompound(i);
            target[i] = entry.getDouble("v");
        }
    }
}