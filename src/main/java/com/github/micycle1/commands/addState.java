package com.github.micycle1.commands;

import com.github.micycle1.main.AppContext;

public final class addState implements Command {

	private final int n;

	public addState(Integer s) {
		this.n = s;
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.model().addState(n);
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.model().deleteState(n);
	}

	@Override
	public String description() {
		return "New State: " + n;
	}

}
