package io.spring.graphql;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.server.WebGraphQlHandler;
import org.springframework.graphql.server.webmvc.GraphQlHttpHandler;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;

/**
 * The REST API needs Jackson's UNWRAP_ROOT_VALUE for its "user"/"article"/"comment" root keys, but
 * GraphQL request bodies ({"query": ...}) have no root key. This gives the GraphQL endpoint its own
 * converter, built from the application's ObjectMapper with root unwrapping turned off.
 */
@Configuration
public class GraphQlHttpConfiguration {

  @Bean
  public GraphQlHttpHandler graphQlHttpHandler(WebGraphQlHandler handler, ObjectMapper mapper) {
    return new GraphQlHttpHandler(
        handler,
        new MappingJackson2HttpMessageConverter(
            mapper.copy().disable(DeserializationFeature.UNWRAP_ROOT_VALUE)));
  }
}
