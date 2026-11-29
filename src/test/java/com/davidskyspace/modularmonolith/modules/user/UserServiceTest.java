package com.davidskyspace.modularmonolith.modules.user;

import com.davidskyspace.modularmonolith.common.exception.ResourceNotFoundException;
import com.davidskyspace.modularmonolith.modules.user.dto.request.CreateUserRequest;
import com.davidskyspace.modularmonolith.modules.user.dto.response.UserResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository);
    }

    @Test
    void getUserByIdReturnsUserWhenFound() {
        UserEntity entity = new UserEntity("alice", "alice@example.com");
        when(userRepository.findById(1L)).thenReturn(Optional.of(entity));

        UserResponse response = userService.getUserById(1L);

        assertThat(response.username()).isEqualTo("alice");
        assertThat(response.email()).isEqualTo("alice@example.com");
    }

    @Test
    void getUserByIdThrowsWhenNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> userService.getUserById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void createUserPersistsAndReturnsResponse() {
        UserEntity saved = new UserEntity("bob", "bob@example.com");
        when(userRepository.save(any(UserEntity.class))).thenReturn(saved);

        UserResponse response = userService.createUser(new CreateUserRequest("bob", "bob@example.com"));

        assertThat(response.username()).isEqualTo("bob");
    }
}
