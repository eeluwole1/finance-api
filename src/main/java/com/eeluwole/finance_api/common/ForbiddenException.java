package com.eeluwole.finance_api.common;

/**
 * Thrown when the signed-in user is known but not allowed to do this
 * action (for example a customer trying to approve a claim). Mapped to 403.
 */
public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String message) {
        super(message);
    }
}
