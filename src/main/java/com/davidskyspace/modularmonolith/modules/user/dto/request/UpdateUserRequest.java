package com.davidskyspace.modularmonolith.modules.user.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record UpdateUserRequest(
        @NotBlank(message = "username is required") String username,
        @NotBlank(message = "email is required") @Email(message = "email must be valid") String email) {
}
