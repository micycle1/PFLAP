package com.github.micycle1.main;

import static com.github.micycle1.automaton.Symbols.LAMBDA;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.InvalidClassException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.github.micycle1.automaton.DpaOptions;
import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.automaton.ModelFixture;
import com.github.micycle1.automaton.ModelSnapshot;
import com.github.micycle1.automaton.Transition;
import com.github.micycle1.transitionView.ViewLayout;

/**
 * Loading resets the live machine before it installs anything, so a defect found half-way through
 * would leave the user with neither their old automaton nor the saved one. These pin the checks
 * that run first.
 */
class SaveFileTest {

	private ModelSnapshot model;
	private ViewLayout layout;

	/**
	 * q0 -a-> q1, q1 accepting, two states drawn.
	 */
	@BeforeEach
	void setUp() {
		ModelFixture f = ModelFixture.of(MachineType.DFA);
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.accepting(q1);
		f.transition(q0, q1, 'a');
		model = ModelSnapshot.of(MachineType.DFA, f.model());
		layout = new ViewLayout(nodes(q0, q1));
	}

	private static Map<Integer, ViewLayout.NodeLayout> nodes(int... ids) {
		Map<Integer, ViewLayout.NodeLayout> n = new HashMap<>();
		for (int id : ids) {
			n.put(id, new ViewLayout.NodeLayout(0, 0, 50, "q" + id));
		}
		return n;
	}

	private ModelSnapshot with(Map<Integer, String> states, List<Transition> transitions, int initial,
			Set<Integer> accepting, int nextID) {
		return new ModelSnapshot(model.type(), states, transitions, initial, accepting, model.dpaOptions(), nextID);
	}

	private static void rejects(SaveFile file) {
		assertThrows(InvalidClassException.class, file::validate);
	}

	@Test
	void aFileWrittenByThisVersionPasses() {
		assertDoesNotThrow(new SaveFile(model, layout)::validate);
	}

	@Test
	void anOlderFormatVersionIsRejected() {
		rejects(new SaveFile(SaveFile.CURRENT_VERSION - 1, model, layout));
	}

	@Test
	@DisplayName("a state with nothing drawing it is rejected")
	void aStateWithoutANodeIsRejected() {
		rejects(new SaveFile(model, new ViewLayout(nodes(0))));
	}

	@Test
	@DisplayName("a drawn node with no state behind it is rejected")
	void aNodeWithoutAStateIsRejected() {
		rejects(new SaveFile(model, new ViewLayout(nodes(0, 1, 7))));
	}

	@Test
	@DisplayName("a transition to a state that does not exist is rejected")
	void aDanglingTransitionIsRejected() {
		// Guava's addEdge would silently create state 9 on load, giving a state with no node.
		rejects(new SaveFile(with(model.stateOutputs(), List.of(new Transition(0, 9, 'a', LAMBDA, "")),
				model.initialState(), model.acceptingStates(), model.nextStateID()), layout));
	}

	@Test
	void anInitialStateThatDoesNotExistIsRejected() {
		rejects(new SaveFile(with(model.stateOutputs(), model.transitions(), 9, model.acceptingStates(),
				model.nextStateID()), layout));
	}

	@Test
	@DisplayName("-1 for no initial state is accepted")
	void noInitialStateIsAllowed() {
		assertDoesNotThrow(new SaveFile(with(model.stateOutputs(), model.transitions(), -1, model.acceptingStates(),
				model.nextStateID()), layout)::validate);
	}

	@Test
	void anAcceptingStateThatDoesNotExistIsRejected() {
		rejects(new SaveFile(with(model.stateOutputs(), model.transitions(), model.initialState(), Set.of(9),
				model.nextStateID()), layout));
	}

	@Test
	@DisplayName("an ID counter that would hand out an ID already in use is rejected")
	void aStaleIdCounterIsRejected() {
		rejects(new SaveFile(with(model.stateOutputs(), model.transitions(), model.initialState(),
				model.acceptingStates(), 1), layout));
	}

	@Test
	void aMissingSectionIsRejected() {
		rejects(new SaveFile(null, layout));
		rejects(new SaveFile(model, null));
		rejects(new SaveFile(new ModelSnapshot(null, model.stateOutputs(), model.transitions(), -1,
				model.acceptingStates(), new DpaOptions(false, true, null), 2), layout));
	}
}
