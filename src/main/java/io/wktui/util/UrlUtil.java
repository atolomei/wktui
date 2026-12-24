package io.wktui.util;

import org.apache.wicket.request.cycle.RequestCycle;

/**
 * URL helpers for apps deployed under a servlet context path (base path), e.g.
 * https://host/jurisprudencia/.
 */
public class UrlUtil {

	private UrlUtil() {
	}

	/**
	 * Prefixes a root-relative URL ("/users") with the servlet context path (e.g.
	 * "/jurisprudencia"). Anchors ("#"), absolute URLs (http://...), "//host" URLs,
	 * URLs that already include the context path and null are returned unchanged.
	 * When the app runs at "/" the URL is also returned unchanged.
	 */
	public static String resolve(String url) {
		if (url == null || !url.startsWith("/") || url.startsWith("//"))
			return url;

		RequestCycle rc = RequestCycle.get();
		if (rc == null)
			return url;

		String ctx = rc.getRequest().getContextPath();
		if (ctx == null || ctx.isEmpty() || ctx.equals("/"))
			return url;

		if (url.equals(ctx) || url.startsWith(ctx + "/"))
			return url;

		return ctx + url;
	}
}
