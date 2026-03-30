package com.elevator.button;

public class CloseButton extends Button {
    public CloseButton() {
    }

    @Override
    public void onPress() {
        System.out.println("Close button pressed.");
    }
}
