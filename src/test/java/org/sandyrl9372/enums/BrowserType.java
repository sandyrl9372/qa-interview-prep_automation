package org.sandyrl9372.enums;

import org.sandyrl9372.exceptions.FrameworkException;

/**
 * Browsers supported by the framework.
 */
public enum BrowserType {
    CHROME, FIREFOX, EDGE;

    /**
     * Converts a config value (case-insensitive) into a browser type.
     *
     * @param value browser name, e.g. {@code chrome}
     * @return matching browser type
     * @throws FrameworkException if the browser is not supported
     */
    public static BrowserType from(String value) {
        try {
            return BrowserType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new FrameworkException("Unsupported browser '" + value + "'. Use chrome, firefox or edge.", e);
        }
    }
}
