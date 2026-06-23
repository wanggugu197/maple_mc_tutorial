package com.solar_grimoire.common.block.enums;

import com.solar_grimoire.common.block.base.ISolarLevel;

import lombok.Getter;

public enum SolarStorageBoxLevel implements ISolarLevel {

    I(20000, 1, 16 * 4),
    II(100000, 3, 16 * 8),
    III(800000, 5, 16 * 12);

    @Getter
    private final long maxEnergy;

    @Getter
    private final long energyPerTick;

    @Getter
    private final int slotCount;

    SolarStorageBoxLevel(long maxEnergy, long energyPerTick, int slotCount) {
        this.maxEnergy = maxEnergy;
        this.energyPerTick = energyPerTick;
        this.slotCount = slotCount;
    }
}
