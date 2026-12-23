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

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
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
 * Information of a connector: a Markdown document, with the short description of the connector in its front matter.
 * A text without front matter is both the short description and the document.
 *
 * @param description The short description, on one line
 * @param lead        The HTML of the text above the first level-2 heading
 * @param sections    The HTML of the rest of the document
 */
public record ConnectorInformation(String description, String lead, String sections) {
	/**
	 * The YAML front matter of a Markdown document
	 */
	private static final Pattern FRONT_MATTER_PATTERN = Pattern.compile(
		"^---\\R(.*?)^---$",
		Pattern.DOTALL | Pattern.MULTILINE
	);

	/**
	 * Link to the page of another connector: <code>[Linux System](Linux.md)</code>
	 */
	private static final Pattern CONNECTOR_LINK_PATTERN = Pattern.compile("([\\w-]+)\\.md");

	private static final ObjectMapper YAML_MAPPER = new ObjectMapper(new YAMLFactory());

	private static final List<Extension> EXTENSIONS = List.of(TablesExtension.create());

	private static final Parser PARSER = Parser.builder().extensions(EXTENSIONS).build();

	private static final HtmlRenderer RENDERER = HtmlRenderer.builder().extensions(EXTENSIONS).escapeHtml(true).build();

	/**
	 * Parses the information of a connector.
	 *
	 * @param information The <em>information</em> property of the connector
	 * @return a new {@link ConnectorInformation}
	 */
	public static ConnectorInformation parse(final String information) {
		String markdown = information.trim();
		String description = null;

		final Matcher matcher = FRONT_MATTER_PATTERN.matcher(markdown);
		if (matcher.lookingAt()) {
			try {
				final JsonNode frontMatter = YAML_MAPPER.readTree(matcher.group(1));
				description = JsonNodeHelper.nonNullTextOrDefault(frontMatter.get("description"), null);
			} catch (JsonProcessingException e) {
				throw new IllegalArgumentException("Invalid front matter in the information of the connector.", e);
			}
			markdown = markdown.substring(matcher.end()).trim();
		}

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

		return new ConnectorInformation(
			(description != null ? description : markdown).replaceAll("\\s+", " ").trim(),
			RENDERER.render(lead),
			RENDERER.render(document)
		);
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
