package com.github.micycle1.commands;

import com.github.micycle1.main.AppContext;

/**
 * A pure-view command: the radius is how big the node is drawn, not part of the automaton.
 * <p>
 * The slider reports every intermediate value as it is dragged; only the size the user settled on
 * is recorded, so one resize is one undo step rather than dozens.
 */
public final class resizeState implements Command {

	private final int id, oldRadius, newRadius;

	public resizeState(int id, int oldRadius, int newRadius) {
		this.id = id;
		this.oldRadius = oldRadius;
		this.newRadius = newRadius;
	}

	@Override
	public void execute(AppContext ctx) {
		ctx.view().getStateByID(id).setRadius(newRadius);
	}

	@Override
	public void undo(AppContext ctx) {
		ctx.view().getStateByID(id).setRadius(oldRadius);
	}

	@Override
	public String description() {
		return "Resize State " + id + " to " + newRadius;
	}
}
