package com.davidskyspace.modularmonolith.modules.user;

import com.davidskyspace.modularmonolith.common.logger.LoggerService;
import com.davidskyspace.modularmonolith.modules.user.dto.request.CreateUserRequest;
import com.davidskyspace.modularmonolith.modules.user.dto.request.UpdateUserRequest;
import com.davidskyspace.modularmonolith.modules.user.dto.response.UserResponse;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Sits between UserController and UserService to add uniform logging.
 * Optional — ProductController skips this and calls its Service directly.
 */
@Component
public class UserFacade {

    private final UserService userService;
    private final LoggerService logger;

    public UserFacade(UserService userService, LoggerService logger) {
        this.userService = userService;
        this.logger = logger;
    }

    public List<UserResponse> findAllUsers() {
        logger.log("Find all users");
        return userService.getAllUsers();
    }

    public UserResponse findUserById(Long id) {
        logger.log("Find User by ID: " + id);
        return userService.getUserById(id);
    }

    public UserResponse createUser(CreateUserRequest request) {
        logger.log("Create User: " + request.username());
        return userService.createUser(request);
    }

    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        logger.log("Update User by ID: " + id);
        return userService.updateUser(id, request);
    }

    public void deleteUser(Long id) {
        logger.log("Delete User by ID: " + id);
        userService.deleteUser(id);
    }
}
