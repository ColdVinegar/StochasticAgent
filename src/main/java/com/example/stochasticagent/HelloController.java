package com.example.stochasticagent;

import javafx.animation.AnimationTimer;
import javafx.fxml.FXML;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.Slider;
import javafx.scene.control.Spinner;
import javafx.scene.control.SpinnerValueFactory;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;

import java.util.List;

public class HelloController {
    @FXML private Canvas worldCanvas;
    @FXML private Canvas utilityCanvas;
    @FXML private Spinner<Double> gammaSpinner;
    @FXML private Spinner<Integer> rowsSpinner;
    @FXML private Spinner<Integer> columnsSpinner;
    @FXML private Spinner<Integer> wallsSpinner;
    @FXML private Slider speedSlider;
    @FXML private Label speedLabel;
    @FXML private Button playButton;

    private Environment env;
    private PolicyIteration solver;
    private Agent agent;
    private AnimationTimer playTimer;
    private long lastStepTime;
    private final int nodeSize = 80;
    private static final long BASE_INTERVAL_NANOS = 700_000_000L;

    @FXML
    private void initialize() {
        gammaSpinner.setValueFactory(new SpinnerValueFactory.DoubleSpinnerValueFactory(
                0.50, 0.999, 0.90, 0.01));
        gammaSpinner.setEditable(true);
        rowsSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(2, 20, 3));
        columnsSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(2, 20, 4));
        wallsSpinner.setValueFactory(new SpinnerValueFactory.IntegerSpinnerValueFactory(0, 397, 0));
        rowsSpinner.setEditable(true);
        columnsSpinner.setEditable(true);
        wallsSpinner.setEditable(true);
        rowsSpinner.valueProperty().addListener((obs, oldValue, newValue) -> updateWallLimit());
        columnsSpinner.valueProperty().addListener((obs, oldValue, newValue) -> updateWallLimit());
        speedSlider.valueProperty().addListener((obs, oldValue, newValue) ->
                speedLabel.setText(String.format("%.1fx", newValue.doubleValue())));
        createAnimationTimer();
        generateWorld();
    }

    private void createAnimationTimer() {
        playTimer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                double speed = speedSlider.getValue();
                long interval = (long) (BASE_INTERVAL_NANOS / speed);
                if (lastStepTime == 0 || now - lastStepTime >= interval) {
                    lastStepTime = now;
                    performStep();
                }
            }
        };
    }

    @FXML
    private void onGenerateClicked() {
        pauseSimulation();
        generateWorld();
    }

    @FXML
    private void onPlayClicked() {
        if (agent.isFinished()) resetAgent();
        if (playButton.getText().equals("⏸")) {
            pauseSimulation();
        } else {
            lastStepTime = 0;
            playButton.setText("⏸");
            playTimer.start();
        }
    }

    @FXML
    private void onStepClicked() {
        pauseSimulation();
        performStep();
    }

    @FXML
    private void onResetClicked() {
        pauseSimulation();
        resetAgent();
    }

    private void generateWorld() {
        int rows = rowsSpinner.getValue();
        int columns = columnsSpinner.getValue();
        int maxWalls = rows * columns - 3;
        int walls = Math.min(wallsSpinner.getValue(), maxWalls);
        wallsSpinner.getValueFactory().setValue(walls);
        env = Environment.randomWorld(rows, columns, walls);
        double canvasWidth = columns * nodeSize;
        double canvasHeight = rows * nodeSize;
        worldCanvas.setWidth(canvasWidth);
        utilityCanvas.setWidth(canvasWidth);
        worldCanvas.setHeight(canvasHeight);
        utilityCanvas.setHeight(canvasHeight);
        solver = new PolicyIteration(env, gammaSpinner.getValue());
        solver.solve();
        resetAgent();
    }

    private void updateWallLimit() {
        if (wallsSpinner == null || rowsSpinner.getValueFactory() == null || columnsSpinner.getValueFactory() == null) return;
        int maxWalls = rowsSpinner.getValue() * columnsSpinner.getValue() - 3;
        wallsSpinner.getValueFactory().setValue(Math.min(wallsSpinner.getValue(), maxWalls));
        ((SpinnerValueFactory.IntegerSpinnerValueFactory) wallsSpinner.getValueFactory()).setMax(maxWalls);
    }

    private void resetAgent() {
        agent = new Agent(env.getStart());
        render();
    }

    private void performStep() {
        if (agent.isFinished()) {
            pauseSimulation();
            return;
        }
        agent.move(env, solver);
        render();
        if (agent.isFinished()) pauseSimulation();
    }

    private void pauseSimulation() {
        if (playTimer != null) playTimer.stop();
        if (playButton != null) playButton.setText("▶");
        lastStepTime = 0;
    }

    private void render() {
        renderWorld();
        renderUtilities();
    }

    private void renderWorld() {
        GraphicsContext gc = worldCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, worldCanvas.getWidth(), worldCanvas.getHeight());

        for (int r = 0; r < env.getHeight(); r++) {
            for (int c = 0; c < env.getWidth(); c++) {
                Position p = new Position(r, c);
                double x = c * nodeSize;
                double y = r * nodeSize;
                CellType type = env.getCell(p);
                if (type == CellType.WALL) {
                    gc.setFill(Color.web("#42484d"));
                    gc.fillRect(x + 1, y + 1, nodeSize - 2, nodeSize - 2);
                } else if (type == CellType.GOAL) {
                    gc.setFill(Color.web("#d9eadb"));
                    gc.fillRect(x + 1, y + 1, nodeSize - 2, nodeSize - 2);
                    gc.setFill(Color.web("#287a43"));
                    gc.setFont(Font.font("Arial", 23));
                    gc.fillText("+1", x + 25, y + 46);
                } else if (type == CellType.TRAP) {
                    gc.setFill(Color.web("#ead7d7"));
                    gc.fillRect(x + 1, y + 1, nodeSize - 2, nodeSize - 2);
                    gc.setFill(Color.web("#a33a3a"));
                    gc.setFont(Font.font("Arial", 23));
                    gc.fillText("−1", x + 25, y + 46);
                } else {
                    gc.setFill(Color.web("#fafafa"));
                    gc.fillRect(x + 1, y + 1, nodeSize - 2, nodeSize - 2);
                }
            }
        }

        List<Position> path = agent.getPath();
        gc.setStroke(Color.web("#6b91b8"));
        gc.setLineWidth(3);
        for (int i = 1; i < path.size(); i++) {
            Position from = path.get(i - 1);
            Position to = path.get(i);
            gc.strokeLine(from.getCol() * nodeSize + nodeSize / 2.0,
                    from.getRow() * nodeSize + nodeSize / 2.0,
                    to.getCol() * nodeSize + nodeSize / 2.0,
                    to.getRow() * nodeSize + nodeSize / 2.0);
        }

        Position current = agent.getPosition();
        double ax = current.getCol() * nodeSize;
        double ay = current.getRow() * nodeSize;
        gc.setFill(Color.web("#354f6b"));
        gc.fillOval(ax + 24, ay + 24, 32, 32);
        gc.setFill(Color.WHITE);
        gc.setFont(Font.font("Arial", 15));
        gc.fillText("A", ax + 35, ay + 45);
        drawGrid(gc);
    }

    private void renderUtilities() {
        GraphicsContext gc = utilityCanvas.getGraphicsContext2D();
        gc.clearRect(0, 0, utilityCanvas.getWidth(), utilityCanvas.getHeight());

        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (double value : solver.getUtilities().values()) {
            min = Math.min(min, value);
            max = Math.max(max, value);
        }

        for (int r = 0; r < env.getHeight(); r++) {
            for (int c = 0; c < env.getWidth(); c++) {
                Position p = new Position(r, c);
                double x = c * nodeSize;
                double y = r * nodeSize;
                double value = solver.getUtility(p);
                CellType type = env.getCell(p);

                if (type == CellType.WALL) {
                    gc.setFill(Color.web("#42484d"));
                } else if (type == CellType.GOAL) {
                    gc.setFill(Color.web("#438b59"));
                } else if (type == CellType.TRAP) {
                    gc.setFill(Color.web("#a94a4a"));
                } else {
                    double t = max == min ? 0.5 : (value - min) / (max - min);
                    gc.setFill(Color.color(0.94 - 0.34 * t, 0.95 - 0.20 * t, 0.96 - 0.37 * t));
                }
                gc.fillRect(x + 1, y + 1, nodeSize - 2, nodeSize - 2);

                gc.setFill(type == CellType.NORMAL ? Color.web("#28323b") : Color.WHITE);
                gc.setFont(Font.font("Arial", 14));
                if (type == CellType.WALL) gc.fillText("×", x + 32, y + 48);
                else gc.fillText(String.format("%.2f", value), x + 18, y + 51);

                Action action = solver.getAction(p);
                if (action != null) {
                    gc.setFont(Font.font("Arial", 21));
                    gc.fillText(action.getSymbol(), x + 31, y + 25);
                }
            }
        }
        drawGrid(gc);
    }

    private void drawGrid(GraphicsContext gc) {
        gc.setStroke(Color.web("#555b60"));
        gc.setLineWidth(1);
        for (int r = 0; r <= env.getHeight(); r++) {
            gc.strokeLine(0, r * nodeSize, env.getWidth() * nodeSize, r * nodeSize);
        }
        for (int c = 0; c <= env.getWidth(); c++) {
            gc.strokeLine(c * nodeSize, 0, c * nodeSize, env.getHeight() * nodeSize);
        }
    }
}
