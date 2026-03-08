package com.example.easygate_001;

import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import okhttp3.CookieJar;
import okhttp3.HttpUrl;

/**
 * Utility class for handling session cookies with specific logic for managing cookies during HTTP requests.
 */
public class Cookie {

    private static final String TAG = "CookieJar";

    /**
     * The base URL for the API where cookies are managed.
     */
    public static final String API_URL = "https://gates.crea-cell.com/";

    /**
     * Implementation of a CookieJar tailored for session management.
     * Stores and retrieves cookies from ALL responses, sends to ALL requests.
     */
    public static class SessionCookieJar implements CookieJar {
        private List<okhttp3.Cookie> cookies;

        /**
         * Saves cookies from HTTP responses
         *
         * @param url The URL of the HTTP response.
         * @param cookies The list of cookies received in the response.
         */
        @Override
        public void saveFromResponse(HttpUrl url, List<okhttp3.Cookie> cookies) {
            if (cookies != null && !cookies.isEmpty()) {
                this.cookies = new ArrayList<>(cookies);
                for (okhttp3.Cookie cookie : cookies) {
                }
            }
        }

        /**
         * Retrieves cookies for HTTP requests
         * NOW SENDS TO ALL REQUESTS (including login!)
         *
         * @param url The URL of the HTTP request.
         * @return The list of cookies to include in the HTTP request.
         */
        @Override
        public List<okhttp3.Cookie> loadForRequest(HttpUrl url) {
            if (cookies != null && !cookies.isEmpty()) {
                return cookies;
            }
            return Collections.emptyList();
        }
    }
}