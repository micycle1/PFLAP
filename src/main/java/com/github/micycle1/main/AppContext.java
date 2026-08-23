package com.github.micycle1.main;

import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.transitionView.View;

/**
 * What a command needs in order to do its work: the model it mutates, the view it moves nodes
 * around in, and the history it belongs to.
 * <p>
 * Commands are handed this rather than the whole {@link ApplicationController}, so that they cannot
 * reach the application-level operations (reset, save, load) that must never run inside an undo.
 */
public interface AppContext {

	AutomatonModel model();

	View view();

	HistoryHandler history();
}
