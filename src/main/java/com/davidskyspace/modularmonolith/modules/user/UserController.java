package com.davidskyspace.modularmonolith.modules.user;

import com.davidskyspace.modularmonolith.modules.user.dto.request.CreateUserRequest;
import com.davidskyspace.modularmonolith.modules.user.dto.request.UpdateUserRequest;
import com.davidskyspace.modularmonolith.modules.user.dto.response.UserResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserFacade userFacade;

    public UserController(UserFacade userFacade) {
        this.userFacade = userFacade;
    }

    @GetMapping
    public List<UserResponse> getAllUsers() {
        return userFacade.findAllUsers();
    }

    @GetMapping("/{id}")
    public UserResponse getUserById(@PathVariable Long id) {
        return userFacade.findUserById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {
        return userFacade.createUser(request);
    }

    @PutMapping("/{id}")
    public UserResponse updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        return userFacade.updateUser(id, request);
    }

    @DeleteMapping("/{id}")
    public void deleteUser(@PathVariable Long id) {
        // 200 OK with an ApiResponse envelope (via ResponseWrappingAdvice) rather than 204,
        // which must not carry a body.
        userFacade.deleteUser(id);
    }
}
