package br.com.blitech.authorization.contract;

import br.com.blitech.authorization.domain.entity.Resource;
import br.com.blitech.authorization.domain.exception.alreadyexistsexception.ResourceAlreadyExistsException;
import br.com.blitech.authorization.domain.exception.entitynotfoundexception.ResourceNotFoundException;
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

public abstract class ResourceBase extends ContractBase {

    @BeforeEach
    void setupResource() throws Exception {
        Resource orders = withId(new Resource("ORDERS"), 1L);
        Resource created = withId(new Resource("PAYMENTS"), 2L);

        when(resourceService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(orders), PageRequest.of(0, 10), 1));

        when(resourceService.findOrThrow(eq(1L))).thenReturn(orders);
        when(resourceService.findOrThrow(eq(999L))).thenThrow(new ResourceNotFoundException());

        when(resourceService.save(argThat(r -> r != null && "PAYMENTS".equals(r.getName()))))
                .thenReturn(created);
        when(resourceService.save(argThat(r -> r != null && "DUPLICATE".equals(r.getName()))))
                .thenThrow(new ResourceAlreadyExistsException());

        doNothing().when(resourceService).delete(eq(1L));
    }
}
