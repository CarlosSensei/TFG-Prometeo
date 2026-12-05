package com.optiflow.crm.inventory.movement;

import com.optiflow.crm.auth.CurrentUserService;
import com.optiflow.crm.inventory.InventoryRepository;
import com.optiflow.crm.inventory.model.InventoryItem;
import com.optiflow.crm.inventory.model.InventoryItemType;
import com.optiflow.crm.inventory.movement.dto.CreateStockMovementDto;
import com.optiflow.crm.inventory.movement.model.StockMovement;
import com.optiflow.crm.inventory.movement.model.StockMovementType;
import com.optiflow.crm.shared.exception.InventoryItemNotFoundException;
import com.optiflow.crm.user.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StockMovementServiceTest {

    @Mock StockMovementRepository movementRepository;
    @Mock InventoryRepository inventoryRepository;
    @Mock CurrentUserService currentUserService;
    @InjectMocks StockMovementService service;

    private InventoryItem item;

    @BeforeEach
    void setUp() {
        item = new InventoryItem();
        item.setId(5L);
        item.setType(InventoryItemType.FRAME);
        item.setActive(true);
        item.setStock(10);
    }

    private void prepareValidMovement() {
        when(inventoryRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(item));
        User user = new User();
        user.setId(2L);
        user.setFirstName("Laura");
        user.setLastName("Martínez");
        when(currentUserService.getCurrentUser()).thenReturn(user);
        when(movementRepository.save(any(StockMovement.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void entryIncreasesStockAndCreatesAuditedMovement() {
        prepareValidMovement();
        var result = service.createManual(5L,
                new CreateStockMovementDto(StockMovementType.ENTRY, 4, " Recepción almacén "));
        assertEquals(14, item.getStock());
        assertEquals(10, result.previousStock());
        assertEquals(14, result.newStock());
        assertEquals(4, result.delta());
        assertEquals("Recepción almacén", result.reason());
        assertEquals("Laura Martínez", result.userName());
        assertNull(result.sourceType());
        ArgumentCaptor<StockMovement> captor = ArgumentCaptor.forClass(StockMovement.class);
        verify(movementRepository).save(captor.capture());
        assertSame(item, captor.getValue().getInventoryItem());
    }

    @Test
    void exitReducesStockAndCreatesMovement() {
        prepareValidMovement();
        var result = service.createManual(5L,
                new CreateStockMovementDto(StockMovementType.EXIT, 3, "Rotura"));
        assertEquals(7, item.getStock());
        assertEquals(-3, result.delta());
    }

    @Test
    void adjustmentSetsFinalCountRatherThanAddingIt() {
        prepareValidMovement();
        var result = service.createManual(5L,
                new CreateStockMovementDto(StockMovementType.ADJUSTMENT, 6, "Inventario"));
        assertEquals(6, item.getStock());
        assertEquals(-4, result.delta());
    }

    @Test
    void adjustmentCanSetStockToZero() {
        prepareValidMovement();
        service.createManual(5L,
                new CreateStockMovementDto(StockMovementType.ADJUSTMENT, 0, "Conteo"));
        assertEquals(0, item.getStock());
    }

    @Test
    void insufficientStockRejectsWithoutWritingMovement() {
        when(inventoryRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(item));
        assertThrows(IllegalArgumentException.class,
                () -> service.createManual(5L,
                        new CreateStockMovementDto(StockMovementType.EXIT, 11, "Salida")));
        assertEquals(10, item.getStock());
        verifyNoInteractions(movementRepository, currentUserService);
    }

    @Test
    void inactiveArticleRejectsMovement() {
        item.setActive(false);
        when(inventoryRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(item));
        assertThrows(IllegalArgumentException.class,
                () -> service.createManual(5L,
                        new CreateStockMovementDto(StockMovementType.ENTRY, 2, "Entrada")));
        verifyNoInteractions(movementRepository, currentUserService);
    }

    @Test
    void serviceTypeRejectsMovement() {
        item.setType(InventoryItemType.SERVICE);
        when(inventoryRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(item));
        assertThrows(IllegalArgumentException.class,
                () -> service.createManual(5L,
                        new CreateStockMovementDto(StockMovementType.ENTRY, 2, "Entrada")));
        verifyNoInteractions(movementRepository, currentUserService);
    }

    @Test
    void zeroEntryAndUnchangedAdjustmentAreRejected() {
        when(inventoryRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(item));
        assertThrows(IllegalArgumentException.class,
                () -> service.createManual(5L,
                        new CreateStockMovementDto(StockMovementType.ENTRY, 0, "Entrada")));
        assertThrows(IllegalArgumentException.class,
                () -> service.createManual(5L,
                        new CreateStockMovementDto(StockMovementType.ADJUSTMENT, 10, "Sin cambios")));
        verifyNoInteractions(movementRepository, currentUserService);
    }

    @Test
    void overflowingEntryIsRejectedWithoutChangingStock() {
        item.setStock(Integer.MAX_VALUE);
        when(inventoryRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(item));
        assertThrows(IllegalArgumentException.class,
                () -> service.createManual(5L,
                        new CreateStockMovementDto(StockMovementType.ENTRY, 1, "Entrada")));
        assertEquals(Integer.MAX_VALUE, item.getStock());
        verifyNoInteractions(movementRepository, currentUserService);
    }

    @Test
    void missingItemRaisesNotFoundException() {
        when(inventoryRepository.findByIdForUpdate(5L)).thenReturn(Optional.empty());
        assertThrows(InventoryItemNotFoundException.class,
                () -> service.createManual(5L,
                        new CreateStockMovementDto(StockMovementType.ENTRY, 1, "Entrada")));
        verifyNoInteractions(movementRepository, currentUserService);
    }

    @Test
    void blankOrExcessiveReasonIsRejected() {
        when(inventoryRepository.findByIdForUpdate(5L)).thenReturn(Optional.of(item));
        assertThrows(IllegalArgumentException.class,
                () -> service.createManual(5L,
                        new CreateStockMovementDto(StockMovementType.ENTRY, 1, "  ")));
        assertThrows(IllegalArgumentException.class,
                () -> service.createManual(5L,
                        new CreateStockMovementDto(StockMovementType.ENTRY, 1, "a".repeat(251))));
        verifyNoInteractions(movementRepository, currentUserService);
    }

    @Test
    void movementHistoryUsesDescendingPagination() {
        when(inventoryRepository.existsById(5L)).thenReturn(true);
        when(movementRepository.findByInventoryItemId(eq(5L), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of()));
        Page<?> result = service.findByItem(5L, 1, 5);
        assertTrue(result.isEmpty());
        verify(movementRepository).findByInventoryItemId(eq(5L), argThat((Pageable p) ->
                p.getPageNumber() == 1 && p.getPageSize() == 5
                        && p.getSort().getOrderFor("createdAt") != null
                        && p.getSort().getOrderFor("createdAt").isDescending()));
    }
}
