package com.github.micycle1.main;

import java.io.Serializable;

import com.github.micycle1.automaton.ModelSnapshot;
import com.github.micycle1.transitionView.ViewLayout;

/**
 * What a .dat file contains: the automaton, where it is drawn, and a version so that an
 * incompatible file can be reported rather than half-loaded.
 * <p>
 * Undo history is deliberately not saved. It used to be, and loading replayed it to rebuild the
 * model; the model is now saved directly.
 */
public record SaveFile(int formatVersion, ModelSnapshot model, ViewLayout layout) implements Serializable {

	public static final int CURRENT_VERSION = 2;

	public SaveFile(ModelSnapshot model, ViewLayout layout) {
		this(CURRENT_VERSION, model, layout);
	}
}
