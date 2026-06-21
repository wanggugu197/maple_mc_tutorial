package com.solar_grimoire.common.block.enums;

import com.solar_grimoire.common.block.base.ISolarLevel;

import lombok.Getter;

public enum SolarEnergyAccumulatorLevel implements ISolarLevel {

    I(5000, 2),
    II(15000, 4),
    III(50000, 8);

    @Getter
    private final long maxEnergy;

    @Getter
    private final long energyPerTick;

    SolarEnergyAccumulatorLevel(long maxEnergy, long energyPerTick) {
        this.maxEnergy = maxEnergy;
        this.energyPerTick = energyPerTick;
    }
}
