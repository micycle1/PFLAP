package com.github.micycle1.model;

import static com.github.micycle1.model.ModelFixture.state;
import static com.github.micycle1.model.ModelFixture.transition;
import static com.github.micycle1.model.ModelFixture.with;
import static com.github.micycle1.model.Symbols.LAMBDA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.github.micycle1.machines.DFA;

class ModelTest {

	@BeforeEach
	void setUp() {
		with(new DFA());
	}

	@Test
	void resetEmptiesTheGraph() {
		state();
		state();
		assertEquals(2, Model.nStates());

		Model.reset(new DFA());
		assertEquals(0, Model.nStates());
		assertEquals(0, Model.nTransitions());
		assertEquals(-1, Model.getInitialState());
	}

	@Test
	void resetRestoresTheDefaultDpaOptions() {
		Model.setDpaOptions(new DpaOptions(false, true, 'Z'));
		Model.reset(new DFA());
		assertEquals(DpaOptions.defaults(), Model.getDpaOptions());
	}

	@Test
	void idsAreHandedOutSequentially() {
		assertEquals(0, Model.getNextIdAndInc());
		assertEquals(1, Model.getNextIdAndInc());
		assertEquals(1, Model.getLastID());
	}

	@Test
	@DisplayName("BUG (preserved): the ID counter and the state count diverge after a delete")
	void idCounterDivergesFromStateCountAfterADelete() {
		int q0 = state(), q1 = state();
		Model.deleteState(q0);

		assertEquals(1, Model.nStates());
		// The view seeds a new State's abstractID from liveStates.size() while the map key comes
		// from getNextIdAndInc(), so after a delete the two disagree -- see View.newState.
		assertEquals(2, Model.getNextIdAndInc());
		assertTrue(Model.getStates().contains(q1));
	}

	@Test
	void deletingAStateRemovesItsTransitions() {
		int q0 = state(), q1 = state(), q2 = state();
		transition(q0, q1, 'a');
		transition(q1, q2, 'b');
		assertEquals(2, Model.nTransitions());

		Model.deleteState(q1);
		assertEquals(0, Model.nTransitions());
	}

	@Test
	void getConnectingTransitionsReturnsBothIncomingAndOutgoing() {
		int q0 = state(), q1 = state(), q2 = state();
		transition(q0, q1, 'a');
		transition(q1, q2, 'b');
		transition(q0, q2, 'c');

		assertEquals(2, Model.getConnectingTransitions(q1).size());
	}

	@Test
	void deletingATransitionLeavesItsStatesInPlace() {
		int q0 = state(), q1 = state();
		LogicalTransition t = new LogicalTransition(q1, q0, 'a', LAMBDA, "");
		Model.addTransition(t);
		Model.deleteTransition(t);

		assertEquals(0, Model.nTransitions());
		assertEquals(2, Model.nStates());
	}

	@Test
	void stateOutputDefaultsToEmptyAndSurvivesDeletion() {
		int q0 = state();
		assertEquals("", Model.getStateOutput(q0));

		Model.setStateOutput(q0, "x");
		Model.deleteState(q0);
		// Deliberate: the view parks the deleted state for undo, so its output must survive.
		assertEquals("x", Model.getStateOutput(q0));
	}

	@Nested
	class UniqueTransitions {

		@Test
		void rejectsADuplicateOfAnExistingTransition() {
			int q0 = state(), q1 = state();
			transition(q0, q1, 'a');

			assertFalse(Model.assureUniqueTransition(new LogicalTransition(q1, q0, 'a', LAMBDA, "")));
		}

		@Test
		void allowsTheSameSymbolFromADifferentState() {
			int q0 = state(), q1 = state();
			transition(q0, q1, 'a');

			assertTrue(Model.assureUniqueTransition(new LogicalTransition(q0, q1, 'a', LAMBDA, "")));
		}

		@Test
		void allowsTheSameSymbolWithADifferentStackPayload() {
			int q0 = state(), q1 = state();
			transition(q0, q1, 'a', 'Z', "");

			assertTrue(Model.assureUniqueTransition(new LogicalTransition(q1, q0, 'a', 'Y', "")));
			assertTrue(Model.assureUniqueTransition(new LogicalTransition(q1, q0, 'a', 'Z', "A")));
		}
	}

	@Nested
	class Listeners {

		private final List<String> events = new ArrayList<>();
		private ModelListener listener;

		@org.junit.jupiter.api.AfterEach
		void deregister() {
			Model.removeListener(listener);
		}

		@BeforeEach
		void register() {
			events.clear();
			listener = new ModelListener() {
				@Override
				public void onTransitionsChanged() {
					events.add("transitions");
				}

				@Override
				public void onStateAdded(Integer id) {
					events.add("added:" + id);
				}

				@Override
				public void onStateRemoved(Integer id) {
					events.add("removed:" + id);
				}
			};
			Model.addListener(listener);
		}

		@Test
		void mutationsAreAnnounced() {
			int q0 = state(), q1 = state();
			transition(q0, q1, 'a');
			Model.deleteState(q1);

			assertEquals(List.of("added:0", "added:1", "transitions", "removed:1"), events);
		}

		@Test
		void aBulkTransitionChangeIsAnnouncedOnce() {
			int q0 = state(), q1 = state();
			events.clear();

			ArrayList<LogicalTransition> batch = new ArrayList<>();
			batch.add(new LogicalTransition(q1, q0, 'a', LAMBDA, ""));
			batch.add(new LogicalTransition(q1, q0, 'b', LAMBDA, ""));
			Model.addTransition(batch);

			assertEquals(List.of("transitions"), events);
		}
	}
}
