package com.github.micycle1.automaton;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The stepping bookkeeping -- visited states, position in the input, verdict latching -- used to be
 * static fields on the Processing overlay class and could not be tested at all.
 */
class StepSessionTest {

	private ModelFixture f;
	private StepSession session;

	/**
	 * q0 -a-> q1 -b-> q2(accepting)
	 */
	@BeforeEach
	void setUp() {
		f = ModelFixture.of(MachineType.DFA);
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.accepting(q2);
		f.transition(q0, q1, 'a');
		f.transition(q1, q2, 'b');
		session = new StepSession(f.model());
	}

	@Test
	void beginPutsTheSessionOnTheInitialStateWithTheWholeInputRemaining() {
		session.begin("ab");

		assertTrue(session.isLive());
		assertEquals(0, session.getLiveState());
		assertEquals("ab", session.getRemainingInput());
		assertFalse(session.isAtVerdict());
	}

	@Test
	void beginningTwiceIsRejected() {
		session.begin("ab");
		assertThrows(IllegalStateException.class, () -> session.begin("ab"));
	}

	@Test
	void endingAllowsANewSequence() {
		session.begin("ab");
		session.end();

		assertFalse(session.isLive());
		session.begin("ab");
		assertTrue(session.isLive());
	}

	@Test
	void steppingConsumesTheInput() {
		session.begin("ab");

		session.forward();
		assertEquals(1, session.getLiveState());
		assertEquals("b", session.getRemainingInput());

		session.forward();
		assertEquals(2, session.getLiveState());
		assertEquals("", session.getRemainingInput());
	}

	@Test
	void steppingPastTheInputReachesTheVerdict() {
		session.begin("ab");
		session.forward();
		session.forward();
		assertFalse(session.isAtVerdict());

		session.forward();
		assertTrue(session.isAtVerdict());
		assertTrue(session.isAccepted());
	}

	@Test
	@DisplayName("the verdict is announced exactly once")
	void justTerminatedIsTrueOnlyOnTheStepThatReachedTheVerdict() {
		session.begin("ab");
		session.forward();
		assertFalse(session.justTerminated());
		session.forward();
		assertFalse(session.justTerminated());

		session.forward();
		assertTrue(session.justTerminated());

		session.forward();
		assertFalse(session.justTerminated());
	}

	@Test
	void steppingPastTheVerdictIsIdempotent() {
		session.begin("ab");
		session.forward();
		session.forward();
		session.forward();

		Integer state = session.getLiveState();
		session.forward();
		session.forward();

		assertEquals(state, session.getLiveState());
		assertTrue(session.isAtVerdict());
	}

	@Test
	void steppingBackwardRewindsTheInput() {
		session.begin("ab");
		session.forward();
		session.forward();

		session.backward();
		assertEquals(1, session.getLiveState());
		assertEquals("b", session.getRemainingInput());

		session.backward();
		assertEquals(0, session.getLiveState());
		assertEquals("ab", session.getRemainingInput());
	}

	@Test
	void cannotStepBackwardPastTheStart() {
		session.begin("ab");
		session.backward();
		session.backward();

		assertEquals(0, session.getLiveState());
		assertEquals("ab", session.getRemainingInput());
	}

	@Test
	@DisplayName("walking back then forward replays the recorded states rather than re-running")
	void forwardAfterBackwardRevisitsTheSameStates() {
		session.begin("ab");
		session.forward();
		session.forward();
		session.backward();
		session.backward();

		session.forward();
		assertEquals(1, session.getLiveState());
		session.forward();
		assertEquals(2, session.getLiveState());
	}

	@Test
	void aRejectingWalkLatchesTheRejection() {
		ModelFixture g = ModelFixture.of(MachineType.DFA);
		int q0 = g.state(), q1 = g.state();
		g.initial(q0);
		g.transition(q0, q1, 'a'); // q1 is not accepting
		StepSession s = new StepSession(g.model());

		s.begin("a");
		s.forward();
		s.forward();

		assertTrue(s.isAtVerdict());
		assertFalse(s.isAccepted());
	}

	@Test
	void steppingBackFromTheVerdictNoLongerShowsIt() {
		session.begin("ab");
		session.forward();
		session.forward();
		session.forward();
		assertTrue(session.isAtVerdict());

		session.backward();
		assertFalse(session.isAtVerdict());
	}

	@Test
	@DisplayName("stepping back from the verdict and forward again returns to it, without re-announcing it")
	void theVerdictSurvivesARoundTrip() {
		session.begin("ab");
		session.forward();
		session.forward();
		session.forward();
		assertTrue(session.isAtVerdict());
		assertTrue(session.isAccepted());
		assertTrue(session.justTerminated());

		session.backward();
		assertFalse(session.isAtVerdict());

		session.forward();
		// The verdict is remembered, not recomputed: the last forward step lands back on it in one
		// move, and the notification is not raised a second time.
		assertTrue(session.isAtVerdict());
		assertTrue(session.isAccepted());
		assertFalse(session.justTerminated());
	}

	@Test
	@DisplayName("rewinding all the way to the start and walking forward again reaches the same verdict")
	void aFullRoundTripReachesTheSameVerdict() {
		session.begin("ab");
		session.forward();
		session.forward();
		session.forward();

		session.backward();
		session.backward();
		session.backward();
		assertEquals(0, session.getLiveState());
		assertEquals("ab", session.getRemainingInput());
		assertFalse(session.isAtVerdict());

		session.forward();
		session.forward();
		session.forward();
		assertTrue(session.isAtVerdict());
		assertTrue(session.isAccepted());
	}

	@Test
	void theSessionCarriesTheStackForAPushdownAutomaton() {
		ModelFixture g = ModelFixture.of(MachineType.DPA);
		int q0 = g.state(), q1 = g.state();
		g.initial(q0);
		g.transition(q0, q1, 'a', 'Z', "AB");
		g.dpaOptions(true, false, 'Z');
		StepSession s = new StepSession(g.model());

		s.begin("a");
		assertEquals("Z", s.getStack());
		s.forward();
		assertEquals("AB", s.getStack());
	}

	@Test
	@DisplayName("a step that finds no transition does not consume the symbol it choked on")
	void aStuckStepConsumesNothing() {
		ModelFixture g = ModelFixture.of(MachineType.DFA);
		int q0 = g.state(), q1 = g.state();
		g.initial(q0);
		g.transition(q0, q1, 'a');
		StepSession s = new StepSession(g.model());

		s.begin("az");
		s.forward();
		assertEquals("z", s.getRemainingInput());

		// No transition on 'z'. The machine stops, and 'z' is still waiting.
		s.forward();
		assertTrue(s.isAtVerdict());
		assertFalse(s.isAccepted());
		assertEquals("z", s.getRemainingInput());
	}

	@Test
	@DisplayName("stepping backwards more than once rewinds the machine each time")
	void steppingBackwardsRepeatedlyRewindsTheMachine() {
		ModelFixture g = ModelFixture.of(MachineType.DPA);
		int q0 = g.state(), q1 = g.state(), q2 = g.state();
		g.initial(q0);
		g.transition(q0, q1, 'a', 'Z', "AB");
		g.transition(q1, q2, 'b', 'A', "");
		g.dpaOptions(true, false, 'Z');
		StepSession s = new StepSession(g.model());

		s.begin("ab");
		s.forward();
		s.forward();
		assertEquals("B", s.getStack());

		s.backward();
		assertEquals("AB", s.getStack());
		s.backward();
		assertEquals("Z", s.getStack());
		assertEquals("ab", s.getRemainingInput());
	}

	@Test
	void theSessionCarriesTheOutputTapeForATransducer() {
		ModelFixture g = ModelFixture.of(MachineType.MEALY);
		int q0 = g.state(), q1 = g.state();
		g.initial(q0);
		g.transition(q0, q1, 'a', Symbols.LAMBDA, "x");
		StepSession s = new StepSession(g.model());

		s.begin("a");
		assertEquals("", s.getOutput());
		s.forward();
		assertEquals("x", s.getOutput());
	}
}
