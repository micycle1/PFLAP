package com.github.micycle1.commands;

import java.io.Serializable;

import com.github.micycle1.main.AppContext;

/**
 * A reversible user action. Commands are handed the {@link AppContext} they act on, rather than
 * reaching for global statics.
 */
public interface Command extends Serializable {

	void execute(AppContext ctx);

	void undo(AppContext ctx);

	String description();
}
