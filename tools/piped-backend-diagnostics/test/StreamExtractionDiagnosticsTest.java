import java.io.PrintWriter;
import java.io.StringWriter;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import org.schabi.newpipe.extractor.stream.StreamType;
import org.schabi.newpipe.extractor.stream.StreamExtractionDiagnostics;

public final class StreamExtractionDiagnosticsTest {
    private static StreamInfo info() {
        return new StreamInfo(0, "https://example.com", "https://example.com",
                StreamType.VIDEO_STREAM, "abcdefghijk", "Fixture", 0);
    }
    private static String trace(Throwable error) {
        var buffer = new StringWriter();
        error.printStackTrace(new PrintWriter(buffer));
        return buffer.toString();
    }
    private static void check(boolean condition, String reason) {
        if (!condition) throw new AssertionError(reason);
    }
    public static void main(String[] args) {
        var empty = StreamExtractionDiagnostics.noStreams(info());
        check(empty.getMessage().contains("audio=0 video=0 videoOnly=0 capturedErrors=0"), "empty response counts");
        var streams = info();
        var upstream = new IllegalStateException("HTTP 403 https://example.com/?token=PRIVATE_SENTINEL Cookie: PRIVATE_COOKIE");
        streams.addError(new Exception("Couldn't get audio streams", upstream));
        streams.addError(new Exception("Couldn't get video streams", new IllegalArgumentException("Sign in to confirm you're not a bot PRIVATE_SENTINEL")));
        var failure = StreamExtractionDiagnostics.noStreams(streams);
        String text = trace(failure);
        check(text.contains("capturedErrors=2"), "error count");
        check(failure.getSuppressed().length == 2, "preserve both extraction errors");
        check(text.contains("audio stream extraction") && text.contains("combined video stream extraction"), "preserve stage");
        check(text.contains("java.lang.IllegalStateException: HTTP 403"), "preserve type and HTTP status");
        check(text.contains("YouTube bot verification required"), "preserve recognized reason");
        check(!text.contains("PRIVATE_") && !text.contains("https://") && !text.contains("Cookie:"), "never retain upstream secrets");
        var cyclic = new Exception("PRIVATE_SENTINEL");
        var other = new Exception("PRIVATE_SENTINEL", cyclic);
        cyclic.initCause(other);
        streams.addError(cyclic);
        for (int i = 0; i < 30; i++) streams.addError(new Exception("PRIVATE_SENTINEL"));
        var bounded = StreamExtractionDiagnostics.noStreams(streams);
        check(bounded.getSuppressed().length == 5, "bounded top-level diagnostics");
        check(trace(bounded).contains("message withheld (unclassified)"), "unclassified reasons remain private");
        check(!trace(bounded).contains("PRIVATE_"), "cycle safe and private");
        check(upstream.getMessage().contains("PRIVATE_SENTINEL"), "does not mutate original exceptions");
        System.out.println("PASS: counts, all stages, nested causes, HTTP/bot categories, secret exclusion, cycles, bounds, original preservation");
    }
}
