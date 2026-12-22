# Spring Boot 4.2 Outdated APIs & Signals

Check diffs for legacy Spring Boot 2/3, Jackson 2, or Spring Security 5/6 patterns that are deprecated, removed, or superseded in Spring Boot 4.2 (`<backend-repo>`).

## Outdated APIs to Replace

| Found in Diff | Use Instead (Spring Boot 4.2) |
| --- | --- |
| `@MockBean` / `@SpyBean` (removed in Boot 4) | `@MockitoBean` / `@MockitoSpyBean` (`org.springframework.test.context.bean.override.mockito.*`) |
| `com.fasterxml.jackson.databind.ObjectMapper` | `tools.jackson.databind.json.JsonMapper` (Jackson 3; annotations keep `com.fasterxml.jackson.annotation.*`) |
| `org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest` | `org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest` |
| `org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest` | `org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest` |
| `TestRestTemplate` | `RestTestClient` (`@AutoConfigureRestTestClient`) |
| `WebClient` for blocking HTTP calls | `RestClient` (or generated horizontal-services client) |
| `WebSecurityConfigurerAdapter` | `SecurityFilterChain` `@Bean` |
| `Page` / `PageImpl` returned directly from REST controllers | `PagedModel` (or OpenAPI-generated paginated response DTO) |
| `@EnableSpringDataWebSupport` on `@SpringBootApplication` | Configure web support in a dedicated config so `@WebMvcTest` slices stay isolated |

## Spring & Architecture Signals in `<backend-repo>`

- **Field `@Autowired` injection** in production or test classes → use constructor injection (`final` fields).
- **Controller calling repository or peer context directly** → controllers in `infrastructure.web` must map OpenAPI DTOs and dispatch one CQRS command/query via the bus.
- **Returning JPA `@Entity` from web layer** → map to OpenAPI DTO via MapStruct (`ReportingPolicy.ERROR`) or return narrow immutable facade records (`Reference`, `Summary`, `View`, `Result`).
- **`@SuppressWarnings` or Error Prone / NullAway exclusions** → fix the underlying JSpecify `@NullMarked` / `@Nullable` contract instead of suppressing.
