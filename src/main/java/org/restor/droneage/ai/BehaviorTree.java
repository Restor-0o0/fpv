package org.restor.droneage.ai;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;

/** Compact behavior-tree node set (Sequence, Selector, Inverter, Condition, Action). */
public final class BehaviorTree {
    public enum Status { SUCCESS, FAILURE, RUNNING }

    public interface Node {
        Status tick(Blackboard blackboard);
    }

    public record Condition(Predicate<Blackboard> predicate) implements Node {
        @Override
        public Status tick(Blackboard blackboard) {
            return predicate.test(blackboard) ? Status.SUCCESS : Status.FAILURE;
        }
    }

    public record Action(Function<Blackboard, Status> action) implements Node {
        @Override
        public Status tick(Blackboard blackboard) {
            Status result = action.apply(blackboard);
            return result == null ? Status.FAILURE : result;
        }
    }

    public static final class Sequence implements Node {
        private final List<Node> children;

        public Sequence(Node... children) {
            this.children = Arrays.asList(children);
        }

        @Override
        public Status tick(Blackboard blackboard) {
            for (Node child : children) {
                Status status = child.tick(blackboard);
                if (status != Status.SUCCESS) return status;
            }
            return Status.SUCCESS;
        }
    }

    public static final class Selector implements Node {
        private final List<Node> children;

        public Selector(Node... children) {
            this.children = Arrays.asList(children);
        }

        @Override
        public Status tick(Blackboard blackboard) {
            for (Node child : children) {
                Status status = child.tick(blackboard);
                if (status != Status.FAILURE) return status;
            }
            return Status.FAILURE;
        }
    }

    public record Inverter(Node child) implements Node {
        @Override
        public Status tick(Blackboard blackboard) {
            return switch (child.tick(blackboard)) {
                case SUCCESS -> Status.FAILURE;
                case FAILURE -> Status.SUCCESS;
                case RUNNING -> Status.RUNNING;
            };
        }
    }

    private BehaviorTree() {}
}
