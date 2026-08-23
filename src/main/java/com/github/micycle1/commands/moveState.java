package com.github.micycle1.commands;

import com.github.micycle1.main.AppContext;

import processing.core.PVector;

/**
 * A pure-view command: it moves the graphical node, leaving the automaton untouched. The node is
 * referred to by model ID and resolved through the view, so the command holds no graphical object.
 */
public final class moveState implements Command {

	private final int id;
	private final PVector oldPos;
	private PVector newPos;

	public moveState(AppContext ctx, int id, PVector oldPosition) {
		this.id = id;
		oldPos = oldPosition;
		newPos = ctx.view().getStateByID(id).getPosition();
	}

	public void updatePos(AppContext ctx) {
		newPos = ctx.view().getStateByID(id).getPosition();
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.view().moveState(ctx.view().getStateByID(id), newPos);
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.view().moveState(ctx.view().getStateByID(id), oldPos);
	}

	@Override
	public String description() {
		return "Move State " + id + " to " + newPos.toString();
	}

}
