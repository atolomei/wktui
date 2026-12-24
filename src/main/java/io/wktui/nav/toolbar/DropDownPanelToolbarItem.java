package io.wktui.nav.toolbar;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxEventBehavior;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;

/**
 * Toolbar item with a dropdown whose content is a Panel. The panel is created
 * lazily, only once, the first time the user clicks the button.
 */
public abstract class DropDownPanelToolbarItem<T> extends ToolbarItem {

	private static final long serialVersionUID = 1L;

	private static final String PANEL_ID = "panel";

	private IModel<T> model;
	private IModel<String> title;

	private WebMarkupContainer button;
	private WebMarkupContainer panelContainer;
	private Panel panel;

	public DropDownPanelToolbarItem(String id) {
		super(id);
		super.setAlign(Align.TOP_RIGHT);
	}

	public DropDownPanelToolbarItem(String id, Align align) {
		super(id);
		super.setAlign(align);
	}

	public DropDownPanelToolbarItem(String id, IModel<T> model, Align align) {
		super(id);
		this.model = model;
		super.setAlign(align);
	}

	public DropDownPanelToolbarItem(String id, IModel<T> model, IModel<String> label, Align align) {
		super(id);
		this.model = model;
		this.title = label;
		super.setAlign(align);
	}

	/**
	 * Creates the internal panel. Called only once, on the first click. The panel
	 * must use the given id.
	 */
	protected abstract Panel createPanel(String id);

	protected String getButtonCss() {
		return "btn btn-sm btn-outline-neutral mt-1 ms-1 me-1 dropdown-toggle";
	}

	public IModel<T> getModel() {
		return this.model;
	}

	public void setTitle(IModel<String> label) {
		this.title = label;
	}

	public IModel<String> getTitle() {
		return this.title;
	}

	/** null until the user clicks the button the first time */
	public Panel getPanel() {
		return panel;
	}

	@Override
	public void onDetach() {
		super.onDetach();
		
		if (model != null)
			model.detach();
		
		if (title != null)
			title.detach();
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		button = new WebMarkupContainer("button");
		button.setOutputMarkupId(true);
		button.add(new AttributeModifier("class", getButtonCss()));
		button.add(new AjaxEventBehavior("click") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onEvent(AjaxRequestTarget target) {
				onButtonClick(target);
			}
		});
		add(button);

		WebMarkupContainer icon = new WebMarkupContainer("icon");
		if (getIconCss() != null)
			icon.add(new AttributeModifier("class", getIconCss() + (getTitle() != null ? " me-1" : "")));
		icon.setVisible(getIconCss() != null);
		button.add(icon);

		Label label = new Label("label", getTitle()) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return getTitle() != null;
			}
		};
		label.setEscapeModelStrings(false);
		button.add(label);

		WebMarkupContainer menu = new WebMarkupContainer("dropdownMenu");
		add(menu);

		panelContainer = new WebMarkupContainer("panelContainer");
		panelContainer.setOutputMarkupId(true);
		menu.add(panelContainer);

		// placeholder until the panel is created
		panelContainer.add(new WebMarkupContainer(PANEL_ID).setVisible(false));
	}

	private void onButtonClick(AjaxRequestTarget target) {
		if (panel != null)
			return;
		panel = createPanel(PANEL_ID);
		panelContainer.addOrReplace(panel);
		target.add(panelContainer);

		// the dropdown was opened (and positioned by Popper) while it was empty:
		// recompute its position now that the content has been rendered
		target.appendJavaScript("setTimeout(function(){var b=document.getElementById('" + button.getMarkupId() + "');"
				+ "if(b&&window.bootstrap&&bootstrap.Dropdown){var d=bootstrap.Dropdown.getInstance(b);if(d)d.update();}},0);");
	}
}
