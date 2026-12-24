package br.com.blitech.authorization.contract;

import br.com.blitech.authorization.domain.entity.Application;
import br.com.blitech.authorization.domain.entity.Profile;
import br.com.blitech.authorization.domain.entity.ServiceUser;
import br.com.blitech.authorization.domain.exception.entitynotfoundexception.ServiceUserNotFoundException;
import org.junit.jupiter.api.BeforeEach;

import java.util.Set;

import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

public abstract class ServiceuserBase extends ContractBase {

    @BeforeEach
    void setupServiceUser() throws Exception {
        Application app = withId(new Application("orders-api", "orders-admin", "secret"), 1L);
        Profile profile = withId(new Profile(app, "ADMIN", "GRP_ADMIN"), 1L);
        ServiceUser existing = withId(new ServiceUser(app, profile, "svc-orders", "secret"), 1L);
        ServiceUser created = withId(new ServiceUser(app, profile, "svc-billing", "secret123"), 2L);

        when(serviceUserService.findAll(eq(1L))).thenReturn(Set.of(existing));
        when(serviceUserService.findOrThrow(eq(1L), eq(1L))).thenReturn(existing);
        when(serviceUserService.findOrThrow(eq(1L), eq(999L))).thenThrow(new ServiceUserNotFoundException());

        when(serviceUserService.save(argThat(u -> u != null && "svc-billing".equalsIgnoreCase(u.getName()))))
                .thenReturn(created);

        doNothing().when(serviceUserService).delete(eq(1L), eq(1L));
        doNothing().when(serviceUserService).changePassword(eq(existing), eq("secret"), eq("new-secret"));
    }
}
