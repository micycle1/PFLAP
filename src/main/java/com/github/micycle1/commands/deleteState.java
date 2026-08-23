package com.github.micycle1.commands;

import java.util.ArrayList;

import com.github.micycle1.automaton.Transition;
import com.github.micycle1.automaton.AutomatonModel;

public final class deleteState implements Command {

	private final int s;
	private final ArrayList<Transition> affectedTransitions;

	public deleteState(int s) {
		this.s = s;
		affectedTransitions = AutomatonModel.getConnectingTransitions(s);
	}

	@Override
	public void execute() {
		AutomatonModel.deleteState(s);
	}

	@Override
	public void undo() {
		AutomatonModel.addState(s);
		AutomatonModel.addTransition(affectedTransitions);
	}

	@Override
	public String description() {
		return "Deleted State " + s;
	}

}
