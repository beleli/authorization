package br.com.blitech.authorization.contract;

import br.com.blitech.authorization.domain.entity.Application;
import br.com.blitech.authorization.domain.exception.entitynotfoundexception.ApplicationNotFoundException;
import org.junit.jupiter.api.BeforeEach;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

public abstract class JwksBase extends ContractBase {

    @BeforeEach
    void setupJwks() throws Exception {
        Application app = withId(new Application("my-app", "admin", "secret"), 1L);
        app.setUseDefaultKey(true);

        when(applicationService.findOrThrow(eq(1L))).thenReturn(app);
        when(applicationService.findOrThrow(eq(999L))).thenThrow(new ApplicationNotFoundException());
    }
}
