package com.hemonet.center.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.hemonet.center.domain.BloodRequest;
import com.hemonet.center.domain.RequestStatus;
import com.hemonet.center.dto.BloodRequestResponse;
import com.hemonet.center.dto.CreateBloodRequest;
import com.hemonet.center.exception.ConflictException;
import com.hemonet.center.exception.NotFoundException;
import com.hemonet.center.repository.BloodRequestRepository;

@Service
@Transactional
public class BloodRequestService {

    private final BloodRequestRepository requests;
    private final StockService stock;

    public BloodRequestService(BloodRequestRepository requests, StockService stock) {
        this.requests = requests;
        this.stock = stock;
    }

    /** Guarda la solicitud en estado PENDING. El reparto entre centros lo hará la orquestación. */
    public BloodRequestResponse create(CreateBloodRequest body) {
        BloodRequest saved = requests.save(new BloodRequest(
                body.hospital(), body.bloodGroup(), body.component(), body.quantity(), body.urgent()));
        return BloodRequestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<BloodRequestResponse> list(RequestStatus status, String hospital) {
        return requests.findAllByOrderByCreatedAtDesc().stream()
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> hospital == null || r.getHospital().equals(hospital))
                .map(BloodRequestResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public BloodRequestResponse get(Long id) {
        return requests.findById(id)
                .map(BloodRequestResponse::from)
                .orElseThrow(() -> new NotFoundException("No existe la solicitud " + id));
    }

    /**
     * El centro de donación acepta una solicitud (PENDING -> ASSIGNED: aparta las bolsas), la marca como
     * entregada (ASSIGNED -> DELIVERED: las bolsas salen del stock) o la rechaza (PENDING -> REJECTED).
     * Cualquier otro cambio, o aceptar sin sangre suficiente, da 409 y no cambia nada.
     *
     * @param reason motivo del rechazo (solo con REJECTED)
     */
    public BloodRequestResponse changeStatus(Long id, RequestStatus newStatus, String reason) {
        BloodRequest request = requests.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("No existe la solicitud " + id));
        RequestStatus current = request.getStatus();
        boolean allowed = (current == RequestStatus.PENDING && newStatus == RequestStatus.ASSIGNED)
                || (current == RequestStatus.PENDING && newStatus == RequestStatus.REJECTED)
                || (current == RequestStatus.ASSIGNED && newStatus == RequestStatus.DELIVERED);
        if (!allowed) {
            throw new ConflictException("La solicitud " + id + " está en " + current + " y no puede pasar a " + newStatus);
        }
        if (newStatus == RequestStatus.REJECTED) {
            request.reject(reason); // no toca el stock: todavía no había nada apartado
            return BloodRequestResponse.from(request);
        }
        if (newStatus == RequestStatus.ASSIGNED) {
            stock.reserve(request);
        } else {
            stock.deliver(request);
        }
        request.changeStatus(newStatus);
        return BloodRequestResponse.from(request);
    }

    /**
     * El hospital cancela una solicitud que el centro todavía no ha aceptado (PENDING -> CANCELLED).
     * No se borra de la base de datos: queda registrada con estado CANCELLED (trazabilidad).
     * Si ya está aceptada, entregada o cancelada, da 409.
     */
    public BloodRequestResponse cancel(Long id) {
        BloodRequest request = requests.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("No existe la solicitud " + id));
        if (request.getStatus() != RequestStatus.PENDING) {
            throw new ConflictException("La solicitud " + id + " está en " + request.getStatus()
                    + ": solo se puede cancelar mientras está pendiente");
        }
        request.changeStatus(RequestStatus.CANCELLED);
        return BloodRequestResponse.from(request);
    }
}
