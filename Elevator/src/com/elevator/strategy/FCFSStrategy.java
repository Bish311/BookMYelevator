package com.elevator.strategy;

import com.elevator.car.ElevatorCar;
import com.elevator.enums.ElevatorStatus;
import com.elevator.exception.NoCarAvailableException;
import com.elevator.model.Request;

import java.util.List;

public class FCFSStrategy implements ElevatorStrategy {
    @Override
    public ElevatorCar dispatch(Request request, List<ElevatorCar> cars) {
        for (int i = 0; i < cars.size(); i++) {
            ElevatorCar car = cars.get(i);
            if (car.getStatus() == ElevatorStatus.STATIONARY) {
                return car;
            }
        }
        throw new NoCarAvailableException("No stationary car available for dispatch.");
    }

    @Override
    public boolean shouldStopAt(int floor, ElevatorCar car) {
        return false;
    }
}
