package br.com.blitech.authorization.contract;

import br.com.blitech.authorization.api.aspect.LogAndValidateAspect;
import br.com.blitech.authorization.api.aspect.RateLimitAspect;
import br.com.blitech.authorization.api.exceptionhandler.ApiAuthenticationEntryPoint;
import br.com.blitech.authorization.api.exceptionhandler.ApiExceptionHandler;
import br.com.blitech.authorization.api.filter.JwtAuthenticationFilter;
import br.com.blitech.authorization.api.security.JwtKeyProvider;
import br.com.blitech.authorization.api.security.JwtResourceConfig;
import br.com.blitech.authorization.api.utlis.ResourceUriHelper;
import br.com.blitech.authorization.api.v1.assembler.*;
import br.com.blitech.authorization.api.v1.controller.*;
import br.com.blitech.authorization.core.jackson.PageJsonSerializer;
import br.com.blitech.authorization.domain.service.*;
import io.jsonwebtoken.Jwts;
import io.micrometer.tracing.CurrentTraceContext;
import io.micrometer.tracing.TraceContext;
import io.micrometer.tracing.Tracer;
import io.restassured.module.mockmvc.RestAssuredMockMvc;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.util.*;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;

@WebMvcTest(controllers = {
        ActionController.class,
        ApplicationController.class,
        JwtKeyController.class,
        LoginController.class,
        ProfileController.class,
        ResourceController.class,
        ServiceUserController.class
})
@Import({
        ContractBase.AopTestConfig.class,
        JwtResourceConfig.class,
        JwtAuthenticationFilter.class,
        ApiAuthenticationEntryPoint.class,
        ApiExceptionHandler.class,
        LogAndValidateAspect.class,
        RateLimitAspect.class,
        ResourceUriHelper.class,
        PageJsonSerializer.class,
        ActionModelAssembler.class,
        ApplicationModelAssembler.class,
        ProfileModelAssembler.class,
        ResourceModelAssembler.class,
        ServiceUserModelAssembler.class
})
public abstract class ContractBase {

    protected static final String ADMIN_TOKEN_PLACEHOLDER = "contract-admin-token";
    protected static final String NO_AUTH_TOKEN_PLACEHOLDER = "contract-no-auth-token";
    protected static final String TEST_TRACE_ID = "67a37ec622f5fd688db6150bd58b4a26";

    protected static final KeyPair TEST_KEY_PAIR = generateRsaKeyPair();

    static {
        Locale.setDefault(Locale.ENGLISH);
    }

    @Autowired
    private WebApplicationContext webApplicationContext;

    @MockBean
    protected ActionService actionService;

    @MockBean
    protected ApplicationService applicationService;

    @MockBean
    protected ApplicationKeyService applicationKeyService;

    @MockBean
    protected ProfileService profileService;

    @MockBean
    protected ResourceService resourceService;

    @MockBean
    protected ServiceUserService serviceUserService;

    @MockBean
    protected UserService userService;

    @MockBean
    protected JwtKeyProvider jwtKeyProvider;

    @MockBean
    protected CacheService cacheService;

    @MockBean
    protected Tracer tracer;

    @BeforeEach
    void setupContractBase() {
        when(jwtKeyProvider.getPublicKey()).thenReturn(TEST_KEY_PAIR.getPublic());
        when(jwtKeyProvider.getPrivateKey()).thenReturn(TEST_KEY_PAIR.getPrivate());
        when(jwtKeyProvider.getKeyId()).thenReturn(0L);

        when(cacheService.getKey(anyString(), any())).thenReturn(null);

        CurrentTraceContext currentTraceContext = mock(CurrentTraceContext.class);
        TraceContext traceContext = mock(TraceContext.class);
        when(tracer.currentTraceContext()).thenReturn(currentTraceContext);
        when(currentTraceContext.context()).thenReturn(traceContext);
        when(traceContext.traceId()).thenReturn(TEST_TRACE_ID);

        MockMvc mockMvc = MockMvcBuilders.webAppContextSetup(webApplicationContext)
                .addFilter(new ContractTokenTranslatorFilter())
                .apply(springSecurity())
                .build();

        RestAssuredMockMvc.mockMvc(mockMvc);
    }

    protected static <T> T withId(T entity, Long id) {
        ReflectionTestUtils.setField(entity, "id", id);
        return entity;
    }

    private static KeyPair generateRsaKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("Failed to generate RSA test key pair", e);
        }
    }

    private static String buildJwt(List<String> authorities) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + 3_600_000L);
        return Jwts.builder()
                .header().add("typ", "JWT").and()
                .subject("contract-admin")
                .claim("application", "authorization")
                .claim("authorities", authorities)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(TEST_KEY_PAIR.getPrivate())
                .compact();
    }

    /**
     * Translates readable placeholder tokens in YAML contracts into real RS256-signed JWTs
     * before JwtAuthenticationFilter runs, keeping contracts readable while exercising the real filter.
     */
    private static class ContractTokenTranslatorFilter extends OncePerRequestFilter {
        private static final List<String> ALL_AUTHORITIES = List.of(
                "ACTIONS.READ", "ACTIONS.WRITE",
                "RESOURCES.READ", "RESOURCES.WRITE",
                "APPLICATIONS.READ", "APPLICATIONS.WRITE",
                "KEYS.WRITE",
                "PROFILES.READ", "PROFILES.WRITE",
                "USERS.READ", "USERS.WRITE"
        );

        @Override
        protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
                throws ServletException, IOException {
            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (("Bearer " + ADMIN_TOKEN_PLACEHOLDER).equals(authHeader)) {
                filterChain.doFilter(wrapWithToken(request, buildJwt(ALL_AUTHORITIES)), response);
                return;
            }
            if (("Bearer " + NO_AUTH_TOKEN_PLACEHOLDER).equals(authHeader)) {
                filterChain.doFilter(wrapWithToken(request, buildJwt(List.of())), response);
                return;
            }
            filterChain.doFilter(request, response);
        }

        private HttpServletRequest wrapWithToken(HttpServletRequest request, String jwt) {
            return new HttpServletRequestWrapper(request) {
                @Override
                public String getHeader(String name) {
                    if (HttpHeaders.AUTHORIZATION.equalsIgnoreCase(name)) {
                        return "Bearer " + jwt;
                    }
                    return super.getHeader(name);
                }
            };
        }
    }

    @TestConfiguration
    @EnableAspectJAutoProxy(proxyTargetClass = true)
    static class AopTestConfig {
    }
}
