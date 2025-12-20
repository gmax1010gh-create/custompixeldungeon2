/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2025 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.services.updates;

import com.watabou.noosa.Game;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Updates {

	// URL to check for updates - configure this to your hosted version.json
	// Example:
	// "https://raw.githubusercontent.com/yourusername/yourrepo/main/version.json"
	private static String VERSION_CHECK_URL = "";

	private static final int CONNECT_TIMEOUT = 10000; // 10 seconds
	private static final int READ_TIMEOUT = 10000; // 10 seconds

	private static final ExecutorService executor = Executors.newSingleThreadExecutor();

	public static Object service;
	private static AvailableUpdateData updateData = null;
	private static boolean checking = false;
	private static boolean checkComplete = false;

	/**
	 * Set the URL to check for updates.
	 * Should be a URL to a JSON file with format:
	 * {
	 * "versionCode": 876,
	 * "versionName": "2.2.2",
	 * "description": "Bug fixes and improvements",
	 * "downloadUrl": "https://your-download-page.com"
	 * }
	 */
	public static void setCheckUrl(String url) {
		VERSION_CHECK_URL = url;
	}

	public static String getCheckUrl() {
		return VERSION_CHECK_URL;
	}

	/**
	 * Check for updates asynchronously.
	 * Call updateAvailable() after some time to see if an update was found.
	 */
	public static void checkForUpdate() {
		if (checking || VERSION_CHECK_URL.isEmpty()) {
			return;
		}

		checking = true;
		checkComplete = false;

		executor.submit(() -> {
			HttpURLConnection connection = null;
			try {
				URL url = new URL(VERSION_CHECK_URL);
				connection = (HttpURLConnection) url.openConnection();
				connection.setRequestMethod("GET");
				connection.setConnectTimeout(CONNECT_TIMEOUT);
				connection.setReadTimeout(READ_TIMEOUT);
				connection.setRequestProperty("User-Agent", "CustomPixelDungeon2/" + Game.version);
				connection.setRequestProperty("Accept", "application/json");

				int responseCode = connection.getResponseCode();

				if (responseCode == HttpURLConnection.HTTP_OK) {
					BufferedReader reader = new BufferedReader(
							new InputStreamReader(connection.getInputStream(), "UTF-8"));
					StringBuilder response = new StringBuilder();
					String line;
					while ((line = reader.readLine()) != null) {
						response.append(line);
					}
					reader.close();

					AvailableUpdateData data = parseVersionJson(response.toString());

					if (data != null && data.versionCode > Game.versionCode) {
						updateData = data;
					}
				}
			} catch (Exception e) {
				// Silently fail - update checking should never crash the game
				Game.reportException(e);
			} finally {
				if (connection != null) {
					connection.disconnect();
				}
				checking = false;
				checkComplete = true;
			}
		});
	}

	/**
	 * Returns true if an update is available.
	 */
	public static boolean updateAvailable() {
		return updateData != null;
	}

	/**
	 * Returns true if update check is currently in progress.
	 */
	public static boolean isChecking() {
		return checking;
	}

	/**
	 * Returns true if update check has completed (success or failure).
	 */
	public static boolean checkComplete() {
		return checkComplete;
	}

	/**
	 * Get the available update data, or null if no update is available.
	 */
	public static AvailableUpdateData updateData() {
		return updateData;
	}

	/**
	 * Open the download URL in the system browser.
	 */
	public static void launchUpdate(AvailableUpdateData update) {
		if (update != null && update.downloadUrl != null && !update.downloadUrl.isEmpty()) {
			Game.platform.openURI(update.downloadUrl);
		}
	}

	/**
	 * Parse the version JSON response.
	 * Expected format:
	 * {
	 * "versionCode": 876,
	 * "versionName": "2.2.2",
	 * "description": "Bug fixes and improvements",
	 * "downloadUrl": "https://your-download-page.com"
	 * }
	 */
	private static AvailableUpdateData parseVersionJson(String json) {
		try {
			AvailableUpdateData data = new AvailableUpdateData();

			// Simple JSON parsing without external library
			data.versionCode = extractInt(json, "versionCode");
			data.versionName = extractString(json, "versionName");
			data.description = extractString(json, "description");
			data.downloadUrl = extractString(json, "downloadUrl");

			// Validate required fields
			if (data.versionCode > 0 && data.downloadUrl != null) {
				return data;
			}
		} catch (Exception e) {
			Game.reportException(e);
		}
		return null;
	}

	/**
	 * Extract a string value from JSON (simple parsing).
	 */
	private static String extractString(String json, String key) {
		String searchKey = "\"" + key + "\"";
		int keyIndex = json.indexOf(searchKey);
		if (keyIndex == -1)
			return null;

		int colonIndex = json.indexOf(":", keyIndex);
		if (colonIndex == -1)
			return null;

		int startQuote = json.indexOf("\"", colonIndex);
		if (startQuote == -1)
			return null;

		int endQuote = json.indexOf("\"", startQuote + 1);
		if (endQuote == -1)
			return null;

		return json.substring(startQuote + 1, endQuote);
	}

	/**
	 * Extract an integer value from JSON (simple parsing).
	 */
	private static int extractInt(String json, String key) {
		String searchKey = "\"" + key + "\"";
		int keyIndex = json.indexOf(searchKey);
		if (keyIndex == -1)
			return 0;

		int colonIndex = json.indexOf(":", keyIndex);
		if (colonIndex == -1)
			return 0;

		// Find the start of the number
		int numStart = colonIndex + 1;
		while (numStart < json.length() && !Character.isDigit(json.charAt(numStart))) {
			numStart++;
		}

		// Find the end of the number
		int numEnd = numStart;
		while (numEnd < json.length() && Character.isDigit(json.charAt(numEnd))) {
			numEnd++;
		}

		if (numStart >= numEnd)
			return 0;

		try {
			return Integer.parseInt(json.substring(numStart, numEnd));
		} catch (NumberFormatException e) {
			return 0;
		}
	}
}
