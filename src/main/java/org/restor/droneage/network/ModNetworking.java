package org.restor.droneage.network;

import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public class ModNetworking {
    private static final String PROTOCOL_VERSION = "1";

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION);

        registrar.playToServer(ControllerPacket.TYPE, ControllerPacket.STREAM_CODEC, ControllerPacket::handle);
        registrar.playToServer(CycleModePacket.TYPE, CycleModePacket.STREAM_CODEC, CycleModePacket::handle);
        registrar.playToServer(CameraAnglePacket.TYPE, CameraAnglePacket.STREAM_CODEC, CameraAnglePacket::handle);
        registrar.playToServer(DroneRatesPacket.TYPE, DroneRatesPacket.STREAM_CODEC, DroneRatesPacket::handle);
        registrar.playToServer(SetDroneCodePacket.TYPE, SetDroneCodePacket.STREAM_CODEC, SetDroneCodePacket::handle);
        registrar.playToServer(StartRemoteControlPacket.TYPE, StartRemoteControlPacket.STREAM_CODEC, StartRemoteControlPacket::handle);
        registrar.playToServer(StationCodesPacket.TYPE, StationCodesPacket.STREAM_CODEC, StationCodesPacket::handle);
        registrar.playToServer(PlaneControllerPacket.TYPE, PlaneControllerPacket.STREAM_CODEC, PlaneControllerPacket::handle);
        registrar.playToServer(RaceStartConfigPacket.TYPE, RaceStartConfigPacket.STREAM_CODEC, RaceStartConfigPacket::handle);
        registrar.playToServer(RaceGateConfigPacket.TYPE, RaceGateConfigPacket.STREAM_CODEC, RaceGateConfigPacket::handle);
        registrar.playToServer(RaceMarkPacket.TYPE, RaceMarkPacket.STREAM_CODEC, RaceMarkPacket::handle);
        registrar.playToServer(PlaneOrbitPacket.TYPE, PlaneOrbitPacket.STREAM_CODEC, PlaneOrbitPacket::handle);
        registrar.playToServer(PlaneStrikePacket.TYPE, PlaneStrikePacket.STREAM_CODEC, PlaneStrikePacket::handle);
        registrar.playToServer(PlaneTargetStreamPacket.TYPE, PlaneTargetStreamPacket.STREAM_CODEC, PlaneTargetStreamPacket::handle);
        registrar.playToServer(FirePayloadPacket.TYPE, FirePayloadPacket.STREAM_CODEC, FirePayloadPacket::handle);
        registrar.playToServer(FireWeaponPacket.TYPE, FireWeaponPacket.STREAM_CODEC, FireWeaponPacket::handle);
        registrar.playToServer(ModGunFirePacket.TYPE, ModGunFirePacket.STREAM_CODEC, ModGunFirePacket::handle);
        registrar.playToServer(DronePosePacket.TYPE, DronePosePacket.STREAM_CODEC, DronePosePacket::handle);
        registrar.playToServer(DroneDismountPacket.TYPE, DroneDismountPacket.STREAM_CODEC, DroneDismountPacket::handle);
        registrar.playToServer(RoverRemotePacket.TYPE, RoverRemotePacket.STREAM_CODEC, RoverRemotePacket::handle);
        registrar.playToServer(RoverReloadPacket.TYPE, RoverReloadPacket.STREAM_CODEC, RoverReloadPacket::handle);
        registrar.playToServer(RoverMortarRangePacket.TYPE, RoverMortarRangePacket.STREAM_CODEC,
            RoverMortarRangePacket::handle);
        registrar.playToServer(RoverMortarModePacket.TYPE, RoverMortarModePacket.STREAM_CODEC,
            RoverMortarModePacket::handle);
        registrar.playToServer(RoverCargoPacket.TYPE, RoverCargoPacket.STREAM_CODEC, RoverCargoPacket::handle);
        registrar.playToServer(RoverMinePacket.TYPE, RoverMinePacket.STREAM_CODEC, RoverMinePacket::handle);
        registrar.playToServer(RoverRocketPacket.TYPE, RoverRocketPacket.STREAM_CODEC, RoverRocketPacket::handle);
        registrar.playToServer(RoverDetonatePacket.TYPE, RoverDetonatePacket.STREAM_CODEC, RoverDetonatePacket::handle);
        registrar.playToServer(RoverSwitchGunPacket.TYPE, RoverSwitchGunPacket.STREAM_CODEC, RoverSwitchGunPacket::handle);
        registrar.playToServer(DeployDronePacket.TYPE, DeployDronePacket.STREAM_CODEC, DeployDronePacket::handle);
        registrar.playToServer(SetServerRulesPacket.TYPE, SetServerRulesPacket.STREAM_CODEC, SetServerRulesPacket::handle);
        registrar.playToServer(AssemblySlotPacket.TYPE, AssemblySlotPacket.STREAM_CODEC, AssemblySlotPacket::handle);
        registrar.playToServer(ToggleRemoteCameraPacket.TYPE, ToggleRemoteCameraPacket.STREAM_CODEC, ToggleRemoteCameraPacket::handle);
        registrar.playToServer(RoverDrivePacket.TYPE, RoverDrivePacket.STREAM_CODEC, RoverDrivePacket::handle);
        registrar.playToServer(CargoCarryPacket.TYPE, CargoCarryPacket.STREAM_CODEC, CargoCarryPacket::handle);
        registrar.playToServer(PickupBlockCargoPacket.TYPE, PickupBlockCargoPacket.STREAM_CODEC, PickupBlockCargoPacket::handle);
        registrar.playToServer(NavBeaconConfigPacket.TYPE, NavBeaconConfigPacket.STREAM_CODEC, NavBeaconConfigPacket::handle);
        registrar.playToServer(DispatchCommandPacket.TYPE, DispatchCommandPacket.STREAM_CODEC, DispatchCommandPacket::handle);

        registrar.playToClient(RaceTimerPacket.TYPE, RaceTimerPacket.STREAM_CODEC, RaceTimerPacket::handle);
        registrar.playToClient(GhostDataPacket.TYPE, GhostDataPacket.STREAM_CODEC, GhostDataPacket::handle);
        registrar.playToClient(ExplosionParticlesPacket.TYPE, ExplosionParticlesPacket.STREAM_CODEC, ExplosionParticlesPacket::handle);
        registrar.playToClient(LineOfSightPacket.TYPE, LineOfSightPacket.STREAM_CODEC, LineOfSightPacket::handle);
        registrar.playToClient(ServerRulesPacket.TYPE, ServerRulesPacket.STREAM_CODEC, ServerRulesPacket::handle);
        registrar.playToClient(RoverShotEffectPacket.TYPE, RoverShotEffectPacket.STREAM_CODEC, RoverShotEffectPacket::handle);
    }
}
