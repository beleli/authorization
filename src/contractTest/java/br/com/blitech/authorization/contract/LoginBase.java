package br.com.blitech.authorization.contract;

import br.com.blitech.authorization.domain.entity.Application;
import br.com.blitech.authorization.domain.entity.Profile;
import br.com.blitech.authorization.domain.entity.ServiceUser;
import br.com.blitech.authorization.domain.exception.businessexception.UserInvalidPasswordException;
import org.junit.jupiter.api.BeforeEach;

import java.util.Set;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

public abstract class LoginBase extends ContractBase {

    @BeforeEach
    void setupLogin() throws Exception {
        Application app = withId(new Application("my-app", "admin", "secret"), 1L);
        app.setUseDefaultKey(true);

        // Application login - success & invalid credentials
        when(applicationService.validateLogin(eq("my-app"), eq("admin"), eq("secret")))
                .thenReturn(app);
        when(applicationService.getAuthorities(eq(1L)))
                .thenReturn(Set.of("ACTIONS.READ", "ACTIONS.WRITE"));
        when(applicationService.validateLogin(eq("my-app"), eq("admin"), eq("wrong-password")))
                .thenThrow(new UserInvalidPasswordException());

        // Domain user login - success & invalid credentials
        when(applicationService.findByNameOrThrow(eq("my-app")))
                .thenReturn(app);
        when(userService.getAuthorities(eq(app), eq("jdoe"), eq("user-secret")))
                .thenReturn(Set.of("RESOURCES.READ"));
        when(userService.getAuthorities(eq(app), eq("jdoe"), eq("wrong-password")))
                .thenThrow(new UserInvalidPasswordException());

        // Service user login - success
        Profile profile = withId(new Profile(app, "READER", "GRP_READER"), 1L);
        ServiceUser serviceUser = withId(new ServiceUser(app, profile, "svc-user", "svc-secret"), 10L);
        when(serviceUserService.validateLogin(eq("my-app"), eq("svc-user"), eq("svc-secret")))
                .thenReturn(serviceUser);
        when(serviceUserService.getAuthorities(eq(1L), eq(10L)))
                .thenReturn(Set.of("RESOURCES.READ"));
    }
}
