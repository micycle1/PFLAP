package com.github.micycle1.automaton;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/**
 * The save format is now a snapshot of the automaton rather than serialised graphical objects plus a
 * replayed command log, so a round trip can be asserted directly.
 */
class ModelSnapshotTest {

	/**
	 * q0(initial) -a/Z->AB-> q1 -b-> q2(accepting), q1 outputs "y".
	 */
	private static ModelFixture populated(MachineType type) {
		ModelFixture f = ModelFixture.of(type);
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.accepting(q2);
		f.output(q1, "y");
		f.transition(q0, q1, 'a', 'Z', "AB");
		f.transition(q1, q2, 'b');
		f.dpaOptions(false, true, 'Z');
		return f;
	}

	private static ModelSnapshot roundTrip(ModelSnapshot snapshot) throws Exception {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ObjectOutputStream out = new ObjectOutputStream(bytes)) {
			out.writeObject(snapshot);
		}
		try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
			return (ModelSnapshot) in.readObject();
		}
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	void aSnapshotSurvivesSerialisationAndRestoresTheAutomaton(MachineType type) throws Exception {
		AutomatonModel original = populated(type).model();
		ModelSnapshot snapshot = roundTrip(ModelSnapshot.of(type, original));

		AutomatonModel restored = new AutomatonModel();
		restored.reset(MachineFactory.create(snapshot.type(), restored));
		snapshot.restore(restored);

		assertEquals(type, snapshot.type());
		assertEquals(original.nStates(), restored.nStates());
		assertEquals(original.nTransitions(), restored.nTransitions());
		assertEquals(original.getInitialState(), restored.getInitialState());
		assertEquals(original.getAcceptingStates(), restored.getAcceptingStates());
		assertEquals(original.getDpaOptions(), restored.getDpaOptions());
		assertEquals(original.getNextStateID(), restored.getNextStateID());
	}

	@Test
	void transitionPayloadsSurviveTheRoundTrip() throws Exception {
		AutomatonModel original = populated(MachineType.DPA).model();
		ModelSnapshot snapshot = roundTrip(ModelSnapshot.of(MachineType.DPA, original));

		AutomatonModel restored = new AutomatonModel();
		restored.reset(MachineFactory.create(MachineType.DPA, restored));
		snapshot.restore(restored);

		Transition t = restored.outEdges(0).iterator().next();
		assertEquals('a', t.getSymbol());
		assertEquals('Z', t.getStackPop());
		assertEquals("AB", t.getStackPush());
		assertEquals(0, t.getTail());
		assertEquals(1, t.getHead());
	}

	@Test
	void stateOutputSymbolsSurviveTheRoundTrip() throws Exception {
		AutomatonModel original = populated(MachineType.MOORE).model();
		ModelSnapshot snapshot = roundTrip(ModelSnapshot.of(MachineType.MOORE, original));

		AutomatonModel restored = new AutomatonModel();
		restored.reset(MachineFactory.create(MachineType.MOORE, restored));
		snapshot.restore(restored);

		assertEquals("y", restored.getStateOutput(1));
		assertEquals("", restored.getStateOutput(0));
	}

	@Test
	void aRestoredAutomatonRunsTheSameWayAsTheOriginal() throws Exception {
		ModelFixture f = ModelFixture.of(MachineType.DFA);
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.accepting(q2);
		f.transition(q0, q1, 'a');
		f.transition(q1, q2, 'b');

		ModelSnapshot snapshot = roundTrip(ModelSnapshot.of(MachineType.DFA, f.model()));
		AutomatonModel restored = new AutomatonModel();
		restored.reset(MachineFactory.create(MachineType.DFA, restored));
		snapshot.restore(restored);

		assertEquals(Outcome.SUCCESS, restored.run("ab").outcome());
		assertEquals(Outcome.NOTACCEPTING, restored.run("a").outcome());
		assertEquals(Outcome.FAIL, restored.run("aa").outcome());
	}

	@Test
	void continuingToEditARestoredAutomatonAllocatesFreshIds() throws Exception {
		AutomatonModel original = populated(MachineType.DFA).model();
		ModelSnapshot snapshot = roundTrip(ModelSnapshot.of(MachineType.DFA, original));

		AutomatonModel restored = new AutomatonModel();
		restored.reset(MachineFactory.create(MachineType.DFA, restored));
		snapshot.restore(restored);

		// The ID counter is snapshotted, so the next state cannot collide with a loaded one.
		int fresh = restored.getNextIdAndInc();
		assertFalse(restored.getStates().contains(fresh));
		assertEquals(3, fresh);
	}

	@Test
	void anEmptyAutomatonRoundTrips() throws Exception {
		AutomatonModel original = ModelFixture.of(MachineType.DFA).model();
		ModelSnapshot snapshot = roundTrip(ModelSnapshot.of(MachineType.DFA, original));

		AutomatonModel restored = new AutomatonModel();
		restored.reset(MachineFactory.create(MachineType.DFA, restored));
		snapshot.restore(restored);

		assertEquals(0, restored.nStates());
		assertEquals(-1, restored.getInitialState());
		assertTrue(restored.getAcceptingStates().isEmpty());
	}
}
