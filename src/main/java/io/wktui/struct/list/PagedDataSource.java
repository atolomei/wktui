package io.wktui.struct.list;

import java.io.Serializable;
import java.util.List;

import org.apache.wicket.model.IDetachable;
import org.apache.wicket.model.IModel;

/**
 * Page-oriented data source used by {@link PagedListPanel}.
 * <p>
 * The implementation (owned by the caller) is responsible for applying the
 * current search and sort criteria. The panel only asks for windows of data.
 * </p>
 *
 * @param <T> item type
 */
public interface PagedDataSource<T> extends IDetachable, Serializable {

	/** value returned by {@link #size()} when the total is not known */
	public static final long UNKNOWN_SIZE = -1;

	/**
	 * @param offset zero based index of the first item
	 * @param limit  max number of items to return
	 */
	List<T> fetch(long offset, long limit);

	/**
	 * Total number of items matching the current criteria, or
	 * {@link #UNKNOWN_SIZE}. When unknown the panel shows previous/next only.
	 */
	default long size() {
		return UNKNOWN_SIZE;
	}

	/** wraps an item into a model */
	IModel<T> model(T item);

	@Override
	default void detach() {
	}
}
