package io.wktui.nav.toolbar;

import org.apache.wicket.markup.html.panel.Panel;

import wktui.base.InvisiblePanel;

public class BreadcrumbToolbarItem extends ToolbarItem {

	
	private static final long serialVersionUID = 1L;
	Panel bc;

	public BreadcrumbToolbarItem(String id, Panel bc) {
		super(id);
		
		this.bc=bc;
	}
	
	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		
		if (this.bc==null)
			this.bc = new InvisiblePanel("breadcrumb");
		add(bc);

		
	}

}
