package com.workflowplatform.core.identityaccess.user.interfaces.rest;

import com.workflowplatform.core.identityaccess.user.application.command.*; 
import com.workflowplatform.core.identityaccess.user.application.port.in.*; 
import com.workflowplatform.core.identityaccess.user.application.port.out.CurrentUserPort; 
import com.workflowplatform.core.identityaccess.user.interfaces.rest.mapper.UserProfileRestMapper; 
import com.workflowplatform.core.identityaccess.user.interfaces.rest.request.UpdateMyProfileRequest; 
import org.springframework.http.ResponseEntity; 
import org.springframework.web.bind.annotation.*;

@RestController 
@RequestMapping("/api/v1/users/me") 
public class MyProfileController { 
    private final GetMyProfileUseCase get; 
    private final UpdateMyProfileUseCase update; 
    private final CurrentUserPort current; 
    private final UserProfileRestMapper mapper; 
    
    public MyProfileController(
        GetMyProfileUseCase get, 
        UpdateMyProfileUseCase update, 
        CurrentUserPort current, 
        UserProfileRestMapper mapper
    ) {
        this.get=get; 
        this.update=update; 
        this.current=current; 
        this.mapper=mapper; 
    } 
    
    @GetMapping 
    public ResponseEntity<?> get() { 
        return ResponseEntity.ok(mapper.toResponse(get.execute(new GetMyProfileCommand(current.currentUserId())))
        ); 
    } 
        
    @PutMapping 
    public ResponseEntity<?> update(@RequestBody UpdateMyProfileRequest r) { 
        return ResponseEntity.ok(mapper.toResponse(update.execute(mapper.toCommand(current.currentUserId(), r)))); 
    } 
}
