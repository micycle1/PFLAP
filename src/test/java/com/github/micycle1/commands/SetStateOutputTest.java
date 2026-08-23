package com.github.micycle1.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.automaton.ModelFixture;
import com.github.micycle1.main.AppContext;
import com.github.micycle1.main.HistoryHandler;
import com.github.micycle1.transitionView.View;

/**
 * Setting a Moore output symbol used to write straight to the model, so it was the one machine-level
 * edit the user could not undo. The other two new commands (relabel, resize) are pure-view and need
 * a live Processing sketch to exercise.
 */
class SetStateOutputTest {

	/** Enough of an {@link AppContext} for a model-only command; the rest is never touched. */
	private record ModelOnlyContext(AutomatonModel model) implements AppContext {
		@Override
		public View view() {
			throw new UnsupportedOperationException();
		}

		@Override
		public HistoryHandler history() {
			throw new UnsupportedOperationException();
		}
	}

	private AppContext ctx;
	private int q0;

	@BeforeEach
	void setUp() {
		ModelFixture f = ModelFixture.of(MachineType.MOORE);
		q0 = f.state();
		ctx = new ModelOnlyContext(f.model());
	}

	@Test
	void undoRestoresTheAbsenceOfAnOutput() {
		Command c = new setStateOutput(ctx, q0, "x");
		c.execute(ctx);
		assertEquals("x", ctx.model().getStateOutput(q0));

		c.undo(ctx);
		assertEquals("", ctx.model().getStateOutput(q0));
	}

	@Test
	@DisplayName("undo restores the previous symbol, not the empty string")
	void undoRestoresThePreviousOutput() {
		ctx.model().setStateOutput(q0, "x");

		Command c = new setStateOutput(ctx, q0, "y");
		c.execute(ctx);
		c.undo(ctx);

		assertEquals("x", ctx.model().getStateOutput(q0));
	}

	@Test
	void redoReappliesIt() {
		Command c = new setStateOutput(ctx, q0, "x");
		c.execute(ctx);
		c.undo(ctx);
		c.execute(ctx);

		assertEquals("x", ctx.model().getStateOutput(q0));
	}
}
