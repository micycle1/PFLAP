package com.github.micycle1.commands;

import javafx.scene.paint.Color;
import com.github.micycle1.main.AppContext;
import com.github.micycle1.main.PFLAP;
import com.github.micycle1.main.PFLAP.PApplet;

public final class setColorBackground implements Command {

	private final Color oldColor, newColor;
	
	public setColorBackground(Color c) {
		oldColor = PFLAP.bgColour;
		this.newColor = c;
	}

	@Override
	public void execute(AppContext ctx) {
		PFLAP.bgColour = newColor;
	}

	@Override
	public void undo(AppContext ctx) {
		PFLAP.bgColour = oldColor;
		PApplet.controller.colourPicker_background.setValue(oldColor);
	}

	@Override
	public String description() {
		return "Set background color: " + newColor.toString();
	}

}
