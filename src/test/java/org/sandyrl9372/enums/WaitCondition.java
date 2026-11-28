package org.sandyrl9372.enums;

/**
 * Condition an element must meet before WebDriverUtils acts on it.
 */
public enum WaitCondition {
    /** Element exists in the DOM (may be hidden, e.g. file inputs). */
    PRESENT,
    /** Element is displayed. */
    VISIBLE,
    /** Element is displayed and enabled. */
    CLICKABLE
}
