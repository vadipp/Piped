package org.schabi.newpipe.extractor.stream;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/** Failure-only diagnostics. Never retain arbitrary upstream messages or response bodies. */
public final class StreamExtractionDiagnostics {
    private static final Pattern HTTP_STATUS = Pattern.compile(
            "(?i)(?:HTTP(?:/\\d(?:\\.\\d)?)?\\s*|status(?:\\s+code)?\\s*[:=]?\\s*)([45]\\d{2})\\b");

    private StreamExtractionDiagnostics() { }

    public static StreamInfo.StreamExtractException noStreams(StreamInfo info) {
        var failure = new StreamInfo.StreamExtractException(
                "Could not get any stream. audio=" + info.getAudioStreams().size()
                + " video=" + info.getVideoStreams().size()
                + " videoOnly=" + info.getVideoOnlyStreams().size()
                + " capturedErrors=" + info.getErrors().size());
        var seen = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        for (Throwable error : info.getErrors()) {
            if (failure.getSuppressed().length == 5) break;
            var safe = snapshot(error, seen, 0);
            if (safe != null) failure.addSuppressed(safe);
        }
        return failure;
    }

    private static Throwable snapshot(Throwable source, Set<Throwable> seen, int depth) {
        if (source == null || depth == 5 || !seen.add(source)) return null;
        // Class and frame names come from code. Free-form exception messages may contain
        // cookies, signed URLs, JSON bodies or tokens, so emit only recognized categories.
        var safe = new Exception(source.getClass().getName() + ": " + category(source));
        var frames = source.getStackTrace();
        safe.setStackTrace(java.util.Arrays.copyOf(frames, Math.min(8, frames.length)));
        var cause = snapshot(source.getCause(), seen, depth + 1);
        if (cause != null) safe.initCause(cause);
        int count = 0;
        for (Throwable child : source.getSuppressed()) {
            if (count++ == 3) break;
            var copy = snapshot(child, seen, depth + 1);
            if (copy != null) safe.addSuppressed(copy);
        }
        return safe;
    }

    private static String category(Throwable error) {
        String message = error.getMessage();
        if (message == null) return "no message";
        String lower = message.toLowerCase(Locale.ROOT);
        if (lower.contains("couldn't get dash manifest")) return "DASH manifest extraction";
        if (lower.contains("couldn't get hls manifest")) return "HLS manifest extraction";
        if (lower.contains("couldn't get audio streams")) return "audio stream extraction";
        if (lower.contains("couldn't get video only streams")) return "video-only stream extraction";
        if (lower.contains("couldn't get video streams")) return "combined video stream extraction";
        if (lower.contains("not a bot")) return "YouTube bot verification required";
        if (lower.contains("confirm your age") || lower.contains("age restricted")) return "age restriction";
        if (lower.contains("not available in your country")) return "geographic restriction";
        if (lower.contains("sign in") || lower.contains("login_required")) return "sign-in required";
        if (lower.contains("timed out") || lower.contains("timeout")) return "timeout";
        var status = HTTP_STATUS.matcher(message);
        if (status.find()) return "HTTP " + status.group(1);
        if (lower.contains("unavailable")) return "content unavailable";
        if (lower.contains("parse") || lower.contains("parsing")) return "parsing failure";
        return "message withheld (unclassified)";
    }
}
