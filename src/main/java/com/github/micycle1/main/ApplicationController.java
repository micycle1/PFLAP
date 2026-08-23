package com.github.micycle1.main;

import com.github.micycle1.automaton.AutomatonModel;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.automaton.ModelSnapshot;
import com.github.micycle1.automaton.RunResult;
import com.github.micycle1.automaton.StepSession;
import com.github.micycle1.p5.DpaOptionsPanel;
import com.github.micycle1.p5.Notification;
import com.github.micycle1.transitionView.View;
import com.github.micycle1.transitionView.ViewLayout;

/**
 * The composition root: the one place that knows about both the automaton and the UI that edits it.
 * It owns the model, the view, the undo history and the machine-specific option panels, and wires
 * them together.
 * <p>
 * Everything else asks this for what it needs, rather than reaching into global statics.
 */
public final class ApplicationController implements AppContext {

	private final AutomatonModel model = new AutomatonModel();
	private final View view;
	private final HistoryHandler history;
	private final DpaOptionsPanel dpaOptionsPanel;
	private final StepSession stepSession = new StepSession(model);

	private MachineType type;

	public ApplicationController(processing.core.PApplet sketch, MachineType type) {
		this.type = type;
		// history before view: View resolves it lazily, but keeping construction order honest
		// avoids handing out a half-built context.
		this.history = new HistoryHandler(this);
		this.view = new View(sketch, this);
		model.addListener(view);
		model.reset(type.create(model));
		// Must be built after PFLAP.cp5 exists.
		this.dpaOptionsPanel = new DpaOptionsPanel(model);
		this.dpaOptionsPanel.hide();
	}

	@Override
	public AutomatonModel model() {
		return model;
	}

	@Override
	public View view() {
		return view;
	}

	/**
	 * The kind of machine currently being edited.
	 */
	public MachineType type() {
		return type;
	}

	@Override
	public HistoryHandler history() {
		return history;
	}

	public StepSession stepSession() {
		return stepSession;
	}

	/**
	 * Clears the automaton and installs a fresh machine of the given type.
	 */
	public void reset(MachineType type) {
		this.type = type;
		view.reset();
		history.reset();
		dpaOptionsPanel.hide();
		model.reset(type.create(model));
		if (type == MachineType.DPA) {
			dpaOptionsPanel.show();
		}
	}

	/**
	 * Runs the machine to completion and tells the user what happened. The model itself raises no
	 * notifications; presenting a result is the application's job.
	 */
	public void runMachine(String input) {
		present(model.run(input));
	}

	/**
	 * Writes the automaton and its layout. Undo history is not saved -- see {@link SaveFile}.
	 */
	public void save(String path) {
		try (ObjectOutputStream out = new ObjectOutputStream(new FileOutputStream(path))) {
			out.writeObject(new SaveFile(ModelSnapshot.of(type, model), view.exportLayout()));
		} catch (IOException e) {
			Notification.addNotification("Saving Failed", "Could not save the machine file.");
			System.err.println(e.getMessage());
		}
	}

	/**
	 * Replaces the current automaton with one read from disk.
	 */
	public void load(String path) {
		PFLAP.p.noLoop();
		try (ObjectInputStream in = new ObjectInputStream(new FileInputStream(path))) {
			SaveFile file = (SaveFile) in.readObject();
			// Before reset(), which is destructive: a file that fails this leaves the user's
			// current machine exactly as it was.
			file.validate();
			ModelSnapshot snapshot = file.model();
			ViewLayout layout = file.layout();

			// Layout first: the view's rebuild asserts that every model state has a graphical node,
			// and restoring the snapshot fires those events.
			reset(snapshot.type());
			view.applyLayout(layout);
			snapshot.restore(model);
			// The snapshot's DPA options replaced the defaults reset() installed.
			dpaOptionsPanel.syncFromModel();
		} catch (InvalidClassException | ClassCastException e) {
			Notification.addNotification("Loading Failed",
					"Could not load the machine file: it is damaged, or was saved by a different version of PFLAP.");
			System.err.println(e.getMessage());
		} catch (IOException | ClassNotFoundException e) {
			Notification.addNotification("Loading Failed", "Could not load the machine file (IO Error).");
		} finally {
			PFLAP.p.loop();
		}
	}

	private void present(RunResult result) {
		switch (result.outcome()) {
			case SUCCESS :
				Notification.addNotification(Consts.notificationData.machineAccepted);
				break;
			case NOTACCEPTING :
				Notification.addNotification(Consts.notificationData.machineRejected);
				break;
			case FAIL :
				if (type.isTransducer() && !result.output().isEmpty()) {
					Notification.addNotification("Machine Failed",
							"The machine could not consume the whole input. Output so far: " + result.output());
				} else {
					Notification.addNotification(Consts.notificationData.machineFailed);
				}
				break;
			case COMPLETE :
				// Transducers (Mealy/Moore) have no accept/reject, only an output tape.
				if (type.isTransducer()) {
					Notification.addNotification("Machine Terminated",
							"The machine terminated with output: " + result.output());
				}
				break;
			default :
				break;
		}
	}
}
