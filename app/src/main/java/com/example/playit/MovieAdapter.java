package com.example.playit;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class MovieAdapter extends RecyclerView.Adapter<MovieAdapter.MovieViewHolder> {

    public interface OnMovieClickListener {
        void onMovieClick(PlaylistItem movie);
    }

    private final List<PlaylistItem> movies = new ArrayList<>();
    private final OnMovieClickListener listener;

    public MovieAdapter(OnMovieClickListener listener) {
        this.listener = listener;
    }

    public void setMovies(List<PlaylistItem> newMovies) {
        movies.clear();
        if (newMovies != null) {
            movies.addAll(newMovies);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public MovieViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_movie, parent, false);
        return new MovieViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MovieViewHolder holder, int position) {
        PlaylistItem movie = movies.get(position);
        holder.tvMovieIndex.setText(String.format(Locale.US, "%02d", position + 1));
        holder.tvMovieTitle.setText(movie.title != null ? movie.title : "Untitled");
        holder.tvMovieDuration.setText(formatDuration(movie.durationSeconds));

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onMovieClick(movie);
            }
        });
    }

    @Override
    public int getItemCount() {
        return movies.size();
    }

    private String formatDuration(long totalSeconds) {
        if (totalSeconds <= 0) return "0m";
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        if (hours > 0) {
            return String.format(Locale.US, "%dh %02dm", hours, minutes);
        }
        return String.format(Locale.US, "%dm %02ds", minutes, seconds);
    }

    static class MovieViewHolder extends RecyclerView.ViewHolder {
        final TextView tvMovieIndex;
        final TextView tvMovieTitle;
        final TextView tvMovieDuration;

        MovieViewHolder(@NonNull View itemView) {
            super(itemView);
            tvMovieIndex = itemView.findViewById(R.id.tvMovieIndex);
            tvMovieTitle = itemView.findViewById(R.id.tvMovieTitle);
            tvMovieDuration = itemView.findViewById(R.id.tvMovieDuration);
        }
    }
}