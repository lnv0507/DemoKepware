package com.udc.demo.dto.alert;

import jakarta.validation.constraints.NotBlank;

public record AlertActionRequest(

        @NotBlank(message = "username is required")
        String username
) {
}