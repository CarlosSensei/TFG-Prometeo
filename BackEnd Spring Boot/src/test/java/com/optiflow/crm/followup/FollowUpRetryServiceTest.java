package com.optiflow.crm.followup;

import com.optiflow.crm.followup.model.FollowUpStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FollowUpRetryServiceTest {

    private FollowUpRepository repository;
    private FollowUpRetryService service;

    @BeforeEach
    void setUp() {
        repository = mock(FollowUpRepository.class);
        service = new FollowUpRetryService(repository);
    }

    @Test
    void releaseForRetryDelegatesCorrectIdDateAndPendingStatus() {
        LocalDateTime scheduledAt = LocalDateTime.of(2026, 12, 10, 9, 30);

        service.releaseForRetry(17L, scheduledAt);

        verify(repository).releaseDueEvent(17L, scheduledAt, FollowUpStatus.PENDING);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void releaseForRetryUsesActualArgumentsForEachInvocation() {
        LocalDateTime firstDate = LocalDateTime.of(2026, 12, 10, 9, 30);
        LocalDateTime secondDate = firstDate.plusDays(2);

        service.releaseForRetry(17L, firstDate);
        service.releaseForRetry(23L, secondDate);

        verify(repository).releaseDueEvent(17L, firstDate, FollowUpStatus.PENDING);
        verify(repository).releaseDueEvent(23L, secondDate, FollowUpStatus.PENDING);
        verifyNoMoreInteractions(repository);
    }

    @Test
    void releaseForRetryRunsInRequiresNewTransaction() throws NoSuchMethodException {
        Method method = FollowUpRetryService.class.getMethod(
                "releaseForRetry", Long.class, LocalDateTime.class);

        Transactional transaction = method.getAnnotation(Transactional.class);

        assertNotNull(transaction, "El metodo debe estar anotado con @Transactional");
        assertEquals(Propagation.REQUIRES_NEW, transaction.propagation());
    }
}
