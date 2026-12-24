package br.com.blitech.authorization.contract;

import br.com.blitech.authorization.domain.entity.Action;
import br.com.blitech.authorization.domain.exception.alreadyexistsexception.ActionAlreadyExistsException;
import br.com.blitech.authorization.domain.exception.entityinuseexception.ActionInUseException;
import br.com.blitech.authorization.domain.exception.entitynotfoundexception.ActionNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

public abstract class ActionBase extends ContractBase {

    @BeforeEach
    void setupAction() throws Exception {
        Action readAction = withId(new Action("READ"), 1L);
        Action updatedAction = withId(new Action("WRITE"), 1L);
        Action createdAction = withId(new Action("CREATE"), 2L);

        when(actionService.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(readAction), PageRequest.of(0, 10), 1));

        when(actionService.findOrThrow(eq(1L))).thenReturn(readAction);
        when(actionService.findOrThrow(eq(999L))).thenThrow(new ActionNotFoundException());

        when(actionService.save(argThat(a -> a != null && "CREATE".equals(a.getName()))))
                .thenReturn(createdAction);
        when(actionService.save(argThat(a -> a != null && "WRITE".equals(a.getName()))))
                .thenReturn(updatedAction);
        when(actionService.save(argThat(a -> a != null && "DUPLICATE".equals(a.getName()))))
                .thenThrow(new ActionAlreadyExistsException());

        doNothing().when(actionService).delete(eq(1L));
        doThrow(new ActionInUseException()).when(actionService).delete(eq(2L));
    }
}
