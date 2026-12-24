package br.com.blitech.authorization.contract;

import br.com.blitech.authorization.domain.entity.Action;
import br.com.blitech.authorization.domain.entity.Application;
import br.com.blitech.authorization.domain.entity.Profile;
import br.com.blitech.authorization.domain.entity.ProfileResourceAction;
import br.com.blitech.authorization.domain.entity.Resource;
import br.com.blitech.authorization.domain.exception.entitynotfoundexception.ProfileNotFoundException;
import org.junit.jupiter.api.BeforeEach;

import java.util.Set;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

public abstract class ProfileBase extends ContractBase {

    @BeforeEach
    void setupProfile() throws Exception {
        Application app = withId(new Application("orders-api", "orders-admin", "secret"), 1L);
        Resource resource = withId(new Resource("ORDERS"), 1L);
        Action action = withId(new Action("READ"), 1L);

        Profile profile = withId(new Profile(app, "ADMIN", "GRP_ADMIN"), 1L);
        profile.setResourceActions(Set.of(new ProfileResourceAction(profile, resource, action)));

        when(profileService.findAll(eq(1L))).thenReturn(Set.of(profile));
        when(profileService.findOrThrow(eq(1L), eq(1L))).thenReturn(profile);
        when(profileService.findOrThrow(eq(1L), eq(999L))).thenThrow(new ProfileNotFoundException());

        doNothing().when(profileService).delete(eq(1L), eq(1L));
    }
}
