package com.reportplatform.core.incomingdata.interfaces.rest;

import com.reportplatform.core.incomingdata.application.port.in.GetIncomingDataUseCase;
import com.reportplatform.core.incomingdata.application.query.GetIncomingDataQuery;
import com.reportplatform.core.incomingdata.application.view.IncomingDataView;
import com.reportplatform.core.incomingdata.interfaces.rest.dto.response.IncomingDataResponse;
import com.reportplatform.core.incomingdata.interfaces.rest.mapper.IncomingDataRestMapper;
import com.reportplatform.core.shared.interfaces.rest.ApiResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/incoming-data")
class IncomingDataAdminController {

    private final GetIncomingDataUseCase getIncomingDataUseCase;

    IncomingDataAdminController(GetIncomingDataUseCase getIncomingDataUseCase) {
        this.getIncomingDataUseCase = getIncomingDataUseCase;
    }

    @GetMapping("/{id}")
    ResponseEntity<ApiResponse<IncomingDataResponse>> get(@PathVariable UUID id) {
        IncomingDataView v = getIncomingDataUseCase.execute(new GetIncomingDataQuery(id));
        return ResponseEntity.ok(ApiResponse.ok(IncomingDataRestMapper.toResponse(v)));
    }
}
