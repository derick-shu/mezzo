package com.cofedream.aimusicbeat.web.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Project-related configuration
 */
@Setter
@Getter
@ConfigurationProperties(prefix = "project")
public class ProjectProperties {

	/**
	 * Static resource directory
	 */
	private String staticPath;

	/**
	 * Get import upload path
	 */
	public String getImportPath() {
		return getStaticPath() + "/import";
	}

	/**
	 * Get avatar upload path
	 */
	public String getAvatarPath() {
		return getStaticPath() + "/avatar";
	}

	/**
	 * Get download path
	 */
	public String getDownloadPath() {
		return getStaticPath() + "/download/";
	}

	/**
	 * Get upload path
	 */
	public String getUploadPath() {
		return getStaticPath() + "/upload";
	}
}
