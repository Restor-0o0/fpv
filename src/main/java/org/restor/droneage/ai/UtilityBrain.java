package org.restor.droneage.ai;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.ToDoubleFunction;

/** Weighted utility scorer: each option sums clamped consideration scores * weights. */
public final class UtilityBrain {
    public record Consideration(String name, double weight, ToDoubleFunction<Blackboard> score) {}

    public record Option(String name, List<Consideration> considerations, Consumer<Blackboard> execute) {
        public double utility(Blackboard blackboard) {
            double total = 0;
            for (Consideration c : considerations) {
                double raw = c.score().applyAsDouble(blackboard);
                double clamped = Double.isFinite(raw) ? Math.max(0.0, Math.min(1.0, raw)) : 0.0;
                total += clamped * Math.max(0.0, c.weight());
            }
            return total;
        }
    }

    public Optional<Option> choose(Blackboard blackboard, List<Option> options) {
        Option best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (Option option : options) {
            double score = option.utility(blackboard);
            if (score > bestScore) {
                bestScore = score;
                best = option;
            }
        }
        return Optional.ofNullable(best);
    }

    public Optional<Option> run(Blackboard blackboard, List<Option> options) {
        Optional<Option> choice = choose(blackboard, options);
        choice.ifPresent(o -> {
            if (o.execute() != null) o.execute().accept(blackboard);
        });
        return choice;
    }
}
