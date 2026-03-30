package com.elevator.car;

import com.elevator.emergency.EmergencyEvent;
import com.elevator.emergency.EmergencyEventListener;
import com.elevator.emergency.EmergencyHandler;
import com.elevator.enums.ElevatorStatus;
import com.elevator.model.Door;
import com.elevator.panel.InsidePanel;

import java.util.ArrayList;
import java.util.List;

public abstract class ElevatorCar implements EmergencyEventListener {
    private int currentFloor;
    private ElevatorStatus status;
    private final double weightLimit;
    private final InsidePanel insidePanel;
    private final Door door;
    private final List<EmergencyHandler> emergencyHandlers;

    public ElevatorCar(int totalFloors, double weightLimit) {
        this.currentFloor = 1;
        this.status = ElevatorStatus.STATIONARY;
        this.weightLimit = weightLimit;
        this.insidePanel = new InsidePanel(totalFloors);
        this.door = new Door();
        this.emergencyHandlers = new ArrayList<>();
    }

    public abstract boolean canServiceFloor(int floor);

    public void moveToFloor(int targetFloor) {
        if (this.status == ElevatorStatus.UNDER_MAINTENANCE) {
            System.out.println("Car is under maintenance, cannot move.");
            return;
        }

        if (this.door.isOpen()) {
            this.door.close();
        }

        System.out.println("Car moving from floor " + this.currentFloor + " to floor " + targetFloor + ".");

        if (targetFloor > this.currentFloor) {
            this.status = ElevatorStatus.MOVING_UP;
        } else if (targetFloor < this.currentFloor) {
            this.status = ElevatorStatus.MOVING_DOWN;
        }

        this.currentFloor = targetFloor;
        this.status = ElevatorStatus.STATIONARY;

        System.out.println("Car arrived at floor " + targetFloor + ". Doors opening.");
        this.door.open();
    }

    @Override
    public void onEmergency(EmergencyEvent event) {
        this.status = ElevatorStatus.STATIONARY;
        System.out.println("Emergency received in elevator. Stopping and opening doors.");
        this.door.open();

        for (int i = 0; i < emergencyHandlers.size(); i++) {
            EmergencyHandler handler = emergencyHandlers.get(i);
            if (handler.canHandle(event)) {
                handler.handle(event);
            }
        }
    }

    @Override
    public void registerHandler(EmergencyHandler handler) {
        this.emergencyHandlers.add(handler);
    }

    public int getCurrentFloor() {
        return currentFloor;
    }

    public ElevatorStatus getStatus() {
        return status;
    }

    public void setStatus(ElevatorStatus status) {
        this.status = status;
    }

    public double getWeightLimit() {
        return weightLimit;
    }

    public InsidePanel getInsidePanel() {
        return insidePanel;
    }

    public Door getDoor() {
        return door;
    }
}
