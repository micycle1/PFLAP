package com.github.micycle1.automaton;

import static com.github.micycle1.automaton.ModelFixture.state;
import static com.github.micycle1.automaton.ModelFixture.transition;
import static com.github.micycle1.automaton.ModelFixture.with;
import static com.github.micycle1.automaton.Symbols.LAMBDA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.github.micycle1.automaton.machines.DFA;

class AutomatonModelTest {

	@BeforeEach
	void setUp() {
		with(new DFA());
	}

	@Test
	void resetEmptiesTheGraph() {
		state();
		state();
		assertEquals(2, AutomatonModel.nStates());

		AutomatonModel.reset(new DFA());
		assertEquals(0, AutomatonModel.nStates());
		assertEquals(0, AutomatonModel.nTransitions());
		assertEquals(-1, AutomatonModel.getInitialState());
	}

	@Test
	void resetRestoresTheDefaultDpaOptions() {
		AutomatonModel.setDpaOptions(new DpaOptions(false, true, 'Z'));
		AutomatonModel.reset(new DFA());
		assertEquals(DpaOptions.defaults(), AutomatonModel.getDpaOptions());
	}

	@Test
	void idsAreHandedOutSequentially() {
		assertEquals(0, AutomatonModel.getNextIdAndInc());
		assertEquals(1, AutomatonModel.getNextIdAndInc());
		assertEquals(1, AutomatonModel.getLastID());
	}

	@Test
	@DisplayName("BUG (preserved): the ID counter and the state count diverge after a delete")
	void idCounterDivergesFromStateCountAfterADelete() {
		int q0 = state(), q1 = state();
		AutomatonModel.deleteState(q0);

		assertEquals(1, AutomatonModel.nStates());
		// The view seeds a new State's abstractID from liveStates.size() while the map key comes
		// from getNextIdAndInc(), so after a delete the two disagree -- see View.newState.
		assertEquals(2, AutomatonModel.getNextIdAndInc());
		assertTrue(AutomatonModel.getStates().contains(q1));
	}

	@Test
	void deletingAStateRemovesItsTransitions() {
		int q0 = state(), q1 = state(), q2 = state();
		transition(q0, q1, 'a');
		transition(q1, q2, 'b');
		assertEquals(2, AutomatonModel.nTransitions());

		AutomatonModel.deleteState(q1);
		assertEquals(0, AutomatonModel.nTransitions());
	}

	@Test
	void getConnectingTransitionsReturnsBothIncomingAndOutgoing() {
		int q0 = state(), q1 = state(), q2 = state();
		transition(q0, q1, 'a');
		transition(q1, q2, 'b');
		transition(q0, q2, 'c');

		assertEquals(2, AutomatonModel.getConnectingTransitions(q1).size());
	}

	@Test
	void deletingATransitionLeavesItsStatesInPlace() {
		int q0 = state(), q1 = state();
		Transition t = new Transition(q1, q0, 'a', LAMBDA, "");
		AutomatonModel.addTransition(t);
		AutomatonModel.deleteTransition(t);

		assertEquals(0, AutomatonModel.nTransitions());
		assertEquals(2, AutomatonModel.nStates());
	}

	@Test
	void stateOutputDefaultsToEmptyAndSurvivesDeletion() {
		int q0 = state();
		assertEquals("", AutomatonModel.getStateOutput(q0));

		AutomatonModel.setStateOutput(q0, "x");
		AutomatonModel.deleteState(q0);
		// Deliberate: the view parks the deleted state for undo, so its output must survive.
		assertEquals("x", AutomatonModel.getStateOutput(q0));
	}

	@Nested
	class UniqueTransitions {

		@Test
		void rejectsADuplicateOfAnExistingTransition() {
			int q0 = state(), q1 = state();
			transition(q0, q1, 'a');

			assertFalse(AutomatonModel.assureUniqueTransition(new Transition(q1, q0, 'a', LAMBDA, "")));
		}

		@Test
		void allowsTheSameSymbolFromADifferentState() {
			int q0 = state(), q1 = state();
			transition(q0, q1, 'a');

			assertTrue(AutomatonModel.assureUniqueTransition(new Transition(q0, q1, 'a', LAMBDA, "")));
		}

		@Test
		void allowsTheSameSymbolWithADifferentStackPayload() {
			int q0 = state(), q1 = state();
			transition(q0, q1, 'a', 'Z', "");

			assertTrue(AutomatonModel.assureUniqueTransition(new Transition(q1, q0, 'a', 'Y', "")));
			assertTrue(AutomatonModel.assureUniqueTransition(new Transition(q1, q0, 'a', 'Z', "A")));
		}
	}

	@Nested
	class Listeners {

		private final List<String> events = new ArrayList<>();
		private ModelListener listener;

		@org.junit.jupiter.api.AfterEach
		void deregister() {
			AutomatonModel.removeListener(listener);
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
			AutomatonModel.addListener(listener);
		}

		@Test
		void mutationsAreAnnounced() {
			int q0 = state(), q1 = state();
			transition(q0, q1, 'a');
			AutomatonModel.deleteState(q1);

			assertEquals(List.of("added:0", "added:1", "transitions", "removed:1"), events);
		}

		@Test
		void aBulkTransitionChangeIsAnnouncedOnce() {
			int q0 = state(), q1 = state();
			events.clear();

			ArrayList<Transition> batch = new ArrayList<>();
			batch.add(new Transition(q1, q0, 'a', LAMBDA, ""));
			batch.add(new Transition(q1, q0, 'b', LAMBDA, ""));
			AutomatonModel.addTransition(batch);

			assertEquals(List.of("transitions"), events);
		}
	}
}
