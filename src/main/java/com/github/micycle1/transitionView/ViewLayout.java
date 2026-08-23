package com.github.micycle1.transitionView;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

/**
 * Where the graphical nodes sit, and what they are labelled -- the presentation half of a save file.
 * Kept separate from the model snapshot so that neither has to know about the other.
 */
public record ViewLayout(Map<Integer, NodeLayout> nodes) implements Serializable {

	public record NodeLayout(float x, float y, int radius, String label) implements Serializable {
	}

	public static ViewLayout empty() {
		return new ViewLayout(new HashMap<>());
	}
}
