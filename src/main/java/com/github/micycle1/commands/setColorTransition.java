package com.github.micycle1.commands;

import javafx.scene.paint.Color;
import com.github.micycle1.main.PFLAP;
import com.github.micycle1.main.PFLAP.PApplet;

public final class setColorTransition implements Command {
	
	private final Color oldColor, newColor;
	
	public setColorTransition(Color c) {
		oldColor = PFLAP.transitionColour;
		this.newColor = c;
	}

	@Override
	public void execute() {
		PFLAP.transitionColour = newColor;
	}

	@Override
	public void undo() {
		PFLAP.transitionColour = oldColor;
		PApplet.controller.colourPicker_transition.setValue(oldColor);
	}

	@Override
	public String description() {
		return "Set transition color: " + newColor.toString();
	}

}
