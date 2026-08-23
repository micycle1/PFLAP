package com.github.micycle1.automaton;

/**
 * Notified when the model changes, so that a view can re-render.
 * <p>
 * This exists so that the model never has to know about the view: it fires events, and whoever
 * registered decides what to do with them. Implementations must not mutate the model in response.
 */
public interface ModelListener {

	/**
	 * One or more transitions were added or removed.
	 */
	void onTransitionsChanged();

	/**
	 * A state was added to the model (or restored by an undo).
	 */
	void onStateAdded(Integer id);

	/**
	 * A state was removed from the model.
	 */
	void onStateRemoved(Integer id);
}
