package org.sandyrl9372.exceptions;

/**
 * Unchecked exception thrown by the framework with a clear, readable message.
 */
public class FrameworkException extends RuntimeException {

    /**
     * Creates the exception with a message.
     *
     * @param message what went wrong
     */
    public FrameworkException(String message) {
        super(message);
    }

    /**
     * Creates the exception with a message and the original cause.
     *
     * @param message what went wrong
     * @param cause   original exception
     */
    public FrameworkException(String message, Throwable cause) {
        super(message, cause);
    }
}
