package com.example.easygate_001;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Field;
import retrofit2.http.FormUrlEncoded;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

public interface EasyGateAPI {
    @POST("/api/verifyphone/send")
    Call<Void> sendVerifyPhone(@Body UserProperties userProperties);

    @POST("/api/verifyphone/verify")
    Call<Void> verifyPhone(@Body UserProperties userProperties);

    // ✅ WORKAROUND: Server returns JSON as STRING, so we get String and parse it
    @POST("/auth/login/light")
    Call<LoginResponse> login(@Body UserProperties userProperties);

    @FormUrlEncoded
    @POST("/api/gates/{gateId}")
    Call<Void> updateGateProperties(@Path ("gateId") String gateId, @Field("name") String name);

    @POST("/api/gates/{gateId}/users/add")
    Call<Void> addGateUser(@Path ("gateId") String gateId, @Body NewUser newUser);

    @POST("/api/gates/{gateId}/users/{userId}")
    Call<Void> updateGateUser(@Path ("gateId") String gateId, @Path ("userId") String userId, @Body NewUser newUser);

    @POST("/api/gates/{gateId}/users/{userId}/remove")
    Call<Void> removeGateUser(@Path ("gateId") String gateId, @Path ("userId") String userId);

    @GET("/api/gates")
    Call<GatesObject> gates_obj();

    @GET("/auth/logout")
    Call<Void> logout();

    @GET("/api/gates/{gateId}/users")
    Call<GateUsersObject> listGateUsers(@Path ("gateId") int gateId);

    @GET("api/device/{deviceId}/open")
    Call<Relay> openGate(@Path ("deviceId") String deviceId);

    @GET("/api/gates/{gateId}/checktime")
    Call<UserCanOpenGate> userCanOpenGate(@Path ("gateId") int gateId);

    @POST("/api/gates/{gateId}/logs")
    Call<GateHistoryResponse> getGateHistory(@Path("gateId") int gateId, @Body GateHistoryRequest request);

    @POST("/api/override-group/action")
    Call<Void> overrideGroupAction(@Body OverrideGroupActionRequest request);
}