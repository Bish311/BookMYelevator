package com.elevator.button;

public class OpenButton extends Button {
    public OpenButton() {
    }

    @Override
    public void onPress() {
        System.out.println("Open button pressed.");
    }
}
