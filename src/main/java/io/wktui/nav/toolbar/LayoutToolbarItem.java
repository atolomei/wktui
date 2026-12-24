package io.wktui.nav.toolbar;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.link.AbstractLink;
import org.apache.wicket.model.IModel;

public abstract class LayoutToolbarItem<T> extends ButtonToolbarItem<T> {

	private static final long serialVersionUID = 1L;

	private AjaxLink<T> link;

	
	private String oneColumnClass = "col-12";
	private String twoColumnsClass = "col-12";

	
	
	public LayoutToolbarItem() {
		super("item");
	}

	public LayoutToolbarItem(String id) {
		super(id);
	}

	public LayoutToolbarItem(String id, IModel<String> title) {
		super(id, title);
	}

	public LayoutToolbarItem(IModel<String> title) {
		super("item", title);
	}

	public LayoutToolbarItem(String id, IModel<T> model, IModel<String> title) {
		super(id, model, title);
	}

	public LayoutToolbarItem(IModel<T> model, IModel<String> title) {
		super("item", model, title);
	}

	@Override
	protected AbstractLink createLink() {

		this.link = new AjaxLink<T>("link", getModel()) {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				LayoutToolbarItem.this.onCick(target);
			}
		};

		this.link.setOutputMarkupId(true);

		return this.link;
	}

	protected abstract void onCick(AjaxRequestTarget target);

}
