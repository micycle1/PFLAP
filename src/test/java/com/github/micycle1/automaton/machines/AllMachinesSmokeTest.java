package com.github.micycle1.automaton.machines;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.github.micycle1.automaton.Machine;
import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.automaton.ModelFixture;
import com.github.micycle1.automaton.Outcome;
import com.github.micycle1.automaton.RunResult;
import com.github.micycle1.automaton.StepResult;
import com.github.micycle1.automaton.Symbols;

/**
 * Proves every machine type can be constructed, configured and stepped with no GUI present -- the
 * whole point of separating the machines from Processing. Type-specific semantics live in the
 * per-machine tests.
 */
class AllMachinesSmokeTest {

	/**
	 * q0 -a-> q1 -b-> q2(accepting), with the payloads each machine type needs.
	 */
	private static ModelFixture acceptsAb(MachineType type) {
		ModelFixture f = ModelFixture.of(type);
		int q0 = f.state(), q1 = f.state(), q2 = f.state();
		f.initial(q0);
		f.accepting(q2);
		f.output(q0, "x");
		f.output(q1, "y");
		f.output(q2, "z");
		// A lambda pop matches any stack top, so the same automaton works for the DPA.
		f.transition(q0, q1, 'a', Symbols.LAMBDA, "A");
		f.transition(q1, q2, 'b', Symbols.LAMBDA, "B");
		f.dpaOptions(false, true, 'Z');
		return f;
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	void runsToCompletionHeadlessly(MachineType type) {
		Machine machine = acceptsAb(type).machine();

		// Every type reaches a verdict without throwing. What the verdict means differs by type,
		// so only its presence is asserted here.
		assertNotNull(machine.run("ab").outcome());
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	void stepsThroughTheWholeInputAndTerminates(MachineType type) {
		Machine machine = acceptsAb(type).machine();

		StepResult start = machine.beginStep("ab");
		assertEquals(0, start.state());
		assertFalse(start.terminated());

		assertEquals(1, machine.stepForward().state());
		assertEquals(2, machine.stepForward().state());

		StepResult end = machine.stepForward();
		assertTrue(end.terminated());
		assertTrue(end.accepted());
		assertEquals(2, end.state());
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	void steppingBackwardThenForwardReturnsToTheSameState(MachineType type) {
		Machine machine = acceptsAb(type).machine();

		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();

		assertEquals(1, machine.stepBackward().state());
		assertEquals(2, machine.stepForward().state());
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	void steppingTerminatesWhenNoTransitionMatches(MachineType type) {
		Machine machine = acceptsAb(type).machine();

		machine.beginStep("az");
		machine.stepForward();

		StepResult stuck = machine.stepForward();
		assertTrue(stuck.terminated());
		assertFalse(stuck.accepted());
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	@DisplayName("a fast run and a stepped run agree for every machine type")
	void fastRunAgreesWithStepping(MachineType type) {
		Machine machine = acceptsAb(type).machine();

		RunResult fast = machine.run("ab");

		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();
		StepResult end = machine.stepForward();

		// A transducer reports COMPLETE rather than a verdict, but the tape must match.
		assertEquals(fast.output(), end.output());
		if (fast.outcome() != Outcome.COMPLETE) {
			assertEquals(fast.outcome() == Outcome.SUCCESS, end.accepted());
		}
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	@DisplayName("a run that gets stuck reports FAIL for every machine type")
	void gettingStuckAlwaysReportsFail(MachineType type) {
		Machine machine = acceptsAb(type).machine();

		assertEquals(Outcome.FAIL, machine.run("az").outcome());
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	@DisplayName("with no initial state, a run reports FAIL rather than throwing")
	void noInitialStateReportsFail(MachineType type) {
		ModelFixture f = ModelFixture.of(type);
		f.state();

		assertEquals(Outcome.FAIL, f.<Machine>machine().run("a").outcome());
	}

	@ParameterizedTest(name = "{0}")
	@EnumSource(MachineType.class)
	void eachMachineRunsAgainstItsOwnModel(MachineType type) {
		ModelFixture a = acceptsAb(type);
		ModelFixture b = ModelFixture.of(type);

		// Two automata of the same type coexist -- impossible while the model was a static singleton.
		assertEquals(3, a.model().nStates());
		assertEquals(0, b.model().nStates());
	}
}
