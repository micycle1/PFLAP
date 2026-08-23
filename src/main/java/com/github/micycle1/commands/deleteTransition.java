package com.github.micycle1.commands;

import java.util.ArrayList;

import com.github.micycle1.model.LogicalTransition;
import com.github.micycle1.model.Model;

import com.github.micycle1.p5.AbstractArrow;

public final class deleteTransition implements Command {

	private final ArrayList<LogicalTransition> transitions;

	public deleteTransition(AbstractArrow a) {
		this.transitions = a.transitions;
	}

	@Override
	public void execute() {
		Model.deleteTransition(transitions);
	}

	@Override
	public void undo() {
		Model.addTransition(transitions);
	}

	@Override
	public String description() {
		return "Delete Transition: " + transitions.get(0).toString();
	}
}
