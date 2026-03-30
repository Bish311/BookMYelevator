package com.elevator;

import com.elevator.car.ElevatorCar;
import com.elevator.car.StandardElevatorCar;
import com.elevator.emergency.BasicEmergencyHandler;
import com.elevator.emergency.EmergencyEvent;
import com.elevator.enums.Direction;
import com.elevator.exception.InvalidFloorException;
import com.elevator.model.Request;
import com.elevator.panel.OutsidePanel;
import com.elevator.strategy.ElevatorStrategy;

import java.util.ArrayList;
import java.util.List;

public class ElevatorSystem {
    private static ElevatorSystem instance;
    private final List<ElevatorCar> cars;
    private final List<OutsidePanel> outsidePanels;
    private ElevatorStrategy strategy;
    private final int totalFloors;

    private ElevatorSystem(int totalFloors, int numberOfCars, ElevatorStrategy strategy) {
        this.totalFloors = totalFloors;
        this.strategy = strategy;
        this.cars = new ArrayList<>();
        this.outsidePanels = new ArrayList<>();

        for (int i = 0; i < numberOfCars; i++) {
            ElevatorCar car = new StandardElevatorCar(totalFloors, 500.0);
            car.registerHandler(new BasicEmergencyHandler());
            this.cars.add(car);
        }

        for (int i = 1; i <= totalFloors; i++) {
            this.outsidePanels.add(new OutsidePanel(i));
        }
    }

    public static void initialise(int totalFloors, int numberOfCars, ElevatorStrategy strategy) {
        if (instance == null) {
            instance = new ElevatorSystem(totalFloors, numberOfCars, strategy);
        }
    }

    public static ElevatorSystem getInstance() {
        if (instance == null) {
            throw new IllegalStateException("ElevatorSystem has not been initialised yet.");
        }
        return instance;
    }

    public void setStrategy(ElevatorStrategy strategy) {
        this.strategy = strategy;
    }

    public void handleOutsideRequest(int floor, Direction direction) {
        OutsidePanel panel = getOutsidePanelForFloor(floor);
        if (panel == null) {
            throw new InvalidFloorException("Floor " + floor + " does not exist in this building.");
        }

        Request request;
        if (direction == Direction.UP) {
            request = panel.pressUp();
        } else {
            request = panel.pressDown();
        }

        ElevatorCar assignedCar = strategy.dispatch(request, cars);
        System.out.println("Car assigned to floor " + floor + " request.");
        assignedCar.moveToFloor(floor);
    }

    public void handleInsideRequest(ElevatorCar car, int targetFloor) {
        if (targetFloor < 1 || targetFloor > totalFloors) {
            throw new InvalidFloorException("Floor " + targetFloor + " does not exist in this building.");
        }
        car.getInsidePanel().pressFloor(targetFloor);
        System.out.println("Inside request: car moving to floor " + targetFloor + ".");
        car.moveToFloor(targetFloor);
    }

    public void triggerEmergency(EmergencyEvent event) {
        System.out.println("SYSTEM: Emergency triggered — " + event.getDescription());
        for (int i = 0; i < cars.size(); i++) {
            cars.get(i).onEmergency(event);
        }
    }

    public ElevatorCar getCarAtIndex(int index) {
        if (index >= 0 && index < cars.size()) {
            return cars.get(index);
        }
        return null;
    }

    public OutsidePanel getOutsidePanelForFloor(int floor) {
        for (int i = 0; i < outsidePanels.size(); i++) {
            OutsidePanel panel = outsidePanels.get(i);
            if (panel.getFloor() == floor) {
                return panel;
            }
        }
        return null;
    }
}
