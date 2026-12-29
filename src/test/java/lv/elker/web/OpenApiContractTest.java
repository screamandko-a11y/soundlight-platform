package lv.elker.web;

import io.swagger.v3.parser.OpenAPIV3Parser;
import io.swagger.v3.parser.core.models.ParseOptions;
import io.swagger.v3.parser.core.models.SwaggerParseResult;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
class OpenApiContractTest {

    private static SwaggerParseResult document;

    @BeforeAll
    static void readApiDocument() throws IOException {
        ParseOptions options = new ParseOptions();
        options.setValidateInternalRefs(true);
        options.setResolve(false);
        String yaml = Files.readString(Path.of("docs/api.yaml"));
        document = new OpenAPIV3Parser().readContents(yaml, null, options);
    }

    @Test
    void openApiDocumentIsValid() {
        assertThat(document.getMessages()).as("OpenAPI validation messages").isEmpty();
        assertThat(document.getOpenAPI()).isNotNull();
        assertThat(document.getOpenAPI().getPaths()).isNotEmpty();
    }

    @Test
    void openApiContainsImplementedEndpoints(
            @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings) {
        Set<String> implemented = new TreeSet<>();
        for (var mapping : mappings.getHandlerMethods().keySet()) {
            for (String path : mapping.getPatternValues()) {
                if (path.startsWith("/api/")) {
                    for (var method : mapping.getMethodsCondition().getMethods()) {
                        implemented.add(method + " " + path);
                    }
                }
            }
        }
        // Spring Security handles logout in a filter, outside the MVC controller mappings.
        implemented.add("POST /api/auth/logout");

        Set<String> documented = new TreeSet<>();
        document.getOpenAPI().getPaths().forEach((path, item) ->
                item.readOperationsMap().keySet().forEach(method -> documented.add(method + " " + path)));
        assertThat(documented).containsExactlyInAnyOrderElementsOf(implemented);
    }
}
