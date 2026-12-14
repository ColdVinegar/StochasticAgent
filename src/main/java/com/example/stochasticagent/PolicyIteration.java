package com.example.stochasticagent;

import java.util.*;

public class PolicyIteration {
    private final Environment environment;
    private final double gamma;
    private final double theta;
    private final Map<Position, Double> utilities = new HashMap<>();
    private final Map<Position, Action> policy = new HashMap<>();
    private int iterations;

    public PolicyIteration(Environment environment, double gamma) {
        this(environment, gamma, 1e-9);
    }
    public PolicyIteration(Environment environment, double gamma, double theta) {
        this.environment = environment; this.gamma = gamma; this.theta = theta;
        initialize();
    }
    private void initialize() {
        for (int r = 0; r < environment.getHeight(); r++) for (int c = 0; c < environment.getWidth(); c++) {
            Position p = new Position(r, c);
            utilities.put(p, 0.0);
            if (environment.getCell(p) == CellType.NORMAL) policy.put(p, Action.values()[(r + c) % 4]);
            else if (environment.isTerminal(p)) utilities.put(p, environment.getReward(p));
        }
    }
    public void solve() {
        boolean stable = false;
        while (!stable && iterations < 10_000) {
            evaluatePolicy();
            stable = improvePolicy();
            iterations++;
        }
    }
    private void evaluatePolicy() {
        double delta;
        do {
            delta = 0;
            Map<Position, Double> next = new HashMap<>(utilities);
            for (Position state : policy.keySet()) {
                double value = environment.getReward(state);
                for (var transition : environment.getTransitions(state, policy.get(state)).entrySet())
                    value += gamma * transition.getValue() * utilities.get(transition.getKey());
                next.put(state, value);
                delta = Math.max(delta, Math.abs(value - utilities.get(state)));
            }
            utilities.putAll(next);
        } while (delta > theta);
    }
    private boolean improvePolicy() {
        boolean stable = true;
        for (Position state : policy.keySet()) {
            Action old = policy.get(state), best = old;
            double bestValue = expectedUtility(state, old);
            for (Action action : Action.values()) {
                double value = expectedUtility(state, action);
                if (value > bestValue + 1e-12) { bestValue = value; best = action; }
            }
            if (best != old) { policy.put(state, best); stable = false; }
        }
        return stable;
    }
    public double expectedUtility(Position state, Action action) {
        double value = environment.getReward(state);
        for (var transition : environment.getTransitions(state, action).entrySet())
            value += gamma * transition.getValue() * utilities.get(transition.getKey());
        return value;
    }
    public double getUtility(Position p) { return utilities.getOrDefault(p, 0.0); }
    public Action getAction(Position p) { return policy.get(p); }
    public Map<Position, Double> getUtilities() { return Collections.unmodifiableMap(utilities); }
    public Map<Position, Action> getPolicy() { return Collections.unmodifiableMap(policy); }
    public int getIterations() { return iterations; }
    public double getGamma() { return gamma; }
}
