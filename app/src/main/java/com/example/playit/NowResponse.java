package com.example.playit;
// purely written for holding the data Json response will be converted into objects and will be stored in the
// memory and if in the future we will be sending more data in json we can simply add it here .
public class NowResponse {
    public PlaylistItem item;
    public double offsetSeconds;
    public double remainingSeconds;
    public PlaylistItem next;
    public long serverTimeMillis;
}
