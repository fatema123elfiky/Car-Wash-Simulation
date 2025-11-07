package org.example.hellofx;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.stage.Stage;
import javafx.animation.*;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

// ============ Core Classes ============
class Semaphore {
    protected int count;

    protected Semaphore() {
        count = 0;
    }

    public Semaphore(int count) {
        if (count < 0) throw new IllegalArgumentException();
        this.count = count;
    }

    public synchronized void P() {
        count--;
        if (count < 0) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public synchronized void V() {
        count++;
        if (count <= 0)
            notify();
    }

    public synchronized int getCount() {
        return count;
    }
}

class ServiceStation {
    ArrayList<Car> waitingQueue;
    Semaphore mutex, empty, full, pumps;
    public final int totalCars;
    public AtomicInteger carsServicedCount;

    ServiceStation(int pumpsNumber, int queueSize, int totalCars) {
        waitingQueue = new ArrayList<>(queueSize);
        mutex = new Semaphore(1);
        full = new Semaphore(0);
        empty = new Semaphore(queueSize);
        pumps = new Semaphore(pumpsNumber);
        this.totalCars = totalCars;
        this.carsServicedCount = new AtomicInteger(0);
    }
}

class Car implements Runnable {
    private String id;
    private ServiceStation station;

    Car(String id, ServiceStation station) {
        this.id = id;
        this.station = station;
    }

    @Override
    public void run() {
        Main.log(id + " arrived");
        Main.showCarArrival(id);

        station.empty.P();
        station.mutex.P();

        station.waitingQueue.add(this);
        Main.log(id + " entered the queue (waiting area size = " + station.waitingQueue.size() + ")");
        Main.updateQueue(new ArrayList<>(station.waitingQueue));

        station.mutex.V();
        station.full.V();
    }

    public String getId() {
        return id;
    }
}

class Pump implements Runnable {
    private int id;
    private ServiceStation station;
    private Random rand;

    public Pump(int id, ServiceStation station) {
        this.id = id;
        this.station = station;
        this.rand = new Random();
    }

    @Override
    public void run() {
        while (station.carsServicedCount.get() < station.totalCars) {
            Car c;
            try {
                station.full.P();
                station.mutex.P();
                if (station.waitingQueue.isEmpty()) {
                    station.mutex.V();
                    continue;
                }
                c = station.waitingQueue.remove(0);
                Main.updateQueue(new ArrayList<>(station.waitingQueue));
                station.mutex.V();
                station.empty.V();

                if (c == null) {
                    continue;
                }

                Main.log("Pump " + id + ": " + c.getId() + " Occupied");
                Main.updatePumpStatus(id, c.getId(), "OCCUPIED");

                station.pumps.P();
                Main.log("Pump " + id + ": " + c.getId() + " login");
                Main.log("Pump " + id + ": " + c.getId() + " begins service at Bay " + id);
                Main.updatePumpStatus(id, c.getId(), "SERVICING");

                Thread.sleep(1500 + rand.nextInt(1000));

                Main.log("Pump " + id + ": " + c.getId() + " finishes service");
                station.pumps.V();
                Main.log("Pump " + id + ": Bay " + id + " is free");
                Main.updatePumpStatus(id, "", "FREE");

                station.carsServicedCount.incrementAndGet();

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
}

// ============ JavaFX GUI ============
public class Main extends Application {
    private static TextArea logArea;
    private static VBox queueBox;
    private static Map<Integer, PumpBayView> pumpViews = new ConcurrentHashMap<>();
    private static HBox arrivalArea;

    private TextField waitingCapacityField;
    private TextField numBaysField;
    private TextField totalCarsField;
    private TextField carNamesField;
    private TextField arrivalDelayField;
    private Button startButton;
    private VBox setupPanel;
    private static VBox simulationPanel;

    public static void main(String[] args) {
        launch(args);
    }

    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("Car Wash Simulation - Producer-Consumer");

        BorderPane root = new BorderPane();
        root.setStyle("-fx-background-color: #1e1e1e;");

        // Setup Panel
        setupPanel = createSetupPanel();

        // Simulation Panel
        simulationPanel = createSimulationPanel();
        simulationPanel.setVisible(false);

        root.setCenter(setupPanel);

        Scene scene = new Scene(root, 1400, 800);
        primaryStage.setScene(scene);
        primaryStage.show();
    }

    private VBox createSetupPanel() {
        VBox panel = new VBox(20);
        panel.setAlignment(Pos.CENTER);
        panel.setPadding(new Insets(50));
        panel.setStyle("-fx-background-color: #1e1e1e;");

        Label title = new Label("🚗 Car Wash Simulation Setup");
        title.setFont(Font.font("Arial", FontWeight.BOLD, 32));
        title.setTextFill(Color.web("#00d4ff"));

        GridPane grid = new GridPane();
        grid.setHgap(15);
        grid.setVgap(15);
        grid.setAlignment(Pos.CENTER);

        Label l1 = new Label("Waiting Area Capacity (1-10):");
        l1.setTextFill(Color.WHITE);
        waitingCapacityField = new TextField("5");
        waitingCapacityField.setMaxWidth(300);

        Label l2 = new Label("Number of Service Bays:");
        l2.setTextFill(Color.WHITE);
        numBaysField = new TextField("3");
        numBaysField.setMaxWidth(300);

        Label l3 = new Label("Car Names (comma-separated):");
        l3.setTextFill(Color.WHITE);
        carNamesField = new TextField("C1,C2,C3,C4,C5,C6,C7,C8,C9,C10");
        carNamesField.setMaxWidth(300);

        Label l4 = new Label("Arrival Delay (ms):");
        l4.setTextFill(Color.WHITE);
        arrivalDelayField = new TextField("300");
        arrivalDelayField.setMaxWidth(300);

        grid.add(l1, 0, 0);
        grid.add(waitingCapacityField, 1, 0);
        grid.add(l2, 0, 1);
        grid.add(numBaysField, 1, 1);
        grid.add(l3, 0, 2);
        grid.add(carNamesField, 1, 2);
        grid.add(l4, 0, 3);
        grid.add(arrivalDelayField, 1, 3);

        startButton = new Button("Start Simulation");
        startButton.setStyle("-fx-background-color: #00d4ff; -fx-text-fill: black; -fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 10 30;");
        startButton.setOnAction(e -> startSimulation());

        panel.getChildren().addAll(title, grid, startButton);
        return panel;
    }

    private VBox createSimulationPanel() {
        VBox panel = new VBox(15);
        panel.setPadding(new Insets(15));
        panel.setStyle("-fx-background-color: #1e1e1e;");

        // Header
        Label header = new Label("🚗 Car Wash Station - Live Simulation");
        header.setFont(Font.font("Arial", FontWeight.BOLD, 26));
        header.setTextFill(Color.web("#00d4ff"));
        header.setAlignment(Pos.CENTER);
        header.setMaxWidth(Double.MAX_VALUE);

        // Main content area
        HBox mainContent = new HBox(15);
        mainContent.setPadding(new Insets(10));

        // Left side: Pumps and Queue
        VBox leftSide = new VBox(20);
        leftSide.setPrefWidth(800);

        // Arrival Area
        Label arrivalLabel = new Label("🚙 Arriving Cars");
        arrivalLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        arrivalLabel.setTextFill(Color.web("#ffcc00"));

        arrivalArea = new HBox(10);
        arrivalArea.setAlignment(Pos.CENTER_LEFT);
        arrivalArea.setPrefHeight(60);
        arrivalArea.setStyle("-fx-background-color: #2d2d2d; -fx-background-radius: 10; -fx-padding: 10;");

        // Service Bays Area
        Label pumpsLabel = new Label("⛽ Service Bays");
        pumpsLabel.setFont(Font.font("Arial", FontWeight.BOLD, 18));
        pumpsLabel.setTextFill(Color.web("#00ff88"));

        HBox pumpsContainer = new HBox(15);
        pumpsContainer.setAlignment(Pos.CENTER);
        pumpsContainer.setStyle("-fx-padding: 10;");
        pumpsContainer.setId("pumpsContainer");

        // Waiting Queue Area
        Label queueLabel = new Label("⏳ Waiting Queue");
        queueLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        queueLabel.setTextFill(Color.web("#ff9900"));

        queueBox = new VBox(10);
        queueBox.setAlignment(Pos.TOP_CENTER);
        queueBox.setStyle("-fx-background-color: #2d2d2d; -fx-background-radius: 10; -fx-padding: 15;");
        queueBox.setPrefHeight(150);

        ScrollPane queueScroll = new ScrollPane(queueBox);
        queueScroll.setFitToWidth(true);
        queueScroll.setStyle("-fx-background: #2d2d2d; -fx-background-color: transparent;");
        queueScroll.setPrefHeight(150);

        leftSide.getChildren().addAll(arrivalLabel, arrivalArea, pumpsLabel, pumpsContainer, queueLabel, queueScroll);

        // Right side: Log
        VBox rightSide = new VBox(10);
        rightSide.setPrefWidth(550);

        Label logLabel = new Label("📋 Activity Log");
        logLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
        logLabel.setTextFill(Color.web("#ff66ff"));

        Button resetButton = new Button("🔄 New Simulation");
        resetButton.setStyle("-fx-background-color: #00d4ff; -fx-text-fill: black; -fx-font-size: 14px; -fx-font-weight: bold; -fx-padding: 8 20;");
        resetButton.setVisible(false);
        resetButton.setOnAction(e -> resetToSetup());
        resetButton.setId("resetButton");

        logArea = new TextArea();
        logArea.setEditable(false);
        logArea.setWrapText(true);
        logArea.setStyle("-fx-control-inner-background: #1a1a1a; -fx-text-fill: #00ff00; -fx-font-family: 'Courier New'; -fx-font-size: 12px;");
        logArea.setPrefHeight(650);

        rightSide.getChildren().addAll(logLabel, resetButton, logArea);

        mainContent.getChildren().addAll(leftSide, rightSide);

        panel.getChildren().addAll(header, mainContent);
        return panel;
    }

    private void startSimulation() {
        try {
            int waitingCapacity = Integer.parseInt(waitingCapacityField.getText());
            int numBays = Integer.parseInt(numBaysField.getText());
            String carNamesInput = carNamesField.getText().trim();
            int arrivalDelay = Integer.parseInt(arrivalDelayField.getText());

            if (waitingCapacity < 1 || waitingCapacity > 10) {
                showAlert("Waiting capacity must be between 1 and 10");
                return;
            }
            if (numBays < 1) {
                showAlert("Number of bays must be at least 1");
                return;
            }
            if (carNamesInput.isEmpty()) {
                showAlert("Please enter car names");
                return;
            }

            String[] carNames = carNamesInput.split(",");
            for (int i = 0; i < carNames.length; i++) {
                carNames[i] = carNames[i].trim();
            }

            if (carNames.length < 1) {
                showAlert("Please enter at least one car name");
                return;
            }

            // Switch to simulation view
            setupPanel.setVisible(false);
            simulationPanel.setVisible(true);
            ((BorderPane) setupPanel.getParent()).setCenter(simulationPanel);

            // Initialize pump views
            HBox pumpsContainer = (HBox) simulationPanel.lookup("#pumpsContainer");
            pumpsContainer.getChildren().clear();
            pumpViews.clear();

            for (int i = 1; i <= numBays; i++) {
                PumpBayView pv = new PumpBayView(i);
                pumpViews.put(i, pv);
                pumpsContainer.getChildren().add(pv.getView());
            }

            // Clear log and queue
            logArea.clear();
            queueBox.getChildren().clear();
            arrivalArea.getChildren().clear();

            // Start simulation in background thread
            new Thread(() -> runSimulation(waitingCapacity, numBays, carNames, arrivalDelay)).start();

        } catch (NumberFormatException e) {
            showAlert("Please enter valid numbers");
        }
    }

    private void runSimulation(int waitingCapacity, int numBays, String[] carNames, int arrivalDelay) {
        try {
            int numCars = carNames.length;
            ServiceStation station = new ServiceStation(numBays, waitingCapacity, numCars);

            Thread[] pumpThreads = new Thread[numBays];
            Thread[] carThreads = new Thread[numCars];

            // Start pump threads
            for (int i = 0; i < numBays; i++) {
                pumpThreads[i] = new Thread(new Pump(i + 1, station));
                pumpThreads[i].start();
            }

            // Start car threads with delays
            for (int i = 0; i < numCars; i++) {
                carThreads[i] = new Thread(new Car(carNames[i], station));
                carThreads[i].start();
                Thread.sleep(arrivalDelay);
            }

            // Wait for all cars to be serviced
            while (station.carsServicedCount.get() < station.totalCars) {
                Thread.sleep(100);
            }

            // Allow pumps to finish
            Thread.sleep(500);

            log("All cars processed; simulation ends");
            simulationComplete();

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void showAlert(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Input Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void log(String message) {
        Platform.runLater(() -> {
            if (logArea != null) {
                logArea.appendText(message + "\n");
            }
            System.out.println(message);
        });
    }

    public static void updateQueue(List<Car> queue) {
        Platform.runLater(() -> {
            if (queueBox != null) {
                queueBox.getChildren().clear();
                if (queue.isEmpty()) {
                    Label empty = new Label("Queue is empty");
                    empty.setTextFill(Color.GRAY);
                    empty.setFont(Font.font("Arial", 14));
                    queueBox.getChildren().add(empty);
                } else {
                    HBox queueRow = new HBox(10);
                    queueRow.setAlignment(Pos.CENTER);
                    for (Car car : queue) {
                        queueRow.getChildren().add(createCarIcon(car.getId(), Color.ORANGE));
                    }
                    queueBox.getChildren().add(queueRow);
                }
            }
        });
    }

    public static void showCarArrival(String carId) {
        Platform.runLater(() -> {
            if (arrivalArea != null) {
                VBox carIcon = createCarIcon(carId, Color.YELLOW);
                arrivalArea.getChildren().add(carIcon);

                // Fade out after 1 second
                PauseTransition pause = new PauseTransition(Duration.seconds(1));
                pause.setOnFinished(e -> {
                    FadeTransition ft = new FadeTransition(Duration.seconds(0.5), carIcon);
                    ft.setFromValue(1.0);
                    ft.setToValue(0.0);
                    ft.setOnFinished(ev -> arrivalArea.getChildren().remove(carIcon));
                    ft.play();
                });
                pause.play();
            }
        });
    }

    public static void updatePumpStatus(int pumpId, String carId, String status) {
        Platform.runLater(() -> {
            PumpBayView pv = pumpViews.get(pumpId);
            if (pv != null) {
                pv.updateStatus(carId, status);
            }
        });
    }

    public static void simulationComplete() {
        Platform.runLater(() -> {
            // Show reset button
            Button resetButton = (Button) simulationPanel.lookup("#resetButton");
            if (resetButton != null) {
                resetButton.setVisible(true);
            }

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("Simulation Complete");
            alert.setHeaderText("All cars have been serviced!");
            alert.setContentText("The simulation has finished successfully.\nClick 'New Simulation' to run another simulation.");
            alert.showAndWait();
        });
    }

    private void resetToSetup() {
        // Clear simulation panel
        logArea.clear();
        queueBox.getChildren().clear();
        arrivalArea.getChildren().clear();
        pumpViews.clear();

        HBox pumpsContainer = (HBox) simulationPanel.lookup("#pumpsContainer");
        if (pumpsContainer != null) {
            pumpsContainer.getChildren().clear();
        }

        // Hide reset button
        Button resetButton = (Button) simulationPanel.lookup("#resetButton");
        if (resetButton != null) {
            resetButton.setVisible(false);
        }

        // Switch back to setup panel
        simulationPanel.setVisible(false);
        setupPanel.setVisible(true);
        ((BorderPane) simulationPanel.getParent()).setCenter(setupPanel);
    }

    private static VBox createCarIcon(String carId, Color color) {
        VBox car = new VBox(2);
        car.setAlignment(Pos.CENTER);

        // Car body
        Rectangle body = new Rectangle(40, 25);
        body.setFill(color);
        body.setArcWidth(5);
        body.setArcHeight(5);
        body.setStroke(Color.BLACK);
        body.setStrokeWidth(2);

        // Wheels
        HBox wheels = new HBox(20);
        wheels.setAlignment(Pos.CENTER);
        Circle wheel1 = new Circle(5, Color.BLACK);
        Circle wheel2 = new Circle(5, Color.BLACK);
        wheels.getChildren().addAll(wheel1, wheel2);

        Label label = new Label(carId);
        label.setTextFill(Color.WHITE);
        label.setFont(Font.font("Arial", FontWeight.BOLD, 11));

        car.getChildren().addAll(body, wheels, label);
        return car;
    }

    static class PumpBayView {
        private final int pumpId;
        private final VBox container;
        private final Rectangle bay;
        private final Label statusLabel;
        private final Label carLabel;
        private VBox currentCar;
        private ScaleTransition animation;

        public PumpBayView(int pumpId) {
            this.pumpId = pumpId;
            container = new VBox(10);
            container.setAlignment(Pos.CENTER);
            container.setPrefWidth(150);
            container.setPrefHeight(220);
            container.setStyle("-fx-background-color: #2d2d2d; -fx-background-radius: 10; -fx-padding: 15;");

            Label bayLabel = new Label("Bay " + pumpId);
            bayLabel.setFont(Font.font("Arial", FontWeight.BOLD, 16));
            bayLabel.setTextFill(Color.WHITE);

            bay = new Rectangle(120, 120);
            bay.setFill(Color.web("#4a4a4a"));
            bay.setArcWidth(10);
            bay.setArcHeight(10);
            bay.setStroke(Color.web("#00ff88"));
            bay.setStrokeWidth(3);

            StackPane bayStack = new StackPane();
            bayStack.getChildren().add(bay);

            carLabel = new Label("");
            carLabel.setTextFill(Color.WHITE);
            carLabel.setFont(Font.font("Arial", FontWeight.BOLD, 14));

            statusLabel = new Label("FREE");
            statusLabel.setTextFill(Color.web("#00ff88"));
            statusLabel.setFont(Font.font("Arial", FontWeight.BOLD, 13));

            container.getChildren().addAll(bayLabel, bayStack, carLabel, statusLabel);

            bayStack.setId("bayStack");
        }

        public void updateStatus(String carId, String status) {
            StackPane bayStack = (StackPane) container.lookup("#bayStack");

            switch (status) {
                case "FREE":
                    bay.setFill(Color.web("#4a4a4a"));
                    bay.setStroke(Color.web("#00ff88"));
                    statusLabel.setText("FREE");
                    statusLabel.setTextFill(Color.web("#00ff88"));
                    carLabel.setText("");
                    if (currentCar != null && bayStack != null) {
                        if (animation != null) {
                            animation.stop();
                        }
                        bayStack.getChildren().remove(currentCar);
                        currentCar = null;
                    }
                    break;

                case "OCCUPIED":
                    bay.setFill(Color.web("#ff9900"));
                    bay.setStroke(Color.web("#ffcc00"));
                    statusLabel.setText("OCCUPIED");
                    statusLabel.setTextFill(Color.web("#ff9900"));
                    carLabel.setText(carId);
                    break;

                case "SERVICING":
                    bay.setFill(Color.web("#ff3366"));
                    bay.setStroke(Color.web("#ff0066"));
                    statusLabel.setText("SERVICING");
                    statusLabel.setTextFill(Color.web("#ff3366"));
                    carLabel.setText(carId);

                    // Add animated car to bay
                    if (bayStack != null) {
                        currentCar = createCarIcon(carId, Color.CYAN);
                        bayStack.getChildren().add(currentCar);

                        // Pulse animation
                        animation = new ScaleTransition(Duration.seconds(0.5), currentCar);
                        animation.setFromX(0.8);
                        animation.setFromY(0.8);
                        animation.setToX(1.0);
                        animation.setToY(1.0);
                        animation.setCycleCount(Timeline.INDEFINITE);
                        animation.setAutoReverse(true);
                        animation.play();
                    }
                    break;
            }
        }

        public VBox getView() {
            return container;
        }
    }
}