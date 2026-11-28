package org.sandyrl9372.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * One viewport size for responsive checks ({@code responsive_data.json}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class ResponsiveData extends TestDataRecord {

    private int width;
    private int height;
    private boolean mobile;

    /** @return viewport width in CSS pixels */
    public int getWidth() {
        return width;
    }

    /** @param width viewport width in CSS pixels */
    public void setWidth(int width) {
        this.width = width;
    }

    /** @return viewport height in CSS pixels */
    public int getHeight() {
        return height;
    }

    /** @param height viewport height in CSS pixels */
    public void setHeight(int height) {
        this.height = height;
    }

    /** @return true to emulate a touch/mobile device (Chromium only) */
    public boolean isMobile() {
        return mobile;
    }

    /** @param mobile true to emulate a touch/mobile device */
    public void setMobile(boolean mobile) {
        this.mobile = mobile;
    }
}
