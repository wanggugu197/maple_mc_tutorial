package com.solar_grimoire.common.block.enums;

import com.solar_grimoire.common.block.base.ISolarLevel;

import lombok.Getter;

public enum SolarBatteryLevel implements ISolarLevel {

    I(50000, 1),
    II(600000, 3),
    III(20000000, 5);

    @Getter
    private final long maxEnergy;

    @Getter
    private final long energyPerTick;

    SolarBatteryLevel(long maxEnergy, long energyPerTick) {
        this.maxEnergy = maxEnergy;
        this.energyPerTick = energyPerTick;
    }
}
