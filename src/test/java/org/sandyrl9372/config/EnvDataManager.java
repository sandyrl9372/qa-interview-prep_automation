package org.sandyrl9372.config;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.sandyrl9372.constants.FrameworkConstants;
import org.sandyrl9372.exceptions.FrameworkException;
import org.sandyrl9372.models.EnvData;
import org.sandyrl9372.utils.JsonDataReader;

import java.util.Map;

/**
 * Reads {@code env_data.json} and returns the URL and credentials of the selected {@code env}.
 */
public final class EnvDataManager {

    private static final Logger log = LogManager.getLogger(EnvDataManager.class);
    private static volatile EnvData envData;

    private EnvDataManager() {
    }

    /**
     * Returns the data of the environment selected by {@code env} (loaded once).
     *
     * @return environment data
     * @throws FrameworkException if the environment is not in env_data.json
     */
    public static EnvData get() {
        if (envData == null) {
            synchronized (EnvDataManager.class) {
                if (envData == null) {
                    envData = load(ConfigManager.getInstance().getEnv());
                }
            }
        }
        return envData;
    }

    /** @return application URL of the selected environment */
    public static String getUrl() {
        return get().getUrl();
    }

    /** @return default username of the selected environment */
    public static String getUsername() {
        return get().getUsername();
    }

    /** @return default password of the selected environment */
    public static String getPassword() {
        return get().getPassword();
    }

    // reads env_data.json and picks the entry for the environment
    private static EnvData load(String env) {
        @SuppressWarnings("unchecked")
        Map<String, Object> all = JsonDataReader.readAsObject(FrameworkConstants.ENV_DATA_FILE, Map.class);
        Object entry = all.get(env);
        if (entry == null) {
            log.error("Environment '{}' not found in {}. Available: {}", env, FrameworkConstants.ENV_DATA_FILE, all.keySet());
            throw new FrameworkException("Environment '" + env + "' not found in " + FrameworkConstants.ENV_DATA_FILE
                    + ". Available: " + all.keySet());
        }
        EnvData data = new ObjectMapper().convertValue(entry, new TypeReference<EnvData>() { });
        log.info("Environment '{}' -> {}", env, data.getUrl());
        log.debug("Environment data: {}", data);
        return data;
    }
}
