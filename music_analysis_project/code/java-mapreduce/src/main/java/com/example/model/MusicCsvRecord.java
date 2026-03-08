package com.example.model;

import java.util.ArrayList;
import java.util.List;

public class MusicCsvRecord {
    public final String artist;
    public final String track;
    public final String albumType;
    public final double views;
    public final double likes;
    public final double stream;
    public final double durationMs;
    public final double danceability;
    public final double valence;

    private MusicCsvRecord(String artist, String track, String albumType,
                           double views, double likes, double stream,
                           double danceability, double valence,
                           double durationMs) {
        this.artist = artist;
        this.track = track;
        this.albumType = albumType;
        this.views = views;
        this.likes = likes;
        this.stream = stream;
        this.danceability = danceability;
        this.valence = valence;
        this.durationMs = durationMs;
    }

    public static MusicCsvRecord parse(String line) {
        if (line == null) return null;
        String trimmed = line.trim();
        if (trimmed.isEmpty()) return null;
        if (trimmed.startsWith("Artist,")) return null;

        List<String> cols = splitCsvLine(trimmed);
        if (cols.size() < 27) return null;

        String artist = cols.get(0).trim();
        String track = cols.get(2).trim();
        String albumType = cols.get(4).trim();
        double danceability = parseDoubleSafe(cols.get(6));
        double valence = parseDoubleSafe(cols.get(14));
        double views = parseDoubleSafe(cols.get(20));
        double likes = parseDoubleSafe(cols.get(21));
        double stream = parseDoubleSafe(cols.get(26));
        double durationMs = parseDoubleSafe(cols.get(16));

        return new MusicCsvRecord(artist, track, albumType, views, likes, stream, danceability, valence, durationMs);
    }

    private static double parseDoubleSafe(String s) {
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return 0.0; }
    }

    private static List<String> splitCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        char quoteChar = '\0';
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == quoteChar) {
                    if (i + 1 < line.length() && line.charAt(i + 1) == quoteChar) {
                        cur.append(c); i++;
                    } else { inQuotes = false; }
                } else { cur.append(c); }
            } else {
                if (c == ',') { out.add(cur.toString()); cur.setLength(0); }
                else if (c == '"' || c == '\'') { inQuotes = true; quoteChar = c; }
                else { cur.append(c); }
            }
        }
        out.add(cur.toString());
        return out;
    }
}
