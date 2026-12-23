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

import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.maven.doxia.sink.Sink;
import org.apache.maven.doxia.sink.SinkEventAttributes;
import org.apache.maven.doxia.sink.impl.SinkAdapter;
import org.apache.maven.doxia.sink.impl.SinkWrapper;

/**
 * Inserts the documentation of a connector, parsed by Doxia as a whole document, in the page of the connector.
 */
class ConnectorDocumentationSink extends SinkWrapper {

	/**
	 * Link to the documentation of another connector: <code>../../system/Linux/Linux.html</code> (Doxia has already
	 * replaced the <code>.md</code> extension)
	 */
	private static final Pattern CONNECTOR_LINK_PATTERN = Pattern.compile("(?:[\\w.-]+/)*([\\w-]+)\\.html(#.*)?");

	private final Sink pageSink;

	private final Set<String> connectorIds;

	/**
	 * What to insert between the introduction and the first section
	 */
	private Runnable afterIntroduction;

	/**
	 * @param pageSink          The sink of the page, in its level-1 section
	 * @param connectorIds      The identifiers of the connectors that have a page
	 * @param afterIntroduction Produces what comes after the introduction, before the first level-2 heading
	 */
	ConnectorDocumentationSink(final Sink pageSink, final Set<String> connectorIds, final Runnable afterIntroduction) {
		super(pageSink);
		this.pageSink = pageSink;
		this.connectorIds = connectorIds;
		this.afterIntroduction = afterIntroduction;
	}

	@Override
	public void head(final SinkEventAttributes attributes) {
		// The page has its own head
		setWrappedSink(new SinkAdapter());
	}

	@Override
	public void head_() {
		setWrappedSink(pageSink);
	}

	@Override
	public void body(final SinkEventAttributes attributes) {
		// Already in the body of the page
	}

	@Override
	public void body_() {
		endIntroduction();
	}

	@Override
	public void section(final int level, final SinkEventAttributes attributes) {
		// Already in the level-1 section of the page
		if (level > SECTION_LEVEL_1) {
			endIntroduction();
			super.section(level, attributes);
		}
	}

	@Override
	public void section_(final int level) {
		if (level > SECTION_LEVEL_1) {
			super.section_(level);
		}
	}

	@Override
	public void link(final String name, final SinkEventAttributes attributes) {
		final Matcher matcher = CONNECTOR_LINK_PATTERN.matcher(name);
		if (matcher.matches() && connectorIds.contains(matcher.group(1))) {
			super.link(
				SinkHelper.buildPageFilename(matcher.group(1)) + Objects.requireNonNullElse(matcher.group(2), ""),
				attributes
			);
		} else {
			super.link(name, attributes);
		}
	}

	/**
	 * Produces what comes after the introduction, once.
	 */
	private void endIntroduction() {
		if (afterIntroduction != null) {
			afterIntroduction.run();
			afterIntroduction = null;
		}
	}
}
