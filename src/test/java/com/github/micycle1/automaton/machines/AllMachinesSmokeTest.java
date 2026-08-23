package com.github.micycle1.automaton.machines;

import static com.github.micycle1.automaton.ModelFixture.accepting;
import static com.github.micycle1.automaton.ModelFixture.dpaOptions;
import static com.github.micycle1.automaton.ModelFixture.initial;
import static com.github.micycle1.automaton.ModelFixture.output;
import static com.github.micycle1.automaton.ModelFixture.state;
import static com.github.micycle1.automaton.ModelFixture.transition;
import static com.github.micycle1.automaton.ModelFixture.with;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.Supplier;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.github.micycle1.automaton.Machine;
import com.github.micycle1.automaton.StepResult;

/**
 * Proves every machine type can be constructed, configured and stepped with no GUI present -- the
 * whole point of separating the machines from Processing. Type-specific semantics live in the
 * per-machine tests.
 */
class AllMachinesSmokeTest {

	private static java.util.stream.Stream<org.junit.jupiter.params.provider.Arguments> machines() {
		return java.util.stream.Stream.of(
				org.junit.jupiter.params.provider.Arguments.of("DFA", (Supplier<Machine>) DFA::new),
				org.junit.jupiter.params.provider.Arguments.of("DPA", (Supplier<Machine>) DPA::new),
				org.junit.jupiter.params.provider.Arguments.of("Mealy", (Supplier<Machine>) Mealy::new),
				org.junit.jupiter.params.provider.Arguments.of("Moore", (Supplier<Machine>) Moore::new));
	}

	/**
	 * q0 -a-> q1 -b-> q2(accepting), with the payloads each machine type needs.
	 */
	private static void buildAcceptsAb() {
		int q0 = state(), q1 = state(), q2 = state();
		initial(q0);
		accepting(q2);
		output(q0, "x");
		output(q1, "y");
		output(q2, "z");
		// A lambda pop matches any stack top, so the same machine works for the DPA.
		transition(q0, q1, 'a', com.github.micycle1.automaton.Symbols.LAMBDA, "A");
		transition(q1, q2, 'b', com.github.micycle1.automaton.Symbols.LAMBDA, "B");
		dpaOptions(false, true, 'Z');
	}

	/**
	 * DPA is absent deliberately: its run() never seeds the stack and throws. That bug is pinned by
	 * DPATest.fastRunThrowsBecauseTheStackWasNeverSeeded and is out of scope for this refactor.
	 */
	private static java.util.stream.Stream<org.junit.jupiter.params.provider.Arguments> fastRunnableMachines() {
		return machines().filter(a -> !"DPA".equals(a.get()[0]));
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("fastRunnableMachines")
	void runsToCompletionHeadlessly(String name, Supplier<Machine> factory) {
		Machine machine = with(factory.get());
		buildAcceptsAb();

		// Every type reaches a verdict without throwing. What the verdict means differs by type,
		// so only its presence is asserted here.
		assertNotNull(machine.run("ab").outcome());
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("machines")
	void stepsThroughTheWholeInputAndTerminates(String name, Supplier<Machine> factory) {
		Machine machine = with(factory.get());
		buildAcceptsAb();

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
	@MethodSource("machines")
	void steppingBackwardThenForwardReturnsToTheSameState(String name, Supplier<Machine> factory) {
		Machine machine = with(factory.get());
		buildAcceptsAb();

		machine.beginStep("ab");
		machine.stepForward();
		machine.stepForward();

		assertEquals(1, machine.stepBackward(1).state());
		assertEquals(2, machine.stepForward().state());
	}

	@ParameterizedTest(name = "{0}")
	@MethodSource("machines")
	void steppingTerminatesWhenNoTransitionMatches(String name, Supplier<Machine> factory) {
		Machine machine = with(factory.get());
		buildAcceptsAb();

		machine.beginStep("az");
		machine.stepForward();

		StepResult stuck = machine.stepForward();
		assertTrue(stuck.terminated());
		assertFalse(stuck.accepted());
	}
}
