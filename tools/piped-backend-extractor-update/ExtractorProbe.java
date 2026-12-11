import me.kavin.piped.consts.Constants;
import me.kavin.piped.utils.BgPoTokenProvider;
import me.kavin.piped.utils.DownloaderImpl;
import org.schabi.newpipe.extractor.NewPipe;
import org.schabi.newpipe.extractor.localization.ContentCountry;
import org.schabi.newpipe.extractor.localization.Localization;
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper;
import org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeStreamExtractor;
import org.schabi.newpipe.extractor.stream.StreamInfo;
import rocks.kavin.reqwest4j.ReqwestUtils;

/** Read-only extraction probe: no backend server, database, timers or account operations. */
public final class ExtractorProbe {
    public static void main(String[] args) {
        int failed = 0;
        try {
            ReqwestUtils.init(Constants.REQWEST_PROXY, Constants.REQWEST_PROXY_USER, Constants.REQWEST_PROXY_PASS);
            NewPipe.init(new DownloaderImpl(), new Localization("en", "US"), ContentCountry.DEFAULT);
            if (Constants.BG_HELPER_URL != null && !Constants.BG_HELPER_URL.isBlank()) {
                YoutubeStreamExtractor.setPoTokenProvider(new BgPoTokenProvider(Constants.BG_HELPER_URL));
            }
            YoutubeParsingHelper.setConsentAccepted(Constants.CONSENT_COOKIE);
            for (String id : args) {
                if (!id.matches("[A-Za-z0-9_-]{11}")) throw new IllegalArgumentException("Invalid video ID");
                try {
                    var info = StreamInfo.getInfo("https://www.youtube.com/watch?v=" + id);
                    System.out.printf("%s audio=%d video=%d videoOnly=%d hls=%b dash=%b errors=%d%n", id,
                        info.getAudioStreams().size(), info.getVideoStreams().size(), info.getVideoOnlyStreams().size(),
                        info.getHlsUrl() != null && !info.getHlsUrl().isBlank(),
                        info.getDashMpdUrl() != null && !info.getDashMpdUrl().isBlank(), info.getErrors().size());
                } catch (Exception error) {
                    System.out.printf("%s failure=%s%n", id, error.getClass().getName());
                    failed++;
                }
            }
        } catch (Throwable error) {
            System.out.printf("initializationFailure=%s%n", error.getClass().getName());
            failed++;
        }
        System.exit(failed == 0 ? 0 : 1);
    }
}
