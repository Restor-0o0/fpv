package org.restor.droneage.ai;

import org.restor.droneage.component.FirmwareType;
import org.restor.droneage.component.ModuleType;

import java.util.List;

/** Role catalogue binding a firmware/mode/module combination to a fleet duty. */
public enum FleetRole {
    COURIER(FirmwareType.COURIER, List.of(ModuleType.STORAGE), DroneState.HAUL),
    FARMER(FirmwareType.FARMER,
        List.of(ModuleType.SPRAYER, ModuleType.SEEDER, ModuleType.HARVESTER, ModuleType.WEEDER), DroneState.WORK),
    MINER(FirmwareType.MINER,
        List.of(ModuleType.DRILL, ModuleType.LUMBERJACK, ModuleType.AQUATIC_COLLECTOR, ModuleType.ORE_SCANNER),
        DroneState.WORK),
    GUARD(FirmwareType.GUARDIAN, List.of(), DroneState.WORK),
    PATROL(FirmwareType.SCOUT, List.of(), DroneState.SCAN),
    REPAIR(null, List.of(ModuleType.MANIPULATOR), DroneState.WORK),
    SCOUT(FirmwareType.SCOUT, List.of(), DroneState.SCAN);

    private final FirmwareType firmware;
    private final List<ModuleType> modules;
    private final DroneState baseState;

    FleetRole(FirmwareType firmware, List<ModuleType> modules, DroneState baseState) {
        this.firmware = firmware;
        this.modules = modules;
        this.baseState = baseState;
    }

    public FirmwareType firmware() {
        return firmware;
    }

    public List<ModuleType> modules() {
        return modules;
    }

    public DroneState baseState() {
        return baseState;
    }

    public boolean accepts(FirmwareType fw, ModuleType module) {
        if (firmware == null) return true;
        if (fw != firmware) return false;
        return modules.isEmpty() || module == null || modules.contains(module);
    }

    public static FleetRole forFirmwareAndModule(FirmwareType fw, ModuleType module) {
        if (fw == null) {
            if (module == ModuleType.MANIPULATOR) return REPAIR;
            return null;
        }
        for (FleetRole role : values()) {
            if (role.accepts(fw, module)) return role;
        }
        return null;
    }
}
