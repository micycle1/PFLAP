package com.github.micycle1.commands;

import javafx.scene.paint.Color;
import com.github.micycle1.main.AppContext;
import com.github.micycle1.main.PFLAP;
import com.github.micycle1.main.PFLAP.PApplet;

public final class setColorState implements Command {
	
	private final Color oldColor, newColor;
	
	public setColorState(Color c) {
		oldColor = PFLAP.stateColour;
		this.newColor = c;
	}

	@Override
	public void execute(AppContext ctx) {
		PFLAP.stateColour = newColor;
	}

	@Override
	public void undo(AppContext ctx) {
		PFLAP.stateColour = oldColor;
		PApplet.controller.colourPicker_state.setValue(oldColor);
	}

	@Override
	public String description() {
		return "Set state color: " + newColor.toString();
	}

}
