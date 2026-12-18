package org.metricshub.maven.plugin.connector.producer.model.criteria;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import java.io.StringWriter;
import org.apache.maven.doxia.sink.impl.Xhtml5BaseSink;
import org.junit.jupiter.api.Test;

class HttpCriterionTest {

	private static final String AUTHENTICATION_LINE =
		"A success proves that the configured credentials are accepted (<code>authenticationCheck</code>).";

	private static HttpCriterion criterion(final String extraField) throws Exception {
		final JsonNode node = new ObjectMapper(new YAMLFactory()).readTree(
			"type: http\nmethod: GET\npath: /redfish/v1/Systems\n" + extraField
		);
		return new HttpCriterion(node);
	}

	private static String produce(final HttpCriterion criterion) {
		final StringWriter writer = new StringWriter();
		final Xhtml5BaseSink sink = new Xhtml5BaseSink(writer);
		criterion.produce(sink);
		sink.flush();
		return writer.toString();
	}

	@Test
	void testIsAuthenticationCheck() throws Exception {
		assertTrue(criterion("authenticationCheck: true").isAuthenticationCheck());
		assertFalse(criterion("authenticationCheck: false").isAuthenticationCheck());
		assertFalse(criterion("").isAuthenticationCheck());
	}

	@Test
	void testProduceWithAuthenticationCheck() throws Exception {
		final String html = produce(criterion("authenticationCheck: true"));
		assertTrue(html.contains(AUTHENTICATION_LINE), html);
	}

	@Test
	void testProduceWithoutAuthenticationCheck() throws Exception {
		assertFalse(produce(criterion("authenticationCheck: false")).contains("authenticationCheck"));
		assertEquals(produce(criterion("")), produce(criterion("authenticationCheck: false")));
	}
}
