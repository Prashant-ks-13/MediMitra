package com.medimitra.identityaccess.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.medimitra.common.contracts.event.UserRole;
import com.medimitra.common.core.Region;
import com.medimitra.common.core.exception.ResourceNotFoundException;
import com.medimitra.identityaccess.application.port.UserAccountRepository;
import com.medimitra.identityaccess.domain.UserAccount;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class UserLookupServiceTest {

    @Test
    void returnsTheAccountWhenFound() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        UserAccount account = new UserAccount(UUID.randomUUID(), "caregiver@b.com", UserRole.CAREGIVER, Region.IN, Instant.now());
        when(repository.findByEmail("caregiver@b.com")).thenReturn(Optional.of(account));
        UserLookupService service = new UserLookupService(repository);

        assertEquals(account, service.findByEmail("caregiver@b.com"));
    }

    @Test
    void rejectsAnUnknownEmail() {
        UserAccountRepository repository = mock(UserAccountRepository.class);
        when(repository.findByEmail("unknown@b.com")).thenReturn(Optional.empty());
        UserLookupService service = new UserLookupService(repository);

        assertThrows(ResourceNotFoundException.class, () -> service.findByEmail("unknown@b.com"));
    }
}
