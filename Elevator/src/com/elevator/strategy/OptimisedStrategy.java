package com.elevator.strategy;

import com.elevator.car.ElevatorCar;
import com.elevator.enums.ElevatorStatus;
import com.elevator.exception.NoCarAvailableException;
import com.elevator.model.Request;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class OptimisedStrategy implements ElevatorStrategy {
    private final Map<ElevatorCar, Integer> carDestinations;

    public OptimisedStrategy() {
        this.carDestinations = new HashMap<>();
    }

    @Override
    public ElevatorCar dispatch(Request request, List<ElevatorCar> cars) {
        ElevatorCar bestCar = null;
        int minDistance = Integer.MAX_VALUE;

        for (int i = 0; i < cars.size(); i++) {
            ElevatorCar car = cars.get(i);
            if (car.getStatus() == ElevatorStatus.STATIONARY) {
                int distance = Math.abs(car.getCurrentFloor() - request.getOriginFloor());
                if (distance < minDistance) {
                    minDistance = distance;
                    bestCar = car;
                }
            }
        }

        if (bestCar == null) {
            for (int i = 0; i < cars.size(); i++) {
                ElevatorCar car = cars.get(i);
                if (car.getStatus() != ElevatorStatus.UNDER_MAINTENANCE) {
                    bestCar = car;
                    break;
                }
            }
        }

        if (bestCar == null) {
            throw new NoCarAvailableException("No car available for dispatch.");
        }

        carDestinations.put(bestCar, request.getOriginFloor());
        return bestCar;
    }

    @Override
    public boolean shouldStopAt(int floor, ElevatorCar car) {
        Integer destination = carDestinations.get(car);
        if (destination == null) {
            return false;
        }

        if (car.getStatus() == ElevatorStatus.MOVING_UP) {
            return floor > car.getCurrentFloor() && floor < destination;
        } 
        
        if (car.getStatus() == ElevatorStatus.MOVING_DOWN) {
            return floor < car.getCurrentFloor() && floor > destination;
        }

        return false;
    }
}
