package org.restor.droneage.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;

/** Tiny forward GOAP planner over symbolic world facts. */
public final class GoapPlanner {
    public record Action(String name, Set<String> preconditions, Set<String> addEffects,
                         Set<String> removeEffects, int cost) {}

    private record Node(Set<String> state, List<Action> plan, int cost) {}

    private GoapPlanner() {}

    public static List<Action> plan(Set<String> initial, Set<String> goal, List<Action> actions) {
        if (initial == null || goal == null || actions == null) return List.of();
        if (initial.containsAll(goal)) return List.of();
        PriorityQueue<Node> open = new PriorityQueue<>(Comparator.comparingInt(Node::cost));
        Map<Set<String>, Integer> best = new HashMap<>();
        Set<String> start = Set.copyOf(initial);
        open.add(new Node(start, List.of(), 0));
        best.put(start, 0);
        int expanded = 0;
        while (!open.isEmpty() && expanded++ < 2000) {
            Node node = open.poll();
            if (node.plan().size() > 32) continue;
            for (Action action : actions) {
                if (!node.state().containsAll(action.preconditions())) continue;
                Set<String> next = new HashSet<>(node.state());
                next.removeAll(action.removeEffects());
                next.addAll(action.addEffects());
                Set<String> key = Set.copyOf(next);
                int cost = node.cost() + Math.max(0, action.cost());
                if (best.getOrDefault(key, Integer.MAX_VALUE) <= cost) continue;
                List<Action> plan = new ArrayList<>(node.plan());
                plan.add(action);
                if (next.containsAll(goal)) return List.copyOf(plan);
                best.put(key, cost);
                open.add(new Node(key, List.copyOf(plan), cost));
            }
        }
        return List.of();
    }
}
