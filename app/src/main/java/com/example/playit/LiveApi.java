package com.example.playit;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface LiveApi {

    @GET("now")
    Call<NowResponse> getNow(@Query("ads") boolean ads);

    @GET("movies")
    Call<List<PlaylistItem>> getMovies();

    @GET("movies/{id}/play")
    Call<PlaybackPlan> getPlaybackPlan(@Path("id") int movieId, @Query("ads") boolean ads);
}