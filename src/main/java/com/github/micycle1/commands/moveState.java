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

	/**
	 * @param oldPosition where the node was before the move; copied, so a later move cannot alter
	 *                    what undo will restore
	 */
	public moveState(AppContext ctx, int id, PVector oldPosition) {
		this.id = id;
		oldPos = oldPosition.copy();
		newPos = ctx.view().getStateByID(id).getPosition().copy();
	}

	/**
	 * Records where the node ended up. Called when a drag is dropped.
	 */
	public void updatePos(AppContext ctx) {
		newPos = ctx.view().getStateByID(id).getPosition().copy();
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.view().moveState(ctx.view().getStateByID(id), newPos.copy());
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.view().moveState(ctx.view().getStateByID(id), oldPos.copy());
	}

	@Override
	public String description() {
		return "Move State " + id + " to " + newPos.toString();
	}

}
