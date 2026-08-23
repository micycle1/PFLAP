package com.github.micycle1.main;

import static com.github.micycle1.main.PFLAP.p;

import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;

import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.commands.Command;
import com.github.micycle1.commands.setColorBackground;
import com.github.micycle1.commands.setColorState;
import com.github.micycle1.commands.setColorStateSelected;
import com.github.micycle1.commands.setColorTransition;
import com.github.micycle1.main.PFLAP.PApplet;
import com.github.micycle1.p5.Notification;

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
		if (index > history.size() + 1 || index < -1) {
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

	public int getHistoryStateIndex() {
		return historyStateIndex;
	}

	protected ArrayList<Command> export() {
		return history;
	}

	public void saveHistory(String path) {
		try {
			ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(path));
			ArrayList<Command> liveHistory = new ArrayList<>();
			for (int i = history.size() - historyStateIndex - 1; i < history.size(); i++) {
				if (!(history.get(i) instanceof setColorBackground
						|| history.get(i) instanceof setColorState
						|| history.get(i) instanceof setColorStateSelected
						|| history.get(i) instanceof setColorTransition)) {
					liveHistory.add(history.get(i)); // don't save color changes
				}
			}
			Object[] objects = new Object[]{liveHistory, PApplet.view.save(), PFLAP.mode};
			out.writeObject(objects);
			out.close();
		} catch (IOException e) {
			Notification.addNotification("Saving Failed", "Could not save the machine file.");
			System.err.println(e.getMessage());
		}
	}

	@SuppressWarnings("unchecked")
	public void loadHistory(String path) {
		try {
			p.noLoop();
			ObjectInputStream in = new ObjectInputStream(new FileInputStream(path));
			Object[] data = (Object[]) in.readObject();
			PFLAP.mode = (MachineType) data[2];
			PApplet.reset();
			PApplet.view.load(data[1]); // p5 states
			history.addAll((ArrayList<Command>) data[0]);
			history.forEach(c -> c.execute(context));
			historyStateIndex = history.size() - 1;
			// PApplet.historyList.update(); todo
			context.model().setnextStateID(context.model().nStates());
			in.close();
		} catch (InvalidClassException e) {
			Notification.addNotification("Loading Failed",
					"Could not load the machine file. (You are attempting to load a save from a different version of PFLAP).");
		} catch (IOException | ClassNotFoundException e) {
			Notification.addNotification("Loading Failed", "Could not load the machine file (IO Error).");
		}
		p.loop();
	}
}
