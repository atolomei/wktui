package io.wktui.struct.list;

import java.io.Serializable;
import java.util.List;

import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

public  class PagedList<T extends Serializable> implements PagedDataSource<T> {

	private static final long serialVersionUID = 1L;

	private List<T> list;
	
	
	public PagedList(List<T> list) {
		this.list = list;
	}
	
	@Override
	public List<T> fetch(long offset, long limit) {
		return list.subList((int) offset, (int) limit);
	}

	@Override
	public IModel<T> model(T item) {
		return Model.of(item);
	}


}
