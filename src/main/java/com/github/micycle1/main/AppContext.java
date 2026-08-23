package com.github.micycle1.main;

import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.transitionView.View;

/**
 * What a command needs in order to do its work: the model it mutates, the view it moves nodes
 * around in, and which kind of machine is being edited.
 * <p>
 * Commands are handed this rather than reaching for global statics, so that the objects they act on
 * are explicit and replaceable.
 */
public interface AppContext {

	AutomatonModel model();

	View view();

	MachineType type();

	HistoryHandler history();
}
