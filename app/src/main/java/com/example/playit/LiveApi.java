package com.example.playit;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

public interface LiveApi {

    @GET("now")
    Call<NowResponse> getNow(@Query("ads") boolean ads);


}