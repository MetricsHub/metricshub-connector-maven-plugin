package org.metricshub.maven.plugin.connector.producer;

/*-
 * ╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲
 * MetricsHub Connector Maven Plugin
 * ჻჻჻჻჻჻
 * Copyright (C) 2023 MetricsHub
 * ჻჻჻჻჻჻
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 * ╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱╲╱
 */

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.commonmark.Extension;
import org.commonmark.ext.gfm.tables.TablesExtension;
import org.commonmark.node.AbstractVisitor;
import org.commonmark.node.Document;
import org.commonmark.node.Heading;
import org.commonmark.node.Link;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.html.HtmlRenderer;

/**
 * Documentation of a connector, from its Markdown file.
 *
 * @param lead     The HTML of the text above the first level-2 heading
 * @param sections The HTML of the rest of the document
 */
public record ConnectorDocumentation(String lead, String sections) {
	/**
	 * Link to the Markdown file of another connector: <code>[Linux System](../../system/Linux/Linux.md)</code>
	 */
	private static final Pattern CONNECTOR_LINK_PATTERN = Pattern.compile("(?:[\\w.-]+/)*([\\w-]+)\\.md");

	private static final List<Extension> EXTENSIONS = List.of(TablesExtension.create());

	private static final Parser PARSER = Parser.builder().extensions(EXTENSIONS).build();

	private static final HtmlRenderer RENDERER = HtmlRenderer.builder().extensions(EXTENSIONS).escapeHtml(true).build();

	/**
	 * Parses the documentation of a connector.
	 *
	 * @param markdown The Markdown text
	 * @return a new {@link ConnectorDocumentation}
	 */
	public static ConnectorDocumentation parse(final String markdown) {
		final Node document = PARSER.parse(markdown);
		document.accept(new ConnectorLinkVisitor());

		// Move the lead to its own document
		final Node lead = new Document();
		Node node = document.getFirstChild();
		while (node != null && !(node instanceof Heading heading && heading.getLevel() == 2)) {
			final Node next = node.getNext();
			lead.appendChild(node);
			node = next;
		}

		return new ConnectorDocumentation(RENDERER.render(lead), RENDERER.render(document));
	}

	/**
	 * Replaces the links to the other connectors with links to their HTML page.
	 */
	private static class ConnectorLinkVisitor extends AbstractVisitor {

		@Override
		public void visit(final Link link) {
			final Matcher matcher = CONNECTOR_LINK_PATTERN.matcher(link.getDestination());
			if (matcher.matches()) {
				link.setDestination(SinkHelper.buildPageFilename(matcher.group(1)));
			}
			visitChildren(link);
		}
	}
}
