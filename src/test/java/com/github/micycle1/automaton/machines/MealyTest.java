package com.github.micycle1.automaton.machines;

import static com.github.micycle1.automaton.Symbols.LAMBDA;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;

import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.automaton.ModelFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.RunResult;
import com.github.micycle1.automaton.StepResult;

/**
 * A Mealy machine's output symbol is carried on the transition, in the field the DPA uses for its
 * stack push -- see Transition.stackPush.
 */
class MealyTest {

	private ModelFixture f;
	private Mealy machine;

	@BeforeEach
	void setUp() {
		f = ModelFixture.of(MachineType.MEALY);
		machine = f.machine();
	}

	/**
	 * q0 -a/x-> q1 -b/y-> q2
	 */
	private int[] transducesXy() {
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', LAMBDA, "x");
		f.transition(q1, q2, 'b', LAMBDA, "y");
		return new int[]{q0, q1, q2};
	}

	@Test
	void buildsAnOutputTapeFromTheTransitionsTaken() {
		transducesXy();
		RunResult r = machine.run("ab");
		assertEquals(Outcome.COMPLETE, r.outcome());
		assertEquals("xy", r.output());
	}

	@Test
	void emptyInputProducesNoOutput() {
		transducesXy();
		assertEquals("", machine.run("").output());
	}

	@Test
	void outputSymbolsMayBeLongerThanOneCharacter() {
		int q0 = f.state(), q1 = f.state();
		f.initial(q0);
		f.transition(q0, q1, 'a', LAMBDA, "abc");
		assertEquals("abc", machine.run("a").output());
	}

	@Test
	void aSecondRunDoesNotAppendToTheFirstOutput() {
		transducesXy();
		machine.run("ab");
		assertEquals("xy", machine.run("ab").output());
	}

	@Test
	void steppingAccumulatesTheOutputTape() {
		int[] q = transducesXy();

		assertEquals("", machine.beginStep("ab").output());

		StepResult first = machine.stepForward();
		assertEquals(q[1], first.state());
		assertEquals("x", first.output());

		StepResult second = machine.stepForward();
		assertEquals(q[2], second.state());
		assertEquals("xy", second.output());
	}

	@Test
	void steppingToTheEndTerminatesAccepting() {
		transducesXy();
		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();

		StepResult end = machine.stepForward();
		assertTrue(end.terminated());
		// A transducer has no accept/reject, so completion is reported as acceptance.
		assertTrue(end.accepted());
		assertEquals("xy", end.output());
	}

	@Test
	void steppingTerminatesRejectingWhenStuck() {
		transducesXy();
		machine.beginStep("az");
		machine.stepForward();

		StepResult stuck = machine.stepForward();
		assertTrue(stuck.terminated());
		assertFalse(stuck.accepted());
	}

	@Test
	@DisplayName("stepBackward truncates the output tape by the reverted transition's symbol")
	void stepBackwardTruncatesTheOutput() {
		transducesXy();
		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();

		assertEquals("x", machine.stepBackward().output());
		assertEquals("", machine.stepBackward().output());
	}

	@Test
	void steppingForwardAgainAfterARewindRebuildsTheSameTape() {
		transducesXy();
		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();
		machine.stepBackward();

		assertEquals("xy", machine.stepForward().output());
	}

	@Test
	void stepResultsNeverCarryAStack() {
		transducesXy();
		assertNull(machine.beginStep("ab").stack());
		assertNull(machine.stepForward().stack());
	}

	@Test
	@DisplayName("a run that gets stuck reports FAIL, not COMPLETE")
	void gettingStuckIsDistinguishableFromFinishing() {
		transducesXy();

		RunResult stuck = machine.run("az");
		assertEquals(Outcome.FAIL, stuck.outcome());
		// The tape written before the machine got stuck is still reported.
		assertEquals("x", stuck.output());

		assertEquals(Outcome.COMPLETE, machine.run("ab").outcome());
	}

	@Test
	@DisplayName("stepping backwards repeatedly unwinds the whole tape")
	void stepBackwardUnwindsMoreThanOneStep() {
		transducesXy();
		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();

		assertEquals("x", machine.stepBackward().output());
		assertEquals("", machine.stepBackward().output());
		assertEquals("", machine.stepBackward().output());
	}

	@Test
	@DisplayName("a fast run and a stepped run produce the same output tape")
	void fastRunAndSteppingAgree() {
		transducesXy();

		String fastRun = machine.run("ab").output();

		machine.beginStep("ab");
		machine.stepForward();
		String stepped = machine.stepForward().output();

		assertEquals("xy", fastRun);
		assertEquals(fastRun, stepped);
	}
}
