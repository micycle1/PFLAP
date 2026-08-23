package com.github.micycle1.commands;

import com.github.micycle1.main.AppContext;

public class setInitialState implements Command {

	private final int previousInitial, newInitial;

	public setInitialState(AppContext ctx, int s) {
		previousInitial = ctx.model().getInitialState();
		newInitial = s;
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.model().setInitialState(newInitial);
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.model().setInitialState(previousInitial);
	}

	@Override
	public String description() {
		return "Set Initial State: " + newInitial;
	}

}
