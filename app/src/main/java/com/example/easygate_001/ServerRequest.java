package com.example.easygate_001;

import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.io.IOException;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Utility class for making server requests using Retrofit library.
 * OPTIMIZED VERSION - Minimal logging for better performance
 */
public class ServerRequest {

    /**
     * Static nested class containing Retrofit instance setup and configuration.
     */
    public static class Request {

        private static final String TAG = "ServerRequest";

        // Gson instance for JSON serialization/deserialization
        static Gson gson = new GsonBuilder().setLenient().create();

        // Base URL for the API endpoint
        static String API_URL = "https://gates.crea-cell.com";

        // Headers Interceptor - adds required headers
        static Interceptor headersInterceptor = new Interceptor() {
            @Override
            public okhttp3.Response intercept(Chain chain) throws IOException {
                okhttp3.Request original = chain.request();
                okhttp3.Request request = original.newBuilder()
                        .header("Accept", "application/json")
                        .header("Content-Type", "application/json")
                        .method(original.method(), original.body())
                        .build();
                return chain.proceed(request);
            }
        };

        // OPTIONAL: Minimal error logging (uncomment if needed for debugging)
        static Interceptor errorLoggingInterceptor = new Interceptor() {
            @Override
            public okhttp3.Response intercept(Chain chain) throws IOException {
                okhttp3.Request request = chain.request();
                okhttp3.Response response = chain.proceed(request);

                // Only log errors (not successful requests)
                if (!response.isSuccessful()) {
                }

                return response;
            }
        };

        // OkHttpClient with minimal interceptors
        static OkHttpClient okHttpClient = new OkHttpClient.Builder()
                .addInterceptor(headersInterceptor)  // Required headers
                // .addInterceptor(errorLoggingInterceptor)  // Uncomment for error logging only
                .cookieJar(new Cookie.SessionCookieJar())
                .followRedirects(false)
                .followSslRedirects(false)
                .build();

        // Retrofit instance for handling network requests
        public static Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(API_URL)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .client(okHttpClient)
                .build();
    }
}