package com.elevator.car;

public class StandardElevatorCar extends ElevatorCar {
    private final int totalFloors;

    public StandardElevatorCar(int totalFloors, double weightLimit) {
        super(totalFloors, weightLimit);
        this.totalFloors = totalFloors;
    }

    @Override
    public boolean canServiceFloor(int floor) {
        return floor >= 1 && floor <= this.totalFloors;
    }
}
