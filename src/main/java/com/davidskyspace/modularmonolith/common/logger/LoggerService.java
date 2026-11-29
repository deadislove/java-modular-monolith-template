package com.davidskyspace.modularmonolith.common.logger;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Thin wrapper around SLF4J so call sites share a uniform log format,
 * matching the NestJS template's common/logger.
 */
@Component
public class LoggerService {

    private static final Logger LOG = LoggerFactory.getLogger(LoggerService.class);

    public void log(String message) {
        LOG.info(message);
    }

    public void warn(String message) {
        LOG.warn(message);
    }

    public void error(String message, Throwable throwable) {
        LOG.error(message, throwable);
    }
}
