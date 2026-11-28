package org.sandyrl9372.enums;

/**
 * Events that can trigger a screenshot, selected with {@code screenshot.on} in config.
 */
public enum ScreenshotEvent {
    /** Hard assertion failure or test failure with an exception. */
    HARD_FAIL,
    /** Every soft assertion failure. */
    SOFT_FAIL,
    /** Every passed assertion (soft or hard). */
    ASSERT_PASS,
    /** Once at the end of every passed test. */
    TEST_PASS_END,
    /** Explicit {@code ScreenshotUtils.checkpoint("step")} calls. */
    CHECKPOINT,
    /** All of the above. */
    ALL,
    /** No screenshots. */
    NONE
}
