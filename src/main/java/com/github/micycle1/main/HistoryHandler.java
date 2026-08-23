package com.github.micycle1.main;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;

import com.github.micycle1.commands.Command;
import com.github.micycle1.main.PFLAP.PApplet;

/**
 * Undo/redo. Commands are buffered by the UI and executed from the sketch's draw loop, against the
 * {@link AppContext} this handler was built with.
 */
public final class HistoryHandler {

	private final AppContext context;

	private int historyStateIndex = -1;
	private final ArrayList<Command> history = new ArrayList<>();
	private final Queue<Command> pendingExecute = new LinkedList<>();

	public HistoryHandler(AppContext context) {
		this.context = context;
	}

	public void reset() {
		history.clear();
		pendingExecute.clear();
		historyStateIndex = -1;
		// PApplet.historyList.update(); todo
	}

	public void buffer(Command c) {
		pendingExecute.add(c);
	}

	protected void executeBufferedCommands() {
		if (!(pendingExecute.isEmpty())) {
			PApplet.controller.setUndoEnable(true);
			if (historyStateIndex != history.size() - 1) {
				// if index not at end clear history from then
				for (int i = history.size() - 1; i > historyStateIndex; i--) {
					history.remove(i);
				}
			}

			while (!(pendingExecute.isEmpty())) {
				pendingExecute.peek().execute(context);
				history.add(pendingExecute.poll());
				historyStateIndex += 1;
			}
			PApplet.historyList.update();
		}
	}

	public void undo() {
		if (historyStateIndex > -1) { // can undo first command
			history.get(historyStateIndex).undo(context);
			historyStateIndex -= 1;
			PApplet.controller.setRedoEnable(true);
		} else {
			PApplet.controller.setUndoEnable(false);
		}
	}

	public void redo() {
		if (historyStateIndex <= history.size() - 2) { // if not at end of history
			historyStateIndex += 1;
			history.get(historyStateIndex).execute(context);
			PApplet.controller.setUndoEnable(true);
		} else {
			PApplet.controller.setRedoEnable(false);
		}
	}

	protected void movetoIndex(int index) {
		// The reachable range is [-1, size-1]: -1 is "everything undone", size-1 "everything done".
		// This used to allow size+1, and asking to move past the end looped forever, because redo()
		// stops advancing the index once it runs out of history.
		if (index < -1 || index >= history.size()) {
			return;
		}

		if (index > historyStateIndex) {
			while (index > historyStateIndex) {
				redo();
			}
		} else {
			if (index < historyStateIndex) {
				while (index < historyStateIndex) {
					undo();
				}
			}
		}
	}

	/**
	 * Whether there is a command to undo. The index sits at -1 when the history is fully unwound.
	 */
	public boolean canUndo() {
		return historyStateIndex > -1;
	}

	/**
	 * Whether there is a command to redo -- that is, whether the index is short of the end.
	 */
	public boolean canRedo() {
		return historyStateIndex < history.size() - 1;
	}

	public int getHistoryStateIndex() {
		return historyStateIndex;
	}

	protected ArrayList<Command> export() {
		return history;
	}

}
