package org.restor.droneage.ai;

import org.junit.jupiter.api.Test;
import org.restor.droneage.component.FirmwareType;
import org.restor.droneage.component.ModuleType;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AiLayerTest {
    @Test
    void roleStateMachineUsesSafetyPriorityOrder() {
        assertEquals(DroneState.EMERGENCY_LAND,
            RoleStateMachine.decide(DroneState.WORK, 0.02f, false, true, true, false));
        assertEquals(DroneState.LOST_LINK,
            RoleStateMachine.decide(DroneState.WORK, 0.5f, false, true, false, false));
        assertEquals(DroneState.RETURN_BASE,
            RoleStateMachine.decide(DroneState.WORK, 0.15f, false, true, false, true));
        assertEquals(DroneState.STUCK_RECOVERY,
            RoleStateMachine.decide(DroneState.WORK, 0.8f, false, true, true, true));
        assertEquals(DroneState.IDLE,
            RoleStateMachine.decide(DroneState.WORK, 0.8f, false, false, false, true));
        assertEquals(DroneState.WORK,
            RoleStateMachine.decide(DroneState.WORK, 0.8f, false, true, false, true));
        assertEquals(DroneState.HAUL,
            RoleStateMachine.decide(null, 0.8f, true, true, false, true));
    }

    @Test
    void blackboardRemembersUntilTtlExpires() {
        Blackboard bb = new Blackboard();
        bb.put("home", "dock");
        bb.remember("target", 42, 2);
        assertTrue(bb.has("target"));
        assertEquals(42, bb.get("target", Integer.class));
        bb.advance();
        bb.advance();
        bb.advance();
        assertFalse(bb.has("target"));
        assertNull(bb.get("target"));
        assertEquals("dock", bb.get("home"));
        assertEquals(1, bb.size());
    }

    @Test
    void behaviorTreeSequenceSelectorAndInverterWork() {
        Blackboard bb = new Blackboard();
        bb.put("battery", 0.15);
        var lowBattery = new BehaviorTree.Condition(b -> (Double) b.get("battery") < 0.2);
        var working = new BehaviorTree.Action(b -> BehaviorTree.Status.SUCCESS);
        var failing = new BehaviorTree.Action(b -> BehaviorTree.Status.FAILURE);
        assertEquals(BehaviorTree.Status.SUCCESS, new BehaviorTree.Sequence(lowBattery, working).tick(bb));
        assertEquals(BehaviorTree.Status.FAILURE, new BehaviorTree.Sequence(failing, working).tick(bb));
        assertEquals(BehaviorTree.Status.SUCCESS, new BehaviorTree.Selector(failing, working).tick(bb));
        assertEquals(BehaviorTree.Status.SUCCESS, new BehaviorTree.Inverter(failing).tick(bb));
        assertEquals(BehaviorTree.Status.FAILURE, new BehaviorTree.Inverter(working).tick(bb));
    }

    @Test
    void utilityBrainPicksHighestWeightedOption() {
        Blackboard bb = new Blackboard();
        bb.put("need", 0.9);
        bb.put("distance", 0.2);
        UtilityBrain brain = new UtilityBrain();
        var deliver = new UtilityBrain.Option("deliver", List.of(
            new UtilityBrain.Consideration("need", 2.0, b -> (Double) b.get("need")),
            new UtilityBrain.Consideration("distance", 1.0, b -> (Double) b.get("distance"))), b -> bb.put("picked", "deliver"));
        var idle = new UtilityBrain.Option("idle", List.of(
            new UtilityBrain.Consideration("idle", 1.0, b -> 1.0)), b -> bb.put("picked", "idle"));
        var chosen = brain.run(bb, List.of(deliver, idle));
        assertTrue(chosen.isPresent());
        assertEquals("deliver", chosen.get().name());
        assertEquals("deliver", bb.get("picked"));
    }

    @Test
    void goapPlannerFindsCheapestValidPlan() {
        var getWood = new GoapPlanner.Action("get_wood", Set.of(), Set.of("hasWood"), Set.of(), 1);
        var getStone = new GoapPlanner.Action("get_stone", Set.of(), Set.of("hasStone"), Set.of(), 4);
        var craft = new GoapPlanner.Action("craft", Set.of("hasWood", "hasStone"), Set.of("crafted"),
            Set.of("hasWood", "hasStone"), 1);
        var plan = GoapPlanner.plan(Set.of(), Set.of("crafted"), List.of(craft, getWood, getStone));
        assertEquals(3, plan.size());
        assertEquals("craft", plan.get(2).name());
        assertTrue(plan.stream().limit(2).anyMatch(a -> a.name().equals("get_stone")));
        assertTrue(plan.stream().limit(2).anyMatch(a -> a.name().equals("get_wood")));
        assertTrue(GoapPlanner.plan(Set.of("crafted"), Set.of("crafted"), List.of(craft)).isEmpty());
    }

    @Test
    void claimTableLeasesAndExpires() {
        ClaimTable<String> table = new ClaimTable<>();
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        assertTrue(table.claim(a, "field", 0, 10));
        assertTrue(table.available("field", a, 5));
        assertFalse(table.available("field", b, 5));
        assertFalse(table.claim(b, "field", 5, 10));
        assertEquals("field", table.targetOf(a, 5));
        assertTrue(table.available("field", b, 10));
        assertTrue(table.claim(b, "field", 10, 10));
        assertNull(table.targetOf(a, 10));
        assertEquals("field", table.targetOf(b, 11));
        assertTrue(table.release(b, 11));
        assertNull(table.targetOf(b, 11));
    }

    @Test
    void swarmPlannerSeparatesAndOrbits() {
        var push = SwarmPlanner.separation(new SwarmPlanner.Vec2(0, 0),
            List.of(new SwarmPlanner.Vec2(1, 0), new SwarmPlanner.Vec2(10, 0)), 2.0);
        assertTrue(push.x() < 0); // pushed away from the close neighbour
        assertEquals(0.0, push.z(), 1e-9);
        var a = SwarmPlanner.orbitSlot(0, 4, 5);
        var b = SwarmPlanner.orbitSlot(2, 4, 5);
        assertEquals(5.0, Math.hypot(a.x(), a.z()), 1e-6);
        assertEquals(5.0, Math.hypot(b.x(), b.z()), 1e-6);
        assertTrue(a.x() > 4.9 && b.x() < -4.9);
        var clamped = SwarmPlanner.clamp(new SwarmPlanner.Vec2(3, 4), 2.0);
        assertEquals(2.0, Math.hypot(clamped.x(), clamped.z()), 1e-6);
    }

    @Test
    void fleetRolesMapFirmwareAndModules() {
        assertEquals(FleetRole.COURIER, FleetRole.forFirmwareAndModule(FirmwareType.COURIER, ModuleType.STORAGE));
        assertEquals(FleetRole.FARMER, FleetRole.forFirmwareAndModule(FirmwareType.FARMER, ModuleType.SPRAYER));
        assertEquals(FleetRole.MINER, FleetRole.forFirmwareAndModule(FirmwareType.MINER, ModuleType.DRILL));
        assertEquals(FleetRole.GUARD, FleetRole.forFirmwareAndModule(FirmwareType.GUARDIAN, ModuleType.DART_GUN));
        assertEquals(FleetRole.REPAIR, FleetRole.forFirmwareAndModule(null, ModuleType.MANIPULATOR));
        assertNotNull(FleetRole.PATROL);
        assertNull(FleetRole.forFirmwareAndModule(null, ModuleType.SPRAYER));
    }
}
