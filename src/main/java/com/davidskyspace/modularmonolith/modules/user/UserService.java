package com.davidskyspace.modularmonolith.modules.user;

import com.davidskyspace.modularmonolith.common.exception.ResourceNotFoundException;
import com.davidskyspace.modularmonolith.modules.user.dto.request.CreateUserRequest;
import com.davidskyspace.modularmonolith.modules.user.dto.request.UpdateUserRequest;
import com.davidskyspace.modularmonolith.modules.user.dto.response.UserResponse;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(this::toResponse).toList();
    }

    public UserResponse getUserById(Long id) {
        return toResponse(findEntityById(id));
    }

    public UserResponse createUser(CreateUserRequest request) {
        UserEntity entity = new UserEntity(request.username(), request.email());
        return toResponse(userRepository.save(entity));
    }

    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        UserEntity entity = findEntityById(id);
        entity.setUsername(request.username());
        entity.setEmail(request.email());
        return toResponse(userRepository.save(entity));
    }

    public void deleteUser(Long id) {
        UserEntity entity = findEntityById(id);
        userRepository.delete(entity);
    }

    private UserEntity findEntityById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + id));
    }

    private UserResponse toResponse(UserEntity entity) {
        return new UserResponse(entity.getId(), entity.getUsername(), entity.getEmail(), entity.getCreatedAt());
    }
}
