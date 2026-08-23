package com.github.micycle1.commands;

import com.github.micycle1.automaton.AutomatonModel;

public final class addState implements Command {

	private final int n;

	public addState(Integer s) {
		this.n = s;
	}

	@Override
	public void execute() {
		AutomatonModel.addState(n);
	}

	@Override
	public void undo() {
		AutomatonModel.deleteState(n);
	}

	@Override
	public String description() {
		return "New State: " + n;
	}

}
