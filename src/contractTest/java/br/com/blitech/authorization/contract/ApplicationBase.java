package br.com.blitech.authorization.contract;

import br.com.blitech.authorization.domain.entity.Application;
import br.com.blitech.authorization.domain.exception.entitynotfoundexception.ApplicationNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

public abstract class ApplicationBase extends ContractBase {

    @BeforeEach
    void setupApplication() throws Exception {
        Application existing = withId(new Application("orders-api", "orders-admin", "secret"), 1L);
        Application created = withId(new Application("billing-api", "billing-admin", "secret123"), 2L);

        when(applicationService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(existing), PageRequest.of(0, 10), 1));

        when(applicationService.findOrThrow(eq(1L))).thenReturn(existing);
        when(applicationService.findOrThrow(eq(999L))).thenThrow(new ApplicationNotFoundException());

        when(applicationService.save(argThat(a -> a != null && "billing-api".equalsIgnoreCase(a.getName()))))
                .thenReturn(created);

        doNothing().when(applicationService).delete(eq(1L));
        doNothing().when(applicationService).changePassword(eq(existing), eq("secret"), eq("new-secret"));
        when(applicationKeyService.save(eq(existing))).thenReturn(null);
    }
}
