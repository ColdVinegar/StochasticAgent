package com.example.stochasticagent;

import java.util.*;

public class Environment {
    private final int height, width;
    private final CellType[][] cells;
    private final Position start, goal, trap;
    private final double normalReward, goalReward, trapReward;
    private final double intendedProbability, sideProbability;

    public Environment(int height, int width, Position start, Position goal, Position trap,
                       double normalReward, double goalReward, double trapReward,
                       double intendedProbability, double sideProbability) {
        this(height, width, start, goal, trap, Set.of(), normalReward, goalReward, trapReward,
                intendedProbability, sideProbability);
    }

    public Environment(int height, int width, Position start, Position goal, Position trap,
                       Set<Position> walls, double normalReward, double goalReward, double trapReward,
                       double intendedProbability, double sideProbability) {
        if (height < 2 || width < 2) throw new IllegalArgumentException("Размер поля должен быть не меньше 2×2");
        if (Math.abs(intendedProbability + 2 * sideProbability - 1.0) > 1e-9)
            throw new IllegalArgumentException("Вероятности переходов должны давать сумму 1");
        this.height = height; this.width = width;
        this.start = start; this.goal = goal; this.trap = trap;
        this.normalReward = normalReward; this.goalReward = goalReward; this.trapReward = trapReward;
        this.intendedProbability = intendedProbability; this.sideProbability = sideProbability;
        validate(start); validate(goal); validate(trap);
        if (goal.equals(trap) || start.equals(goal) || start.equals(trap))
            throw new IllegalArgumentException("Начало, цель и отрицательное состояние должны быть разными");
        cells = new CellType[height][width];
        for (int r = 0; r < height; r++) Arrays.fill(cells[r], CellType.NORMAL);
        for (Position wall : walls) {
            validate(wall);
            if (wall.equals(start) || wall.equals(goal) || wall.equals(trap))
                throw new IllegalArgumentException("Стена не может занимать старт, цель или ловушку");
            cells[wall.getRow()][wall.getCol()] = CellType.WALL;
        }
        cells[goal.getRow()][goal.getCol()] = CellType.GOAL;
        cells[trap.getRow()][trap.getCol()] = CellType.TRAP;
    }

    public static Environment randomWorld(int height, int width, int wallCount) {
        int capacity = height * width - 3;
        if (wallCount < 0 || wallCount > capacity)
            throw new IllegalArgumentException("Количество стен должно быть от 0 до " + capacity);
        Position start = new Position(0, 0);
        Position goal = new Position(height - 1, width - 1);
        Position trap = new Position(height / 2, width - 1);
        if (trap.equals(goal) || trap.equals(start)) trap = new Position(height - 1, 0);
        List<Position> candidates = new ArrayList<>();
        for (int r = 0; r < height; r++) for (int c = 0; c < width; c++) {
            Position p = new Position(r, c);
            if (!p.equals(start) && !p.equals(goal) && !p.equals(trap)) candidates.add(p);
        }
        Collections.shuffle(candidates);
        Set<Position> walls = new HashSet<>(candidates.subList(0, wallCount));
        return new Environment(height, width, start, goal, trap, walls,
                -0.04, 1.0, -1.0, 0.8, 0.1);
    }

    public static Environment defaultWorld() { return randomWorld(3, 4, 0); }
    private void validate(Position p) {
        if (p.getRow() < 0 || p.getRow() >= height || p.getCol() < 0 || p.getCol() >= width)
            throw new IllegalArgumentException("Координата находится за пределами поля: " + p);
    }
    public Position move(Position from, Action direction) {
        int r = from.getRow() + direction.getDRow(), c = from.getCol() + direction.getDCol();
        if (r < 0 || r >= height || c < 0 || c >= width) return from;
        Position target = new Position(r, c);
        return getCell(target) == CellType.WALL ? from : target;
    }
    public Map<Position, Double> getTransitions(Position from, Action action) {
        Map<Position, Double> result = new LinkedHashMap<>();
        if (isTerminal(from)) { result.put(from, 1.0); return result; }
        add(result, move(from, action), intendedProbability);
        add(result, move(from, action.left()), sideProbability);
        add(result, move(from, action.right()), sideProbability);
        return result;
    }
    private void add(Map<Position, Double> map, Position p, double probability) { map.merge(p, probability, Double::sum); }
    public double getReward(Position p) {
        return switch (getCell(p)) {
            case GOAL -> goalReward;
            case TRAP -> trapReward;
            default -> normalReward;
        };
    }
    public boolean isTerminal(Position p) { return getCell(p) == CellType.GOAL || getCell(p) == CellType.TRAP; }
    public CellType getCell(Position p) { return cells[p.getRow()][p.getCol()]; }
    public int getHeight() { return height; }
    public int getWidth() { return width; }
    public Position getStart() { return start; }
    public Position getGoal() { return goal; }
    public Position getTrap() { return trap; }
    public double getIntendedProbability() { return intendedProbability; }
    public double getSideProbability() { return sideProbability; }
}
