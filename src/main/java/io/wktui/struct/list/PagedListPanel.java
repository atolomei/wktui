package io.wktui.struct.list;

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.navigation.paging.AjaxPagingNavigator;
import org.apache.wicket.event.Broadcast;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.navigation.paging.IPageable;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;

import io.wktui.error.ErrorPanel;
import io.wktui.event.SimpleAjaxWicketEvent;
import wktui.base.BasePanel;
import wktui.base.InvisiblePanel;
import wktui.base.LabelPanel;
import wktui.base.NumberFormatter;

/**
 * List panel for server-side paginated data sources whose result set does not
 * fit in memory. Only the current page is held (and only for the request).
 * Search and sort are managed by the caller through the
 * {@link PagedDataSource}; after changing criteria the caller invokes
 * {@link #refresh(AjaxRequestTarget, boolean)}.
 *
 * @param <T> item type
 */
public class PagedListPanel<T> extends BasePanel {

	private static final long serialVersionUID = 1L;

	public static final int DEFAULT_PAGE_SIZE = 30;

	/** event name fired (BUBBLE) when the current page changes */
	public static final String PAGE_CHANGED = "paged-list-page-changed";

	private final PagedDataSource<T> source;

	private IModel<String> title;
	private int pageSize = DEFAULT_PAGE_SIZE;
	private long currentPage = 0;
	private boolean hasExpander = false;
	private boolean border = true;
	private ListPanelMode mode = ListPanelMode.TITLE;

	private WebMarkupContainer titleContainer;
	private WebMarkupContainer frame;
	private WebMarkupContainer listItemContainer;
	private WebMarkupContainer navContainer;
	private WebMarkupContainer prevNextContainer;
	private AjaxPagingNavigator navigator;
	private ListView<IModel<T>> listView;

	/** current page, loaded lazily once per request */
	private final LoadableDetachableModel<Page<T>> pageModel = new LoadableDetachableModel<Page<T>>() {
		private static final long serialVersionUID = 1L;

		@Override
		protected Page<T> load() {
			return loadPage();
		}
	};

	/** total, queried at most once per request */
	private final LoadableDetachableModel<Long> totalModel = new LoadableDetachableModel<Long>() {
		private static final long serialVersionUID = 1L;

		@Override
		protected Long load() {
			return Long.valueOf(source.size());
		}
	};

	/** Adapter so the standard Wicket navigator can drive the panel. */
	private final IPageable pageable = new IPageable() {
		private static final long serialVersionUID = 1L;

		@Override
		public long getCurrentPage() {
			return currentPage;
		}

		@Override
		public void setCurrentPage(long page) {
			PagedListPanel.this.setCurrentPage(page);
		}

		@Override
		public long getPageCount() {
			return PagedListPanel.this.getPageCount();
		}
	};

	/** Immutable holder of a loaded page. */
	private static class Page<T> implements java.io.Serializable {
		private static final long serialVersionUID = 1L;
		final List<IModel<T>> items;
		final boolean hasNext;

		Page(List<IModel<T>> items, boolean hasNext) {
			this.items = items;
			this.hasNext = hasNext;
		}
	}

	public PagedListPanel(String id, PagedDataSource<T> source) {
		super(id);
		this.source = source;
		setOutputMarkupId(true);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		this.titleContainer = new WebMarkupContainer("title-container");
		this.titleContainer.setOutputMarkupId(true);
		if (this.title == null) {
			this.titleContainer.setVisible(false);
			this.titleContainer.add(new InvisiblePanel("title"));
		} else {
			Label l = new Label("title", this.title);
			l.setEscapeModelStrings(false);
			this.titleContainer.add(l);
		}
		add(this.titleContainer);

		this.frame = new WebMarkupContainer("frame");
		this.frame.setOutputMarkupId(true);
		add(this.frame);

		this.listItemContainer = new WebMarkupContainer("list-items-container");
		this.listItemContainer.setOutputMarkupId(true);
		this.frame.add(this.listItemContainer);

		addListView();
		addNavigation();

		this.frame.add(new InvisiblePanel("bottom"));
	}

	private void addListView() {

		this.listView = new ListView<IModel<T>>("list-items", new LoadableDetachableModel<List<IModel<T>>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<IModel<T>> load() {
				return pageModel.getObject().items;
			}
		}) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<IModel<T>> item) {
				item.add(AttributeModifier.replace("class", getListGroupItemCss()));
				IModel<T> m = item.getModelObject();
				if (hasExpander()) {
					Panel main = getListItemPanel(m);
					item.add(new ListItemExpanderPanel<T>("row-element", m, main) {
						private static final long serialVersionUID = 1L;

						public WebMarkupContainer getExpandedPanel() {
							return PagedListPanel.this.getListItemExpandedPanel(m, getListPanelMode());
						}
					});
				} else
					item.add(getListItemPanel(m));
				item.setOutputMarkupId(true);
			}
		};
		this.listView.setOutputMarkupId(true);
		this.listItemContainer.add(this.listView);

		this.listItemContainer.add(new ErrorPanel("noItems", null, getLabel("no-items")) {
			private static final long serialVersionUID = 1L;

			public boolean isVisible() {
				return pageModel.getObject().items.isEmpty();
			}

			@Override
			public String getCss() {
				return "pt-2 pb-2 mb-0 alert border rounded-top-0";
			}
		});

		this.listItemContainer.add(new AttributeModifier("class", this.mode.getCss()));
	}

	private void addNavigation() {

		this.navContainer = new WebMarkupContainer("nav-container") {
			private static final long serialVersionUID = 1L;

			public boolean isVisible() {
				return isNavigationNeeded();
			}
		};
		this.navContainer.setOutputMarkupId(true);
		this.frame.add(this.navContainer);

		// known total: numbered navigator
		this.navigator = new AjaxPagingNavigator("navigator", this.pageable) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return isTotalKnown() && getPageCount() > 1;
			}

			@Override
			protected void onAjaxEvent(AjaxRequestTarget target) {
				onPageChanged(target);
			}
		};
		this.navContainer.add(this.navigator);

		// unknown total: previous / next
		this.prevNextContainer = new WebMarkupContainer("prev-next") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !isTotalKnown();
			}
		};
		this.navContainer.add(this.prevNextContainer);

		this.prevNextContainer.add(new AjaxLink<Void>("prev") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				setCurrentPage(currentPage - 1);
				onPageChanged(target);
			}

			@Override
			public boolean isEnabled() {
				return currentPage > 0;
			}
		});

		this.prevNextContainer.add(new AjaxLink<Void>("next") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				setCurrentPage(currentPage + 1);
				onPageChanged(target);
			}

			@Override
			public boolean isEnabled() {
				return pageModel.getObject().hasNext;
			}
		});

		this.prevNextContainer.add(new Label("page", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				return String.valueOf(currentPage + 1);
			}
		}));

		this.navContainer.add(new Label("total", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				return isTotalKnown() ? NumberFormatter.formatNumber(Long.valueOf(getTotal())) : "";
			}
		}) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return isTotalKnown();
			}
		});
	}

	/* ---------------- page loading ---------------- */

	private Page<T> loadPage() {

		long offset = currentPage * pageSize;

		// when the total is unknown ask for one extra item to detect "has next"
		boolean known = isTotalKnown();
		long limit = known ? pageSize : pageSize + 1L;

		List<T> data = this.source.fetch(offset, limit);
		if (data == null)
			data = new ArrayList<T>();

		boolean hasNext = known ? (offset + data.size() < getTotal()) : data.size() > pageSize;

		List<IModel<T>> models = new ArrayList<IModel<T>>();
		int max = Math.min(data.size(), pageSize);
		for (int i = 0; i < max; i++)
			models.add(this.source.model(data.get(i)));

		return new Page<T>(models, hasNext);
	}

	private boolean isNavigationNeeded() {
		if (isTotalKnown())
			return getPageCount() > 1;
		return currentPage > 0 || pageModel.getObject().hasNext;
	}

	/* ---------------- public API ---------------- */

	/** @return true if the data source reports the total count */
	public boolean isTotalKnown() {
		return totalModel.getObject().longValue() >= 0;
	}

	public long getTotal() {
		return totalModel.getObject().longValue();
	}

	public long getPageCount() {
		if (!isTotalKnown())
			return currentPage + (pageModel.getObject().hasNext ? 2 : 1);
		return Math.max(1, (getTotal() + pageSize - 1) / pageSize);
	}

	public long getCurrentPage() {
		return currentPage;
	}

	/** may be called by the caller to restore state (e.g. from a URL parameter) */
	public void setCurrentPage(long page) {
		long p = Math.max(0, page);
		if (isTotalKnown())
			p = Math.min(p, getPageCount() - 1);
		if (p != this.currentPage) {
			this.currentPage = p;
			this.pageModel.detach();
		}
	}

	/**
	 * To be called by the owner after changing search/sort criteria.
	 * 
	 * @param resetPage go back to the first page
	 */
	public void refresh(AjaxRequestTarget target, boolean resetPage) {
		this.pageModel.detach();
		this.totalModel.detach();
		if (resetPage)
			this.currentPage = 0;
		if (target != null) {
			target.add(this.frame);
			target.add(this.titleContainer);
		}
	}

	public void setPageSize(int pageSize) {
		if (pageSize < 1)
			throw new IllegalArgumentException("pageSize must be > 0");
		this.pageSize = pageSize;
		this.pageModel.detach();
	}

	public int getPageSize() {
		return this.pageSize;
	}

	public void setTitle(IModel<String> title) {
		this.title = title;
	}

	public IModel<String> getTitle() {
		return this.title;
	}

	public void setListPanelMode(ListPanelMode mode) {
		this.mode = mode;
		if (this.listItemContainer != null)
			this.listItemContainer.add(new AttributeModifier("class", mode.getCss()));
	}

	public ListPanelMode getListPanelMode() {
		return this.mode;
	}

	public boolean hasExpander() {
		return this.hasExpander;
	}

	public void setHasExpander(boolean b) {
		this.hasExpander = b;
	}

	public void setBorder(boolean b) {
		this.border = b;
	}

	public boolean isBorder() {
		return this.border;
	}

	/* ---------------- extension points (same as ListPanel) ---------------- */

	public IModel<String> getItemLabel(IModel<T> model) {
		return new Model<String>(String.valueOf(model.getObject()));
	}

	protected String getListGroupItemCss() {
		return "list-group-item " + (isBorder() ? "" : " border-0");
	}

	protected WebMarkupContainer getListItemExpandedPanel(IModel<T> model, ListPanelMode mode) {
		return new LabelPanel("expanded-panel", new Model<String>(String.valueOf(model.getObject())));
	}

	protected Panel getListItemPanel(IModel<T> model) {
		return getListItemPanel(model, getListPanelMode());
	}

	protected Panel getListItemPanel(IModel<T> modelObject, ListPanelMode mode) {
		return new ListItemPanel<T>("row-element", modelObject, mode) {
			private static final long serialVersionUID = 1L;

			public IModel<String> getLabel() {
				return PagedListPanel.this.getItemLabel(modelObject);
			}

			protected void onClick() {
				PagedListPanel.this.onClick(modelObject);
			}
		};
	}

	protected void onClick(IModel<T> model) {
	}

	/** refreshes the list and notifies the owner so it can persist the page */
	protected void onPageChanged(AjaxRequestTarget target) {
		target.add(this.frame);
		send(this, Broadcast.BUBBLE, new SimpleAjaxWicketEvent(PAGE_CHANGED, target, String.valueOf(currentPage)));
	}

	@Override
	public void onDetach() {
		super.onDetach();
		this.pageModel.detach();
		this.totalModel.detach();
		this.source.detach();
		if (this.title != null)
			this.title.detach();
	}
}
