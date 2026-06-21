package com.reportplatform.core.provider;

import com.reportplatform.core.common.response.ApiResponse;
import com.reportplatform.core.provider.dto.PushDataRequest;
import com.reportplatform.core.provider.dto.PushDataResponse;

import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/provider/data")
@RequiredArgsConstructor
public class ProviderDataController {

    private final ProviderService providerService;

    @PostMapping
    @Operation(summary = "Đẩy dữ liệu cho báo cáo (tích hợp provider)")
    public ResponseEntity<ApiResponse<PushDataResponse>> pushData(
            @Valid @RequestBody PushDataRequest request) {
        PushDataResponse response = providerService.pushData(request);
        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.success(response));
    }
}
