package org.sandyrl9372.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.sandyrl9372.constants.FrameworkConstants;

/**
 * One environment entry from {@code env_data.json}: URL and default credentials.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class EnvData {

    private String url;
    private String username;
    private String password;

    /** @return application URL */
    public String getUrl() {
        return url;
    }

    /** @param url application URL */
    public void setUrl(String url) {
        this.url = url;
    }

    /** @return default username */
    public String getUsername() {
        return username;
    }

    /** @param username default username */
    public void setUsername(String username) {
        this.username = username;
    }

    /** @return default password (never log it directly) */
    public String getPassword() {
        return password;
    }

    /** @param password default password */
    public void setPassword(String password) {
        this.password = password;
    }

    @Override
    public String toString() {
        return "EnvData{url='" + url + "', username='" + username + "', password='" + FrameworkConstants.MASK + "'}";
    }
}
