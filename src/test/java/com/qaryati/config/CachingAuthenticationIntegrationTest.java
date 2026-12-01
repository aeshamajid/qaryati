package com.qaryati.config;

import com.qaryati.user.User;
import com.qaryati.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * The cached password check together with the real security configuration:
 * stateless sessions, the request ID filter, HTTP Basic and users stored in the
 * test database. Every request is authenticated again (no session), and the
 * cache must only skip the BCrypt check, never the account and role checks.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CachingAuthenticationIntegrationTest {

    /** ADMIN only, so it also shows that roles are applied on every request. */
    private static final String ADMIN_ENDPOINT = "/api/v1/users";
    private static final String PASSWORD = "Integration-Password-1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @MockitoSpyBean
    private PasswordEncoder passwordEncoder;

    private User user;

    @BeforeEach
    void createUser() {
        user = new User();
        user.setFullName("Caching Auth Test User");
        user.setEmail("cache-auth-" + UUID.randomUUID() + "@example.com");
        user.setPasswordHash(passwordEncoder.encode(PASSWORD));
        user.setRole("ADMIN");
        user.setActive(true);
        user = userRepository.saveAndFlush(user);
        clearInvocations(passwordEncoder);
    }

    private MvcResult call(String password) throws Exception {
        return mockMvc.perform(get(ADMIN_ENDPOINT).with(httpBasic(user.getEmail(), password)))
                .andReturn();
    }

    @Test
    void repeatedStatelessRequestsVerifyThePasswordOnlyOnce() throws Exception {
        MvcResult first = call(PASSWORD);
        MvcResult second = call(PASSWORD);
        MvcResult third = call(PASSWORD);

        assertThat(first.getResponse().getStatus()).isEqualTo(200);
        assertThat(second.getResponse().getStatus()).isEqualTo(200);
        assertThat(third.getResponse().getStatus()).isEqualTo(200);

        // three authenticated requests, one BCrypt check
        verify(passwordEncoder, times(1)).matches(any(), anyString());
    }

    @Test
    void statelessSecurityCreatesNoSessionAndEveryResponseHasARequestId() throws Exception {
        MvcResult first = call(PASSWORD);
        MvcResult second = call(PASSWORD);

        assertThat(first.getRequest().getSession(false)).isNull();
        assertThat(first.getResponse().getHeader("Set-Cookie")).isNull();

        String firstId = first.getResponse().getHeader(RequestIdFilter.REQUEST_ID_HEADER);
        String secondId = second.getResponse().getHeader(RequestIdFilter.REQUEST_ID_HEADER);
        assertThat(firstId).isNotBlank();
        assertThat(secondId).isNotBlank().isNotEqualTo(firstId);
    }

    @Test
    void wrongPasswordIsRejectedAfterACachedLogin() throws Exception {
        call(PASSWORD);

        mockMvc.perform(get(ADMIN_ENDPOINT).with(httpBasic(user.getEmail(), "Wrong-Password-1")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(RequestIdFilter.REQUEST_ID_HEADER));
    }

    @Test
    void deactivatedUserIsRejectedAfterACachedLogin() throws Exception {
        assertThat(call(PASSWORD).getResponse().getStatus()).isEqualTo(200);

        user.setActive(false);
        userRepository.saveAndFlush(user);

        assertThat(call(PASSWORD).getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void roleChangeAppliesToTheNextRequestAfterACachedLogin() throws Exception {
        assertThat(call(PASSWORD).getResponse().getStatus()).isEqualTo(200);

        user.setRole("REVIEWER");
        userRepository.saveAndFlush(user);

        assertThat(call(PASSWORD).getResponse().getStatus()).isEqualTo(403);
    }

    @Test
    void oldPasswordStopsWorkingAfterAPasswordChange() throws Exception {
        assertThat(call(PASSWORD).getResponse().getStatus()).isEqualTo(200);

        user.setPasswordHash(passwordEncoder.encode("New-Integration-Password-2"));
        userRepository.saveAndFlush(user);

        assertThat(call(PASSWORD).getResponse().getStatus()).isEqualTo(401);
        assertThat(call("New-Integration-Password-2").getResponse().getStatus()).isEqualTo(200);
    }
}
