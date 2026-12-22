package io.spring.graphql;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.server.WebGraphQlHandler;
import org.springframework.graphql.server.webmvc.GraphQlHttpHandler;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * The REST API needs Jackson's UNWRAP_ROOT_VALUE for its "user"/"article"/"comment" root keys, but
 * GraphQL request bodies ({"query": ...}) have no root key. This gives the GraphQL endpoint its own
 * converter, built from the application's JsonMapper with root unwrapping turned off.
 */
@Configuration
public class GraphQlHttpConfiguration {

  @Bean
  public GraphQlHttpHandler graphQlHttpHandler(WebGraphQlHandler handler, JsonMapper mapper) {
    return GraphQlHttpHandler.builder(handler)
        .messageConverter(
            new JacksonJsonHttpMessageConverter(
                mapper.rebuild().disable(DeserializationFeature.UNWRAP_ROOT_VALUE).build()))
        .build();
  }
}
