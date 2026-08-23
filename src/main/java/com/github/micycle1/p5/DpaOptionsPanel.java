package com.github.micycle1.p5;

import controlP5.CallbackEvent;
import controlP5.CallbackListener;
import controlP5.Toggle;

import com.github.micycle1.main.Functions;
import com.github.micycle1.main.PFLAP;
import com.github.micycle1.automaton.AutomatonModel;

/**
 * The acceptance-mode toggles for a DPA. These used to be static fields of the DPA machine class,
 * which made the machine depend on a live controlP5 environment. The widgets live here now and write
 * plain {@link com.github.micycle1.automaton.DpaOptions DpaOptions} into the model; the machine reads
 * that data.
 * <p>
 * At least one mode is always selected: turning one off turns the other on.
 */
public final class DpaOptionsPanel {

	private final Toggle acceptByStackEmpty, acceptByAcceptState;
	private final AutomatonModel model;

	public DpaOptionsPanel(AutomatonModel model) {
		this.model = model;
		// @formatter:off
		acceptByStackEmpty =
				PFLAP.cp5.addToggle("Accept by\nEmpty Stack")
				.setValue(model.getDpaOptions().acceptByEmptyStack())
				.setColorLabel(0)
				.setPosition(5, 5)
				.setWidth(80)
				.setColorActive(Functions.colorToRGB(0, 200, 0))
				.setColorBackground(Functions.colorToRGB(200, 0, 0))
				.setColorForeground(Functions.colorToRGB(0, 50, 0))
				;
		acceptByAcceptState =
				PFLAP.cp5.addToggle("Accept by\nAccepting State")
				.setValue(model.getDpaOptions().acceptByAcceptingState())
				.setColorLabel(0)
				.setPosition(5, 55)
				.setWidth(80)
				.setColorActive(Functions.colorToRGB(0, 200, 0))
				.setColorBackground(Functions.colorToRGB(200, 0, 0))
				.setColorForeground(Functions.colorToRGB(0, 50, 0))
				;
		// @formatter:on
		acceptByStackEmpty.addCallback(new CallbackListener() {
			@Override
			public void controlEvent(CallbackEvent event) {
				if (event.getAction() == 100) {
					if (!acceptByAcceptState.getBooleanValue() && !acceptByStackEmpty.getBooleanValue()) {
						acceptByAcceptState.toggle();
					}
					publish();
				}
			}
		});
		acceptByAcceptState.addCallback(new CallbackListener() {
			@Override
			public void controlEvent(CallbackEvent event) {
				if (event.getAction() == 100) {
					if (!acceptByAcceptState.getBooleanValue() && !acceptByStackEmpty.getBooleanValue()) {
						acceptByStackEmpty.toggle();
					}
					publish();
				}
			}
		});
		publish();
	}

	/**
	 * Writes the widget state into the model, preserving the initial stack symbol.
	 */
	private void publish() {
		model.setDpaOptions(model.getDpaOptions().withAcceptByEmptyStack(acceptByStackEmpty.getBooleanValue())
				.withAcceptByAcceptingState(acceptByAcceptState.getBooleanValue()));
	}

	public void hide() {
		acceptByStackEmpty.hide();
		acceptByAcceptState.hide();
	}

	public void show() {
		syncFromModel();
		acceptByStackEmpty.show();
		acceptByAcceptState.show();
	}

	/**
	 * Pulls the widgets back in line with the model, after a reset restored the option defaults or a
	 * load replaced them.
	 */
	public void syncFromModel() {
		acceptByStackEmpty.setValue(model.getDpaOptions().acceptByEmptyStack());
		acceptByAcceptState.setValue(model.getDpaOptions().acceptByAcceptingState());
	}
}
