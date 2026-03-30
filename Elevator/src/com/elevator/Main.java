package com.elevator;

import com.elevator.car.ElevatorCar;
import com.elevator.enums.Direction;
import com.elevator.exception.InvalidFloorException;
import com.elevator.strategy.FCFSStrategy;
import com.elevator.strategy.OptimisedStrategy;

public class Main {
    public static void main(String[] args) {
        System.out.println("========================================");
        System.out.println("  Elevator System — LLD Demo");
        System.out.println("========================================");
        System.out.println();

        System.out.println("--- Step 1: Setup ---");
        ElevatorSystem.initialise(10, 3, new FCFSStrategy());
        System.out.println("System initialised: 10 floors, 3 cars, FCFS strategy.");
        System.out.println();

        System.out.println("--- Step 2: Outside Request ---");
        ElevatorSystem system = ElevatorSystem.getInstance();
        system.handleOutsideRequest(3, Direction.UP);
        System.out.println();

        System.out.println("--- Step 3: Inside Request ---");
        ElevatorCar car1 = system.getCarAtIndex(0);
        system.handleInsideRequest(car1, 7);
        System.out.println();

        System.out.println("--- Step 4: Outside Request (Different Car) ---");
        system.handleOutsideRequest(1, Direction.UP);
        System.out.println();

        System.out.println("--- Step 5: Emergency ---");
        ElevatorCar car2 = system.getCarAtIndex(1);
        car2.getInsidePanel().pressAlarm();
        System.out.println();

        System.out.println("--- Step 6: Invalid Floor ---");
        try {
            system.handleOutsideRequest(99, Direction.UP);
        } catch (InvalidFloorException e) {
            System.out.println("Caught: " + e.getMessage());
        }
        System.out.println();

        System.out.println("--- Step 7: Strategy Swap ---");
        system.setStrategy(new OptimisedStrategy());
        try {
            system.handleOutsideRequest(2, Direction.UP);
        } catch (Exception e) {
            System.out.println(e.getMessage());
        }
        System.out.println();

        System.out.println("--- Step 8: Final Status ---");
        for (int i = 0; i < 3; i++) {
            ElevatorCar c = system.getCarAtIndex(i);
            System.out.println("Car " + (i + 1) + ": Floor " + c.getCurrentFloor() + ", " + c.getStatus());
        }
        System.out.println();

        System.out.println("========================================");
        System.out.println("  Demo complete.");
        System.out.println("========================================");
    }
}
