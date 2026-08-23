package com.github.micycle1.automaton;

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

class AutomatonModelTest {

	private ModelFixture f;
	private AutomatonModel model;

	@BeforeEach
	void setUp() {
		f = ModelFixture.of(MachineType.DFA);
		model = f.model();
	}

	@Test
	void aFreshModelIsEmpty() {
		assertEquals(0, model.nStates());
		assertEquals(0, model.nTransitions());
		assertEquals(-1, model.getInitialState());
	}

	@Test
	void resetEmptiesTheGraph() {
		f.state();
		f.state();
		assertEquals(2, model.nStates());

		model.reset(MachineFactory.create(MachineType.DFA, model));
		assertEquals(0, model.nStates());
		assertEquals(0, model.nTransitions());
		assertEquals(-1, model.getInitialState());
	}

	@Test
	void resetRestoresTheDefaultDpaOptions() {
		model.setDpaOptions(new DpaOptions(false, true, 'Z'));
		model.reset(MachineFactory.create(MachineType.DFA, model));
		assertEquals(DpaOptions.defaults(), model.getDpaOptions());
	}

	@Test
	void twoModelsAreIndependent() {
		ModelFixture other = ModelFixture.of(MachineType.DFA);
		f.state();

		assertEquals(1, model.nStates());
		assertEquals(0, other.model().nStates());
	}

	@Test
	void idsAreHandedOutSequentially() {
		assertEquals(0, model.getNextIdAndInc());
		assertEquals(1, model.getNextIdAndInc());
		assertEquals(1, model.getLastID());
	}

	@Test
	@DisplayName("BUG (preserved): the ID counter and the state count diverge after a delete")
	void idCounterDivergesFromStateCountAfterADelete() {
		int q0 = f.state(), q1 = f.state();
		model.deleteState(q0);

		assertEquals(1, model.nStates());
		// The view seeds a new State's abstractID from liveStates.size() while the map key comes
		// from getNextIdAndInc(), so after a delete the two disagree -- see View.newState.
		assertEquals(2, model.getNextIdAndInc());
		assertTrue(model.getStates().contains(q1));
	}

	@Test
	void deletingAStateRemovesItsTransitions() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.transition(q0, q1, 'a');
		f.transition(q1, q2, 'b');
		assertEquals(2, model.nTransitions());

		model.deleteState(q1);
		assertEquals(0, model.nTransitions());
	}

	@Test
	void getConnectingTransitionsReturnsBothIncomingAndOutgoing() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.transition(q0, q1, 'a');
		f.transition(q1, q2, 'b');
		f.transition(q0, q2, 'c');

		assertEquals(2, model.getConnectingTransitions(q1).size());
		assertEquals(1, model.inDegree(q1));
		assertEquals(1, model.outDegree(q1));
		assertEquals(2, model.degree(q1));
	}

	@Test
	void reachableStatesFollowsTransitionDirection() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.transition(q0, q1, 'a');
		f.transition(q1, q2, 'b');

		assertEquals(3, model.reachableStates(q0).size());
		assertEquals(1, model.reachableStates(q2).size());
	}

	@Test
	void deletingATransitionLeavesItsStatesInPlace() {
		int q0 = f.state(), q1 = f.state();
		Transition t = new Transition(q1, q0, 'a', LAMBDA, "");
		model.addTransition(t);
		model.deleteTransition(t);

		assertEquals(0, model.nTransitions());
		assertEquals(2, model.nStates());
	}

	@Test
	void togglingAcceptanceTwiceRestoresIt() {
		int q0 = f.state();
		assertFalse(model.isAccepting(q0));

		model.toggleAccepting(q0);
		assertTrue(model.isAccepting(q0));

		model.toggleAccepting(q0);
		assertFalse(model.isAccepting(q0));
	}

	@Test
	void stateOutputDefaultsToEmptyAndSurvivesDeletion() {
		int q0 = f.state();
		assertEquals("", model.getStateOutput(q0));

		model.setStateOutput(q0, "x");
		model.deleteState(q0);
		// Deliberate: the view parks the deleted node for undo, so its output must survive.
		assertEquals("x", model.getStateOutput(q0));
	}

	@Nested
	class UniqueTransitions {

		@Test
		void rejectsADuplicateOfAnExistingTransition() {
			int q0 = f.state(), q1 = f.state();
			f.transition(q0, q1, 'a');

			assertFalse(model.assureUniqueTransition(new Transition(q1, q0, 'a', LAMBDA, "")));
		}

		@Test
		void allowsTheSameSymbolFromADifferentState() {
			int q0 = f.state(), q1 = f.state();
			f.transition(q0, q1, 'a');

			assertTrue(model.assureUniqueTransition(new Transition(q0, q1, 'a', LAMBDA, "")));
		}

		@Test
		void allowsTheSameSymbolWithADifferentStackPayload() {
			int q0 = f.state(), q1 = f.state();
			f.transition(q0, q1, 'a', 'Z', "");

			assertTrue(model.assureUniqueTransition(new Transition(q1, q0, 'a', 'Y', "")));
			assertTrue(model.assureUniqueTransition(new Transition(q1, q0, 'a', 'Z', "A")));
		}
	}

	@Nested
	class Listeners {

		private final List<String> events = new ArrayList<>();

		@BeforeEach
		void register() {
			model.addListener(new ModelListener() {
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
			});
		}

		@Test
		void mutationsAreAnnounced() {
			int q0 = f.state(), q1 = f.state();
			f.transition(q0, q1, 'a');
			model.deleteState(q1);

			assertEquals(List.of("added:0", "added:1", "transitions", "removed:1"), events);
		}

		@Test
		void aBulkTransitionChangeIsAnnouncedOnce() {
			int q0 = f.state(), q1 = f.state();
			events.clear();

			ArrayList<Transition> batch = new ArrayList<>();
			batch.add(new Transition(q1, q0, 'a', LAMBDA, ""));
			batch.add(new Transition(q1, q0, 'b', LAMBDA, ""));
			model.addTransition(batch);

			assertEquals(List.of("transitions"), events);
		}
	}
}
