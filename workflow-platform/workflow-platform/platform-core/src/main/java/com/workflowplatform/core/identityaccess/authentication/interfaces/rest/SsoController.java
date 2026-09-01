package com.workflowplatform.core.identityaccess.authentication.interfaces.rest;

import com.workflowplatform.core.identityaccess.authentication.application.command.*;
import com.workflowplatform.core.identityaccess.authentication.application.port.in.*;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.mapper.SsoRestMapper;
import com.workflowplatform.core.identityaccess.authentication.interfaces.rest.request.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.UUID;

@RestController @RequestMapping("/api/v1/auth/sso")
public class SsoController {
    private final GetSsoConfigurationUseCase getConfig; private final ConfigureSsoUseCase configure; private final DisableSsoUseCase disable; private final TestSsoConnectionUseCase test; private final StartSsoAuthorizeUseCase authorize; private final CompleteSsoCallbackUseCase callback; private final SsoRestMapper mapper;
    public SsoController(GetSsoConfigurationUseCase getConfig, ConfigureSsoUseCase configure, DisableSsoUseCase disable, TestSsoConnectionUseCase test, StartSsoAuthorizeUseCase authorize, CompleteSsoCallbackUseCase callback, SsoRestMapper mapper) { this.getConfig=getConfig; this.configure=configure; this.disable=disable; this.test=test; this.authorize=authorize; this.callback=callback; this.mapper=mapper; }
    @GetMapping("/config") public ResponseEntity<?> getConfig() { return ResponseEntity.ok(mapper.toResponse(getConfig.execute(new GetSsoConfigurationCommand(null)))); }
    @PostMapping("/config") public ResponseEntity<?> configure(@RequestBody ConfigureSsoRequest r) { return ResponseEntity.ok(mapper.toResponse(configure.execute(mapper.toCommand(r)))); }
    @PostMapping("/disable") public ResponseEntity<?> disable(@RequestBody DisableSsoRequest r) { return ResponseEntity.ok(mapper.toResponse(disable.execute(mapper.toCommand(new UUID(0L,0L), r)))); }
    @PostMapping("/test-connection") public ResponseEntity<?> test(@RequestBody TestSsoConnectionRequest r) { return ResponseEntity.ok(mapper.toResponse(test.execute(mapper.toQuery(r)))); }
    @GetMapping("/authorize") public ResponseEntity<?> authorize(@RequestParam String redirectUri) { return ResponseEntity.ok(mapper.toResponse(authorize.execute(new StartSsoAuthorizeCommand(redirectUri)))); }
    @GetMapping("/callback") public ResponseEntity<?> callback(@RequestParam String code, @RequestParam String state, @RequestParam String redirectUri) { return ResponseEntity.ok(mapper.toResponse(callback.execute(new CompleteSsoCallbackCommand(code,state,redirectUri)))); }
}
