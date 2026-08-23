package com.github.micycle1.commands;

import com.github.micycle1.main.AppContext;

/**
 * A reversible user action. Commands are handed the {@link AppContext} they act on, rather than
 * reaching for global statics.
 * <p>
 * Not serialisable: undo history is session-only. It used to be written into save files and
 * replayed on load, which tied the file format to these classes' shapes.
 */
public interface Command {

	void execute(AppContext ctx);

	void undo(AppContext ctx);

	String description();
}
