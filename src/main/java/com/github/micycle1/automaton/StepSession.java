package com.github.micycle1.automaton;

import java.util.ArrayList;
import java.util.List;

/**
 * A live stepping sequence over one input: which states have been visited, how far along the input
 * we are, and whether the machine has reached a verdict.
 * <p>
 * This is the bookkeeping half of what used to be the all-static {@code main.Step}, separated from
 * the overlay that draws it so that stepping can be tested without a GUI. Notifications are not
 * raised here -- the caller inspects {@link #justTerminated()} and decides how to present it.
 */
public final class StepSession {

	private final AutomatonModel model;

	private boolean live = false;
	/**
	 * Whether the verdict is <i>known</i> -- not whether we are standing on it; that is
	 * {@link #isAtVerdict()}, which also requires being at the end of the walk.
	 * <p>
	 * Deliberately not cleared by {@link #backward()}. Rewinding and replaying walks the recorded
	 * states rather than re-running the machine, so the final forward step never re-derives the
	 * verdict; forgetting it here would cost the user an extra step to get back to the end of a
	 * walk they had already completed.
	 */
	private boolean completed = false;
	private boolean accepted = false;
	private String initialInput;
	private String remainingInput;
	private Integer liveState;
	private String stack = "";
	private String output = "";
	private List<Integer> visited = new ArrayList<>();
	private int visitedIndex;
	private boolean justTerminated = false;

	public StepSession(AutomatonModel model) {
		this.model = model;
	}

	/**
	 * Starts stepping over the input.
	 *
	 * @throws IllegalStateException if a sequence is already live
	 */
	public void begin(String input) {
		if (live) {
			throw new IllegalStateException("End the live stepping sequence before starting another.");
		}
		live = true;
		completed = false;
		accepted = false;
		liveState = model.getInitialState();
		initialInput = input;
		remainingInput = initialInput;
		stack = "";
		output = "";
		justTerminated = false;
		apply(model.beginStep(input));

		visited = new ArrayList<>();
		visited.add(liveState);
		visitedIndex = 0;
	}

	public void end() {
		live = false;
		completed = false;
		justTerminated = false;
		initialInput = null;
		liveState = null;
	}

	/**
	 * Absorbs what the machine reported. Replaces the setMachineOutcome/setStack back-calls the
	 * machines used to make into the GUI.
	 */
	private void apply(StepResult r) {
		if (r.stack() != null) {
			stack = r.stack();
		}
		output = r.output();
		if (r.terminated() && !completed) {
			completed = true;
			accepted = r.accepted();
			justTerminated = true;
		}
	}

	public void forward() {
		justTerminated = false;
		if (live) {
			if (!(completed && visitedIndex == visited.size() - 1)) {
				StepResult r = model.stepForward();
				apply(r);
				liveState = r.state();
			}

			if (visitedIndex == visited.size() - 1) {
				if (completed) {
					return;
				}
				visited.add(liveState);
				visitedIndex += 1;
			} else {
				if (visitedIndex < visited.size() - 1) {
					visitedIndex += 1;
				}
			}
			remainingInput = initialInput.substring(visitedIndex);
		}
	}

	public void backward() {
		justTerminated = false;
		if (live) {
			if (visitedIndex > 0) {
				visitedIndex--;
				remainingInput = initialInput.substring(visitedIndex);
				// The machine rewinds itself and reports where it landed, rather than being told.
				StepResult r = model.stepBackward();
				apply(r);
				liveState = r.state();
			}
		}
	}

	public boolean isLive() {
		return live;
	}

	/**
	 * True on the single step that reached a verdict, so the caller can raise a notification once.
	 */
	public boolean justTerminated() {
		return justTerminated;
	}

	/**
	 * True once the machine has reached a verdict and we are standing at that point in the walk.
	 */
	public boolean isAtVerdict() {
		return completed && visitedIndex == visited.size() - 1;
	}

	public boolean isAccepted() {
		return accepted;
	}

	public Integer getLiveState() {
		return liveState;
	}

	public String getRemainingInput() {
		return remainingInput;
	}

	public String getStack() {
		return stack;
	}

	public String getOutput() {
		return output;
	}
}
