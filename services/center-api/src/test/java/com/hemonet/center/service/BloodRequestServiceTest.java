package com.hemonet.center.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.BloodRequest;
import com.hemonet.center.domain.Component;
import com.hemonet.center.domain.RequestStatus;
import com.hemonet.center.dto.BloodRequestResponse;
import com.hemonet.center.dto.CreateBloodRequest;
import com.hemonet.center.exception.ConflictException;
import com.hemonet.center.exception.NotFoundException;
import com.hemonet.center.repository.BloodRequestRepository;

/** Reglas de las solicitudes con el repositorio simulado (mock): sin Spring ni base de datos. */
@ExtendWith(MockitoExtension.class)
class BloodRequestServiceTest {

    @Mock
    private BloodRequestRepository requests;

    @Mock
    private StockService stock;

    @InjectMocks
    private BloodRequestService service;

    private static BloodRequest requestIn(RequestStatus status, String hospital) {
        BloodRequest request = new BloodRequest(hospital, BloodGroup.A_POS, Component.HEMATIES, 2, false);
        request.changeStatus(status);
        return request;
    }

    @Test
    void crearGuardaLosDatosDelHospitalEnEstadoPendiente() {
        when(requests.save(any(BloodRequest.class))).thenAnswer(call -> call.getArgument(0));

        BloodRequestResponse response = service.create(
                new CreateBloodRequest("Hospital El Bierzo", BloodGroup.B_NEG, Component.PLASMA, 3, true));

        ArgumentCaptor<BloodRequest> saved = ArgumentCaptor.forClass(BloodRequest.class);
        verify(requests).save(saved.capture());
        assertThat(saved.getValue().getHospital()).isEqualTo("Hospital El Bierzo");
        assertThat(saved.getValue().getBloodGroup()).isEqualTo(BloodGroup.B_NEG);
        assertThat(saved.getValue().getComponent()).isEqualTo(Component.PLASMA);
        assertThat(saved.getValue().getQuantity()).isEqualTo(3);
        assertThat(saved.getValue().isUrgent()).isTrue();
        assertThat(response.status()).isEqualTo(RequestStatus.PENDING);
    }

    /** Las 25 combinaciones posibles: solo tres cambios están permitidos. */
    @ParameterizedTest(name = "{0} -> {1}: permitido={2}")
    @CsvSource({
            "PENDING,   PENDING,   false",
            "PENDING,   ASSIGNED,  true",
            "PENDING,   DELIVERED, false",
            "PENDING,   CANCELLED, false",
            "PENDING,   REJECTED,  true",
            "ASSIGNED,  PENDING,   false",
            "ASSIGNED,  ASSIGNED,  false",
            "ASSIGNED,  DELIVERED, true",
            "ASSIGNED,  CANCELLED, false",
            "ASSIGNED,  REJECTED,  false",
            "DELIVERED, PENDING,   false",
            "DELIVERED, ASSIGNED,  false",
            "DELIVERED, DELIVERED, false",
            "DELIVERED, CANCELLED, false",
            "DELIVERED, REJECTED,  false",
            "CANCELLED, PENDING,   false",
            "CANCELLED, ASSIGNED,  false",
            "CANCELLED, DELIVERED, false",
            "CANCELLED, CANCELLED, false",
            "CANCELLED, REJECTED,  false",
            "REJECTED,  PENDING,   false",
            "REJECTED,  ASSIGNED,  false",
            "REJECTED,  DELIVERED, false",
            "REJECTED,  CANCELLED, false",
            "REJECTED,  REJECTED,  false",
    })
    void soloSePermiteAceptarORechazarUnaPendienteYEntregarUnaAceptada(RequestStatus from, RequestStatus to, boolean allowed) {
        BloodRequest request = requestIn(from, "H");
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(request));

        if (allowed) {
            assertThat(service.changeStatus(1L, to, "motivo").status()).isEqualTo(to);
        } else {
            assertThatThrownBy(() -> service.changeStatus(1L, to, "motivo")).isInstanceOf(ConflictException.class);
            assertThat(request.getStatus()).isEqualTo(from);
            verifyNoInteractions(stock); // un cambio no permitido no mueve bolsas
        }
    }

    @Test
    void aceptarApartaLasBolsasYEntregarLasSaca() {
        BloodRequest request = requestIn(RequestStatus.PENDING, "H");
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(request));

        service.changeStatus(1L, RequestStatus.ASSIGNED, null);
        verify(stock).reserve(request);
        service.changeStatus(1L, RequestStatus.DELIVERED, null);
        verify(stock).deliver(request);
    }

    @Test
    void siNoHaySangreSuficienteLaSolicitudSigueEsperando() {
        BloodRequest request = requestIn(RequestStatus.PENDING, "H");
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(request));
        doThrow(new ConflictException("No hay sangre suficiente")).when(stock).reserve(request);

        assertThatThrownBy(() -> service.changeStatus(1L, RequestStatus.ASSIGNED, null)).isInstanceOf(ConflictException.class);
        assertThat(request.getStatus()).isEqualTo(RequestStatus.PENDING);
    }

    @Test
    void rechazarGuardaElMotivoYNoTocaElStock() {
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(requestIn(RequestStatus.PENDING, "H")));

        BloodRequestResponse response = service.changeStatus(1L, RequestStatus.REJECTED, "Pedid a Burgos");

        assertThat(response.status()).isEqualTo(RequestStatus.REJECTED);
        assertThat(response.rejectionReason()).isEqualTo("Pedid a Burgos");
        verifyNoInteractions(stock);
    }

    @ParameterizedTest(name = "cancelar una {0}: permitido={1}")
    @CsvSource({ "PENDING, true", "ASSIGNED, false", "DELIVERED, false", "CANCELLED, false", "REJECTED, false" })
    void soloSeCancelaUnaPendiente(RequestStatus from, boolean allowed) {
        BloodRequest request = requestIn(from, "H");
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(request));

        if (allowed) {
            assertThat(service.cancel(1L).status()).isEqualTo(RequestStatus.CANCELLED);
        } else {
            assertThatThrownBy(() -> service.cancel(1L)).isInstanceOf(ConflictException.class);
            assertThat(request.getStatus()).isEqualTo(from);
        }
    }

    @Test
    void siLaSolicitudNoExisteAvisaConSuNumero() {
        when(requests.findById(7L)).thenReturn(Optional.empty());
        when(requests.findByIdForUpdate(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(7L)).isInstanceOf(NotFoundException.class).hasMessageContaining("7");
        assertThatThrownBy(() -> service.changeStatus(7L, RequestStatus.ASSIGNED, null)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.cancel(7L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void losFiltrosDeEstadoYHospitalSeCombinan() {
        when(requests.findAllByOrderByCreatedAtDesc()).thenReturn(List.of(
                requestIn(RequestStatus.PENDING, "A"),
                requestIn(RequestStatus.ASSIGNED, "A"),
                requestIn(RequestStatus.PENDING, "B")));

        assertThat(service.list(null, null)).hasSize(3);
        assertThat(service.list(RequestStatus.PENDING, null)).hasSize(2);
        assertThat(service.list(null, "A")).hasSize(2);
        assertThat(service.list(RequestStatus.PENDING, "A")).singleElement()
                .satisfies(r -> assertThat(r.hospital()).isEqualTo("A"));
    }
}
