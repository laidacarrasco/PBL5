package com.hemonet.center.controller;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.hemonet.center.domain.RequestStatus;
import com.hemonet.center.dto.BloodRequestResponse;
import com.hemonet.center.dto.CreateBloodRequest;
import com.hemonet.center.dto.UpdateRequestStatus;
import com.hemonet.center.exception.InvalidRequestException;
import com.hemonet.center.service.BloodRequestService;
import com.hemonet.center.validation.JsonSchemaValidator;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/requests")
@Tag(name = "Solicitudes", description = "Solicitudes de sangre de los hospitales de la provincia")
public class BloodRequestController {

    private static final String SCHEMA = "json-schema/blood-request.schema.json";
    private static final String STATUS_SCHEMA = "json-schema/request-status-update.schema.json";

    private final BloodRequestService service;
    private final JsonSchemaValidator schemaValidator;
    private final Validator beanValidator;
    private final ObjectMapper mapper;

    public BloodRequestController(BloodRequestService service, JsonSchemaValidator schemaValidator,
            Validator beanValidator, ObjectMapper mapper) {
        this.service = service;
        this.schemaValidator = schemaValidator;
        this.beanValidator = beanValidator;
        this.mapper = mapper;
    }

    @GetMapping
    @Operation(summary = "Lista las solicitudes, de la más reciente a la más antigua. Filtros opcionales: estado y hospital")
    public List<BloodRequestResponse> list(@RequestParam(required = false) RequestStatus status,
            @RequestParam(required = false) String hospital) {
        return service.list(status, hospital);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Devuelve una solicitud")
    public BloodRequestResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping
    @Operation(summary = "Crea una solicitud (queda en estado PENDING)")
    public ResponseEntity<BloodRequestResponse> create(@RequestBody JsonNode body) {
        // 1. Contrato compartido: JSON Schema
        List<String> errors = new ArrayList<>(schemaValidator.validate(SCHEMA, body));
        if (!errors.isEmpty()) {
            throw new InvalidRequestException(errors);
        }
        // 2. Objeto Java + Bean Validation
        CreateBloodRequest request = mapper.treeToValue(body, CreateBloodRequest.class);
        for (ConstraintViolation<CreateBloodRequest> v : beanValidator.validate(request)) {
            errors.add(v.getPropertyPath() + ": " + v.getMessage());
        }
        if (!errors.isEmpty()) {
            throw new InvalidRequestException(errors);
        }

        BloodRequestResponse created = service.create(request);
        return ResponseEntity.created(URI.create("/requests/" + created.id())).body(created);
    }

    @PutMapping("/{id}/status")
    @Operation(summary = "El centro acepta la solicitud (ASSIGNED: aparta las bolsas), la marca como entregada (DELIVERED) o la rechaza (REJECTED, con el motivo)")
    public BloodRequestResponse changeStatus(@PathVariable Long id, @RequestBody JsonNode body) {
        List<String> errors = schemaValidator.validate(STATUS_SCHEMA, body);
        if (!errors.isEmpty()) {
            throw new InvalidRequestException(errors);
        }
        UpdateRequestStatus update = mapper.treeToValue(body, UpdateRequestStatus.class);
        return service.changeStatus(id, update.status(), update.reason());
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "El hospital cancela una solicitud pendiente. No se borra: queda en estado CANCELLED")
    public BloodRequestResponse cancel(@PathVariable Long id) {
        return service.cancel(id);
    }
}
