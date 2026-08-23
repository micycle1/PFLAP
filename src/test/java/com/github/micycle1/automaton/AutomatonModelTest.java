package com.github.micycle1.automaton;

import static com.github.micycle1.automaton.Symbols.LAMBDA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

		model.reset(MachineType.DFA.create(model));
		assertEquals(0, model.nStates());
		assertEquals(0, model.nTransitions());
		assertEquals(-1, model.getInitialState());
	}

	@Test
	void resetRestoresTheDefaultDpaOptions() {
		model.setDpaOptions(new DpaOptions(false, true, 'Z'));
		model.reset(MachineType.DFA.create(model));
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
	@DisplayName("IDs are never reused after a delete, so the counter runs ahead of the state count")
	void idsAreNotReusedAfterADelete() {
		int q0 = f.state(), q1 = f.state();
		model.deleteState(q0);

		assertEquals(1, model.nStates());
		// Deliberate: reusing 0 would collide with anything still holding the deleted ID, including
		// the view's disposed-node graveyard. The view now labels new nodes with this ID rather
		// than with its own live-node count, so the two no longer disagree -- see View.newState.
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
		Transition t = new Transition(q0, q1, 'a', LAMBDA, "");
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

	@Test
	@DisplayName("deleting a state clears its accepting mark")
	void deletingAStateClearsItsAcceptingMark() {
		int q0 = f.state();
		model.setAccepting(q0, true);

		model.deleteState(q0);

		assertFalse(model.isAccepting(q0));
		assertFalse(model.getAcceptingStates().contains(q0));
	}

	@Test
	@DisplayName("deleting the initial state leaves the automaton with no initial state")
	void deletingTheInitialStateClearsIt() {
		int q0 = f.state(), q1 = f.state();
		model.setInitialState(q0);

		model.deleteState(q0);

		assertEquals(-1, model.getInitialState());

		// Deleting some other state must not disturb it.
		model.setInitialState(q1);
		int q2 = f.state();
		model.deleteState(q2);
		assertEquals(q1, model.getInitialState());
	}

	@Nested
	class UniqueTransitions {

		@Test
		void rejectsADuplicateOfAnExistingTransition() {
			int q0 = f.state(), q1 = f.state();
			f.transition(q0, q1, 'a');

			assertFalse(model.assureUniqueTransition(new Transition(q0, q1, 'a', LAMBDA, "")));
		}

		@Test
		void allowsTheSameSymbolFromADifferentState() {
			int q0 = f.state(), q1 = f.state(), q2 = f.state();
			f.transition(q0, q1, 'a');

			assertTrue(model.assureUniqueTransition(new Transition(q2, q1, 'a', LAMBDA, "")));
		}

		@Test
		@DisplayName("for a DFA, one symbol may leave a state only once -- whatever else differs")
		void rejectsASecondTransitionOnTheSameSymbolRegardlessOfPayload() {
			int q0 = f.state(), q1 = f.state(), q2 = f.state();
			f.transition(q0, q1, 'a', 'Z', "");

			// A DFA reads only the input symbol, so a different destination or stack payload does
			// not make the choice deterministic again.
			assertFalse(model.assureUniqueTransition(new Transition(q0, q2, 'a', LAMBDA, "")));
			assertFalse(model.assureUniqueTransition(new Transition(q0, q1, 'a', 'Y', "")));
			assertFalse(model.assureUniqueTransition(new Transition(q0, q1, 'a', 'Z', "A")));
		}

		@Test
		void allowsADifferentSymbol() {
			int q0 = f.state(), q1 = f.state();
			f.transition(q0, q1, 'a');

			assertTrue(model.assureUniqueTransition(new Transition(q0, q1, 'b', LAMBDA, "")));
		}
	}

	@Nested
	@DisplayName("a DPA also reads the stack, so its determinism rule is looser")
	class DpaUniqueTransitions {

		private ModelFixture dpa;

		@BeforeEach
		void setUp() {
			dpa = ModelFixture.of(MachineType.DPA);
		}

		@Test
		void allowsTheSameSymbolWithADifferentPopSymbol() {
			int q0 = dpa.state(), q1 = dpa.state();
			dpa.transition(q0, q1, 'a', 'Z', "");

			assertTrue(dpa.model().assureUniqueTransition(new Transition(q0, q1, 'a', 'Y', "")));
		}

		@Test
		void rejectsTheSameSymbolWithTheSamePopSymbol() {
			int q0 = dpa.state(), q1 = dpa.state(), q2 = dpa.state();
			dpa.transition(q0, q1, 'a', 'Z', "");

			assertFalse(dpa.model().assureUniqueTransition(new Transition(q0, q2, 'a', 'Z', "AB")));
		}

		@Test
		@DisplayName("a lambda pop matches any stack top, so it clashes with every pop on that symbol")
		void aLambdaPopClashesWithEverything() {
			int q0 = dpa.state(), q1 = dpa.state();
			dpa.transition(q0, q1, 'a', 'Z', "");

			assertFalse(dpa.model().assureUniqueTransition(new Transition(q0, q1, 'a', LAMBDA, "")));

			ModelFixture other = ModelFixture.of(MachineType.DPA);
			int p0 = other.state(), p1 = other.state();
			other.transition(p0, p1, 'a', LAMBDA, "");
			assertFalse(other.model().assureUniqueTransition(new Transition(p0, p1, 'a', 'Z', "")));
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
			batch.add(new Transition(q0, q1, 'a', LAMBDA, ""));
			batch.add(new Transition(q0, q1, 'b', LAMBDA, ""));
			model.addTransition(batch);

			assertEquals(List.of("transitions"), events);
		}
	}

	@Nested
	@DisplayName("references to states that do not exist")
	class Validation {

		@Test
		@DisplayName("a transition cannot invent its endpoints")
		void aTransitionMustJoinExistingStates() {
			int q0 = f.state();

			// Guava's addEdge would otherwise add state 99 to the graph, leaving a state that the
			// view never drew a node for.
			assertThrows(IllegalArgumentException.class,
					() -> model.addTransition(new Transition(q0, 99, 'a', LAMBDA, "")));
			assertThrows(IllegalArgumentException.class,
					() -> model.addTransition(new Transition(99, q0, 'a', LAMBDA, "")));
			assertEquals(java.util.Set.of(q0), model.getStates());
		}

		@Test
		void aBulkAddRejectsAnUnknownEndpointToo() {
			int q0 = f.state();
			assertThrows(IllegalArgumentException.class,
					() -> model.addTransition(List.of(new Transition(q0, 99, 'a', LAMBDA, ""))));
		}

		@Test
		void theInitialStateMustExist() {
			assertThrows(IllegalArgumentException.class, () -> model.setInitialState(99));
		}

		@Test
		@DisplayName("-1 means no initial state, and is always allowed")
		void minusOneClearsTheInitialState() {
			int q0 = f.state();
			model.setInitialState(q0);
			model.setInitialState(-1);
			assertEquals(-1, model.getInitialState());
		}

		@Test
		@DisplayName("deleting a state and undoing it restores the transitions that referred to it")
		void restoringAStateBeforeItsTransitionsIsAccepted() {
			int q0 = f.state(), q1 = f.state();
			Transition t = new Transition(q0, q1, 'a', LAMBDA, "");
			model.addTransition(t);
			model.setInitialState(q0);

			model.deleteState(q0);
			assertEquals(-1, model.getInitialState());

			// The order the deleteStates command undoes in: states, then edges, then metadata.
			model.addState(q0);
			model.addTransition(List.of(t));
			model.setInitialState(q0);
			assertEquals(1, model.nTransitions());
		}
	}
}
