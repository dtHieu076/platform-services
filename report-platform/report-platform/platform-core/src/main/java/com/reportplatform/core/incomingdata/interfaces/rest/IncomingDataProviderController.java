package com.reportplatform.core.incomingdata.interfaces.rest;

import com.reportplatform.core.incomingdata.application.port.in.ReceiveIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.view.IncomingDataView;
import com.reportplatform.core.incomingdata.interfaces.rest.dto.request.ReceiveIncomingDataRequest;
import com.reportplatform.core.incomingdata.interfaces.rest.dto.response.IncomingDataResponse;
import com.reportplatform.core.incomingdata.interfaces.rest.mapper.IncomingDataRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * §6 R6 — PACKAGE-PRIVATE.
 * Endpoint được authenticate bằng Provider API key (filter ở platform/security).
 * Body: tenantId + providerId + correlationId + payloadJson.
 */
@RestController
@RequestMapping("/api/v1/provider/data")
class IncomingDataProviderController {

    private final ReceiveIncomingDataUseCase receiveIncomingDataUseCase;

    IncomingDataProviderController(ReceiveIncomingDataUseCase receiveIncomingDataUseCase) {
        this.receiveIncomingDataUseCase = receiveIncomingDataUseCase;
    }

    @PostMapping
    ResponseEntity<ApiResponse<IncomingDataResponse>> push(
            @Valid @RequestBody ReceiveIncomingDataRequest req) {
        IncomingDataView v = receiveIncomingDataUseCase.execute(
                IncomingDataRestMapper.toCommand(req));
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(IncomingDataRestMapper.toResponse(v)));
    }
}
