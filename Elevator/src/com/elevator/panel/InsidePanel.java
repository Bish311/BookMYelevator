package com.elevator.panel;

import com.elevator.button.AlarmButton;
import com.elevator.button.CloseButton;
import com.elevator.button.FloorButton;
import com.elevator.button.OpenButton;
import com.elevator.exception.InvalidFloorException;

import java.util.ArrayList;
import java.util.List;

public class InsidePanel {
    private final List<FloorButton> floorButtons;
    private final AlarmButton alarmButton;
    private final OpenButton openButton;
    private final CloseButton closeButton;
    private final int totalFloors;

    public InsidePanel(int totalFloors) {
        this.totalFloors = totalFloors;
        this.floorButtons = new ArrayList<>();
        for (int i = 1; i <= totalFloors; i++) {
            this.floorButtons.add(new FloorButton(i));
        }
        this.alarmButton = new AlarmButton();
        this.openButton = new OpenButton();
        this.closeButton = new CloseButton();
    }

    public void pressFloor(int floor) {
        if (floor < 1 || floor > totalFloors) {
            throw new InvalidFloorException("Floor " + floor + " does not exist in this building.");
        }
        for (int i = 0; i < floorButtons.size(); i++) {
             FloorButton btn = floorButtons.get(i);
             if (i + 1 == floor) {
                 btn.press();
                 return;
             }
        }
    }

    public void pressAlarm() {
        alarmButton.press();
    }

    public void pressOpen() {
        openButton.press();
    }

    public void pressClose() {
        closeButton.press();
    }
}
