package com.example.stochasticagent;

import java.util.*;

/** Агент знает своё текущее состояние, но не может гарантировать результат действия. */
public class Agent {
    private Position position;
    private final Random random = new Random();
    private final List<Position> path = new ArrayList<>();
    private double totalReward;
    private int steps;
    private boolean finished;

    public Agent(Position start) { reset(start); }
    public void reset(Position start) {
        position = start; path.clear(); path.add(start); totalReward = 0; steps = 0; finished = false;
    }
    public Position move(Environment environment, PolicyIteration solver) {
        if (finished) return position;
        Action action = solver.getAction(position);
        if (action == null) { finished = true; return position; }
        double roll = random.nextDouble();
        Action actual = roll < environment.getIntendedProbability() ? action
                : roll < environment.getIntendedProbability() + environment.getSideProbability() ? action.left() : action.right();
        position = environment.move(position, actual);
        steps++;
        totalReward += environment.getReward(position);
        path.add(position);
        finished = environment.isTerminal(position);
        return position;
    }
    public Position getPosition() { return position; }
    public List<Position> getPath() { return Collections.unmodifiableList(path); }
    public double getTotalReward() { return totalReward; }
    public int getSteps() { return steps; }
    public boolean isFinished() { return finished; }
}
