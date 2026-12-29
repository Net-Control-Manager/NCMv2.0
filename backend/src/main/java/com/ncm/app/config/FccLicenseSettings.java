package com.ncm.app.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Where the FCC's license files come from, and when.
 *
 * @param importsWhenEmpty whether a starting backend imports them if it has no licenses yet
 */
@ConfigurationProperties("ncm.fcc-licenses")
public record FccLicenseSettings(String baseUrl, boolean importsWhenEmpty) {}
