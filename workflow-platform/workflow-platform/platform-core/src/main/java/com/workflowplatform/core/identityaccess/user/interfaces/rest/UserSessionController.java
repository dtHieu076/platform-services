package com.workflowplatform.core.identityaccess.user.interfaces.rest;

import com.workflowplatform.core.identityaccess.user.application.port.in.*;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper.UserSessionRestMapper;
import com.workflowplatform.core.identityaccess.user.interfaces.rest.request.RefreshUserSessionRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
public class UserSessionController {

    public UserSessionController() {
    }
}
