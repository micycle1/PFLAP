package com.github.micycle1.automaton;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.google.common.graph.MutableNetwork;
import com.google.common.graph.NetworkBuilder;

/**
 * The automaton itself: its states, its transitions, which state is initial, which are accepting,
 * and the machine that runs over them.
 * <p>
 * This is deliberately free of any GUI dependency -- no Processing, no controlP5, no JavaFX, no
 * view. It announces changes through {@link ModelListener} rather than calling a view directly, so
 * it can be constructed and run headlessly (see the tests).
 */
public final class AutomatonModel {

	private MutableNetwork<Integer, Transition> transitionGraph = newGraph();
	private final Map<Integer, AutomatonState> states = new HashMap<>();
	private final Set<Integer> acceptingStates = new HashSet<>();
	private final List<ModelListener> listeners = new ArrayList<>();

	private Machine machine;
	private int initialState = -1; // -1 = none
	private int nextStateID = 0;
	private DpaOptions dpaOptions = DpaOptions.defaults();

	private static MutableNetwork<Integer, Transition> newGraph() {
		return NetworkBuilder.directed().allowsParallelEdges(true).expectedNodeCount(50).expectedEdgeCount(200)
				.allowsSelfLoops(true).build();
	}

	// --- listeners ---

	/**
	 * Registers a listener for model changes. Listeners survive {@link #reset(Machine)}.
	 */
	public void addListener(ModelListener l) {
		listeners.add(l);
	}

	public void removeListener(ModelListener l) {
		listeners.remove(l);
	}

	private void fireTransitionsChanged() {
		listeners.forEach(ModelListener::onTransitionsChanged);
	}

	private void fireStateAdded(Integer n) {
		listeners.forEach(l -> l.onStateAdded(n));
	}

	private void fireStateRemoved(Integer n) {
		listeners.forEach(l -> l.onStateRemoved(n));
	}

	// --- lifecycle ---

	/**
	 * Empties the automaton and installs a new machine.
	 * <p>
	 * Note: listeners are deliberately not cleared -- they are wired up once at startup and must
	 * survive a machine change.
	 */
	public void reset(Machine machine) {
		this.machine = machine;
		transitionGraph = newGraph();
		states.clear();
		acceptingStates.clear();
		dpaOptions = DpaOptions.defaults();
		initialState = -1;
		nextStateID = 0;
	}

	public Machine getMachine() {
		return machine;
	}

	// --- running ---

	/**
	 * Runs the machine to completion. The caller decides how to present the result -- the model
	 * raises no notifications of its own.
	 */
	public RunResult run(String input) {
		return machine.run(input);
	}

	public StepResult beginStep(String input) {
		return machine.beginStep(input);
	}

	public StepResult stepForward() {
		return machine.stepForward();
	}

	public StepResult stepBackward(Integer s) {
		return machine.stepBackward(s);
	}

	// --- transitions ---

	public Set<Transition> outEdges(Integer state) {
		return transitionGraph.outEdges(state);
	}

	public Set<Transition> edgesConnecting(Integer tail, Integer head) {
		return transitionGraph.edgesConnecting(tail, head);
	}

	public Set<Transition> getTransitions() {
		return transitionGraph.edges();
	}

	public boolean assureUniqueTransition(Transition t) { // does this work for all?
		for (Transition a : transitionGraph.outEdges(t.getTail())) {
			if (a.getSymbol() == t.getSymbol() && a.getStackPop() == t.getStackPop()
					&& a.getStackPush().equals(t.getStackPush())) {
				return false;
			}
		}
		return true;
	}

	public void addTransition(Transition t) {
		transitionGraph.addEdge(t.tail, t.head, t);
		fireTransitionsChanged();
	}

	public void addTransition(Collection<Transition> transitions) {
		for (Transition t : transitions) {
			transitionGraph.addEdge(t.tail, t.head, t);
		}
		fireTransitionsChanged();
	}

	public void deleteTransition(Transition t) {
		transitionGraph.removeEdge(t);
		fireTransitionsChanged();
	}

	public void deleteTransition(Collection<Transition> transitions) {
		for (Transition t : transitions) {
			transitionGraph.removeEdge(t); // delete all transitions it represented
		}
		fireTransitionsChanged();
	}

	public ArrayList<Transition> getConnectingTransitions(Integer s) {
		return new ArrayList<>(transitionGraph.incidentEdges(s));
	}

	public int degree(Integer s) {
		return transitionGraph.degree(s);
	}

	public int inDegree(Integer s) {
		return transitionGraph.inDegree(s);
	}

	public int outDegree(Integer s) {
		return transitionGraph.outDegree(s);
	}

	/**
	 * The states reachable from {@code s}, including {@code s} itself.
	 */
	public Set<Integer> reachableStates(Integer s) {
		return com.google.common.graph.Graphs.reachableNodes(transitionGraph.asGraph(), s);
	}

	// --- states ---

	public void addState(Integer n) {
		transitionGraph.addNode(n);
		states.computeIfAbsent(n, AutomatonState::new);
		fireStateAdded(n);
	}

	public void deleteState(Integer n) {
		// NOTE: the AutomatonState is deliberately kept. The view parks the deleted graphical node
		// in its 'disposedStates' graveyard so that undo can resurrect it; dropping the logical
		// state here would silently blank a Moore output symbol on undo.
		transitionGraph.removeNode(n);
		fireStateRemoved(n);
	}

	public Set<Integer> getStates() {
		return transitionGraph.nodes();
	}

	public int nStates() {
		return transitionGraph.nodes().size();
	}

	public int nTransitions() {
		return transitionGraph.edges().size();
	}

	/**
	 * The logical state for an ID, created on demand so that a state deleted and then undone keeps
	 * its data.
	 */
	public AutomatonState state(Integer n) {
		return states.computeIfAbsent(n, AutomatonState::new);
	}

	/**
	 * The state's output symbol (Moore machines). Empty string when unset.
	 */
	public String getStateOutput(Integer n) {
		return state(n).getOutput();
	}

	public void setStateOutput(Integer n, String output) {
		state(n).setOutput(output);
	}

	// --- initial & accepting ---

	public int getInitialState() {
		return initialState;
	}

	public void setInitialState(int n) {
		initialState = n;
	}

	public boolean isAccepting(Integer i) {
		return acceptingStates.contains(i);
	}

	public void toggleAccepting(Integer i) {
		if (!acceptingStates.remove(i)) {
			acceptingStates.add(i);
		}
	}

	public void setAccepting(Integer i, boolean accepting) {
		if (accepting) {
			acceptingStates.add(i);
		} else {
			acceptingStates.remove(i);
		}
	}

	public Set<Integer> getAcceptingStates() {
		return Collections.unmodifiableSet(acceptingStates);
	}

	// --- DPA configuration ---

	public DpaOptions getDpaOptions() {
		return dpaOptions;
	}

	public void setDpaOptions(DpaOptions options) {
		dpaOptions = options;
	}

	// --- ID allocation ---

	/**
	 * After load, set nextStateID to next free int.
	 */
	public void setnextStateID(int n) {
		nextStateID = n;
	}

	public int getNextIdAndInc() {
		nextStateID++;
		return nextStateID - 1;
	}

	public int getLastID() {
		return nextStateID - 1;
	}

	/**
	 * The next ID that will be handed out; snapshotted so a reload keeps allocating fresh IDs.
	 */
	public int getNextStateID() {
		return nextStateID;
	}
}
