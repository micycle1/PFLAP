package com.github.micycle1.commands;

import com.github.micycle1.automaton.AutomatonModel;

public class setInitialState implements Command {

	private final int previousInitial, newInitial;

	public setInitialState(int s) {
		previousInitial = AutomatonModel.getInitialState();
		newInitial = s;
	}

	@Override
	public void execute() {
		AutomatonModel.setInitialState(newInitial);
	}

	@Override
	public void undo() {
		AutomatonModel.setInitialState(previousInitial);
	}

	@Override
	public String description() {
		return "Set Initial State: " + newInitial;
	}

}
