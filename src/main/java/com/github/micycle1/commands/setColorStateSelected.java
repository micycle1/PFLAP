package com.github.micycle1.commands;

import javafx.scene.paint.Color;
import com.github.micycle1.main.AppContext;
import com.github.micycle1.main.PFLAP;
import com.github.micycle1.main.PFLAP.PApplet;

public final class setColorStateSelected implements Command {

	private final Color oldColor, newColor;
	
	public setColorStateSelected(Color c) {
		oldColor = PFLAP.stateSelectedColour;
		this.newColor = c;
	}

	@Override
	public void execute(AppContext ctx) {
		PFLAP.stateSelectedColour = newColor;
	}

	@Override
	public void undo(AppContext ctx) {
		PFLAP.stateSelectedColour = oldColor;
		PApplet.controller.colourPicker_stateSelected.setValue(oldColor);
	}

	@Override
	public String description() {
		return "Set state-selected color: " + newColor.toString();
	}

}
