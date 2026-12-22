package com.autoadda.apis.vehicle.exception;

import com.autoadda.apis.vehicle.response.GenericResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Ownership/type checks surface their own reason instead of the generic authentication text. */
class GlobalExceptionHandlerUnauthorizedTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void returnsTheCheckReason() {
        ResponseEntity<GenericResponse> response = handler.handleUnauthorized(
                new UnauthorizedAccessException("This company is not a NEW_CAR_SHOWROOM"));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals("failed", response.getBody().getStatus());
        assertEquals("401", response.getBody().getCode());
        assertEquals("This company is not a NEW_CAR_SHOWROOM", response.getBody().getMessage());
    }

    @Test
    void fallsBackToGenericTextWithoutAReason() {
        ResponseEntity<GenericResponse> response = handler.handleUnauthorized(new UnauthorizedAccessException());

        assertEquals("401", response.getBody().getCode());
        assertEquals(ErrorMessage.ERROR_UNAUTHORIZED, response.getBody().getMessage());
    }
}
