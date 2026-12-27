package com.slotsure.exception;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.slotsure.dto.ApiErrorResponse;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler exceptionHandler;

    @BeforeEach
    void setUp() {
        exceptionHandler = new GlobalExceptionHandler();
    }

    @Test
    void shouldReturn409WhenConflictOccurs() {

        ConflictException exception =
                new ConflictException(
                        "This appointment slot has already been booked");

        ResponseEntity<ApiErrorResponse> response =
                exceptionHandler.handleConflict(exception);

        assertThat(response.getStatusCode())
                .isEqualTo(HttpStatus.CONFLICT);

        assertThat(response.getBody()).isNotNull();

        assertThat(response.getBody().getStatus())
                .isEqualTo(409);

        assertThat(response.getBody().getMessage())
                .isEqualTo(
                        "This appointment slot has already been booked");
    }
}