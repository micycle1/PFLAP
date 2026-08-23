package com.github.micycle1.main;

import com.github.micycle1.automaton.AutomatonModel;
import com.github.micycle1.automaton.MachineFactory;
import com.github.micycle1.automaton.MachineType;
import com.github.micycle1.automaton.RunResult;
import com.github.micycle1.automaton.StepSession;
import com.github.micycle1.p5.DpaOptionsPanel;
import com.github.micycle1.p5.Notification;
import com.github.micycle1.transitionView.View;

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
		model.reset(MachineFactory.create(type, model));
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

	@Override
	public MachineType type() {
		return type;
	}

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
		model.reset(MachineFactory.create(type, model));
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

	private void present(RunResult result) {
		switch (result.outcome()) {
			case SUCCESS :
				Notification.addNotification(Consts.notificationData.machineAccepted);
				break;
			case NOTACCEPTING :
				Notification.addNotification(Consts.notificationData.machineRejected);
				break;
			case FAIL :
				Notification.addNotification(Consts.notificationData.machineFailed);
				break;
			case COMPLETE :
				// Transducers (Mealy/Moore) have no accept/reject, only an output tape.
				Notification.addNotification("Machine Terminated",
						"The machine terminated with output: " + result.output());
				break;
			default :
				break;
		}
	}
}
